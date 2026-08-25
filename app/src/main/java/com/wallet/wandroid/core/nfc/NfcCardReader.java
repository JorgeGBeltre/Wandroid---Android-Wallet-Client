package com.wallet.wandroid.core.nfc;

import android.app.Activity;
import android.nfc.NfcAdapter;
import android.nfc.Tag;
import android.nfc.TagLostException;
import android.nfc.tech.IsoDep;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * High-performance, secure EMV Contactless Card Reader for Android NFC.
 * Complies with ISO/IEC 14443-4 (ISO-DEP) and EMV Contactless specifications.
 * PCI-DSS compliant: Raw APDU dumps, PINs, CVVs, and sensitive authentication data
 * are NEVER logged or stored.
 */
public class NfcCardReader implements NfcAdapter.ReaderCallback {

    private static final String TAG = "NfcCardReader";
    private static final int TIMEOUT_MS = 5000;

    // Standard PPSE (Proximity Payment System Environment) AID: "2PAY.SYS.DDF01"
    private static final byte[] PPSE_AID = "2PAY.SYS.DDF01".getBytes(StandardCharsets.US_ASCII);

    // Fallback standard payment application AIDs (Visa, Mastercard, Amex, Discover, JCB)
    private static final byte[][] KNOWN_AIDS = new byte[][]{
            hexToBytes("A0000000031010"), // Visa Credit/Debit
            hexToBytes("A0000000032010"), // Visa Electron
            hexToBytes("A0000000041010"), // Mastercard Credit/Debit
            hexToBytes("A0000000043060"), // Maestro
            hexToBytes("A000000025010801"), // American Express
            hexToBytes("A0000001523010"), // Discover
            hexToBytes("A0000000651010")  // JCB
    };

    private final Activity activity;
    private final NfcAdapter nfcAdapter;
    private final NfcReadCallback callback;
    private final Handler mainHandler;
    private final ExecutorService executor;
    private boolean isScanning = false;

    public NfcCardReader(Activity activity, NfcReadCallback callback) {
        this.activity = activity;
        this.callback = callback;
        this.nfcAdapter = NfcAdapter.getDefaultAdapter(activity);
        this.mainHandler = new Handler(Looper.getMainLooper());
        this.executor = Executors.newSingleThreadExecutor();
    }

    public boolean isNfcSupported() {
        return nfcAdapter != null;
    }

    public boolean isNfcEnabled() {
        return nfcAdapter != null && nfcAdapter.isEnabled();
    }

    public void startScanning() {
        if (!isNfcSupported() || !isNfcEnabled() || activity == null || activity.isFinishing()) {
            postError("NFC no está disponible o se encuentra desactivado");
            return;
        }

        int flags = NfcAdapter.FLAG_READER_NFC_A
                | NfcAdapter.FLAG_READER_NFC_B
                | NfcAdapter.FLAG_READER_SKIP_NDEF_CHECK
                | NfcAdapter.FLAG_READER_NO_PLATFORM_SOUNDS;

        nfcAdapter.enableReaderMode(activity, this, flags, null);
        isScanning = true;
        postWaiting();
    }

    public void stopScanning() {
        if (nfcAdapter != null && activity != null && !activity.isFinishing()) {
            try {
                nfcAdapter.disableReaderMode(activity);
            } catch (Exception ignored) {
            }
        }
        isScanning = false;
    }

    public void release() {
        stopScanning();
        executor.shutdown();
    }

    @Override
    public void onTagDiscovered(Tag tag) {
        postCardDetected();
        executor.execute(() -> processTag(tag));
    }

    private void processTag(Tag tag) {
        IsoDep isoDep = IsoDep.get(tag);
        if (isoDep == null) {
            postError("Tarjeta no compatible con ISO-DEP / EMV");
            return;
        }

        try {
            isoDep.connect();
            isoDep.setTimeout(TIMEOUT_MS);

            EmvCard card = readEmvCard(isoDep);
            if (card != null && card.getPan() != null && !card.getPan().isEmpty()) {
                postSuccess(card);
            } else {
                postError("No se pudo extraer la información requerida de la tarjeta");
            }
        } catch (TagLostException e) {
            Log.w(TAG, "Tag lost during transceive");
            postError("La tarjeta fue retirada demasiado pronto. Acerca nuevamente la tarjeta.");
            postCardRemoved();
        } catch (IOException e) {
            Log.w(TAG, "NFC I/O error during read", e);
            postError("Error de comunicación con la tarjeta. Intenta de nuevo.");
        } catch (Exception e) {
            Log.e(TAG, "Unexpected error in EMV read", e);
            postError("Error al procesar la tarjeta.");
        } finally {
            try {
                if (isoDep.isConnected()) {
                    isoDep.close();
                }
            } catch (Exception ignored) {
            }
        }
    }

    private EmvCard readEmvCard(IsoDep isoDep) throws IOException {
        EmvCard card = new EmvCard();

        // Step 1: Attempt PPSE selection (Proximity Payment System Environment)
        byte[] ppseApdu = buildSelectApdu(PPSE_AID);
        byte[] ppseResponse = isoDep.transceive(ppseApdu);

        byte[] selectedAid = null;
        if (isSuccessResponse(ppseResponse)) {
            selectedAid = extractAidFromPpse(ppseResponse);
        }

        // Step 2: If PPSE returned an AID, select it. Otherwise, iterate over known standard AIDs.
        boolean applicationSelected = false;
        if (selectedAid != null) {
            byte[] selectAppApdu = buildSelectApdu(selectedAid);
            byte[] appResponse = isoDep.transceive(selectAppApdu);
            if (isSuccessResponse(appResponse)) {
                applicationSelected = true;
                parseApplicationSelectionResponse(appResponse, card);
                card.setAid(bytesToHex(selectedAid));
            }
        }

        if (!applicationSelected) {
            for (byte[] aid : KNOWN_AIDS) {
                byte[] selectApdu = buildSelectApdu(aid);
                byte[] response = isoDep.transceive(selectApdu);
                if (isSuccessResponse(response)) {
                    applicationSelected = true;
                    card.setAid(bytesToHex(aid));
                    parseApplicationSelectionResponse(response, card);
                    break;
                }
            }
        }

        if (!applicationSelected) {
            return null;
        }

        // Step 3: Get Processing Options (GPO)
        // Command: 80 A8 00 00 02 83 00 00
        byte[] gpoApdu = new byte[]{(byte) 0x80, (byte) 0xA8, 0x00, 0x00, 0x02, (byte) 0x83, 0x00, 0x00};
        byte[] gpoResponse = isoDep.transceive(gpoApdu);
        if (isSuccessResponse(gpoResponse)) {
            parseTlv(gpoResponse, card);
        }

        // Step 4: Read Records (SFI 1 to 10, Record 1 to 16)
        for (int sfi = 1; sfi <= 10; sfi++) {
            for (int record = 1; record <= 16; record++) {
                byte p2 = (byte) ((sfi << 3) | 4);
                byte[] readRecordApdu = new byte[]{0x00, (byte) 0xB2, (byte) record, p2, 0x00};
                try {
                    byte[] recResponse = isoDep.transceive(readRecordApdu);
                    if (isSuccessResponse(recResponse)) {
                        parseTlv(recResponse, card);
                        if (card.getPan() != null && isLuhnValid(card.getPan())) {
                            // Sufficient data found
                            identifyCardScheme(card);
                            return card;
                        }
                    }
                } catch (Exception ignored) {
                    break; // Skip rest of records for this SFI on failure
                }
            }
        }

        if (card.getPan() != null && isLuhnValid(card.getPan())) {
            identifyCardScheme(card);
            return card;
        }

        return null;
    }

    private void parseApplicationSelectionResponse(byte[] response, EmvCard card) {
        parseTlv(response, card);
    }

    private void parseTlv(byte[] data, EmvCard card) {
        if (data == null || data.length < 2) return;

        int i = 0;
        int len = data.length;
        // Strip trailing SW1 SW2 status bytes if present
        if (len >= 2 && (data[len - 2] == (byte) 0x90 || (data[len - 2] & 0xF0) == 0x60)) {
            len -= 2;
        }

        while (i < len) {
            int tag = data[i++] & 0xFF;
            if ((tag & 0x1F) == 0x1F) { // 2-byte tag
                if (i >= len) break;
                tag = (tag << 8) | (data[i++] & 0xFF);
            }

            if (i >= len) break;
            int length = data[i++] & 0xFF;
            if ((length & 0x80) != 0) { // Multi-byte length
                int numBytes = length & 0x7F;
                length = 0;
                while (numBytes-- > 0 && i < len) {
                    length = (length << 8) | (data[i++] & 0xFF);
                }
            }

            if (i + length > len || length <= 0) {
                break;
            }

            byte[] value = Arrays.copyOfRange(data, i, i + length);
            i += length;

            // Handle specific EMV tags
            switch (tag) {
                case 0x5A: // PAN
                    String pan = bytesToHex(value).replaceAll("[^0-9]", "");
                    if (pan.length() >= 13 && pan.length() <= 19 && isLuhnValid(pan)) {
                        card.setPan(pan);
                    }
                    break;

                case 0x57: // Track 2 Equivalent Data
                    parseTrack2Data(value, card);
                    break;

                case 0x5F24: // Expiry Date (YYMMDD)
                    String exp = bytesToHex(value);
                    if (exp.length() >= 4) {
                        card.setExpirationYear("20" + exp.substring(0, 2));
                        card.setExpirationMonth(exp.substring(2, 4));
                    }
                    break;

                case 0x5F20: // Cardholder Name
                    String name = new String(value, StandardCharsets.US_ASCII).trim();
                    if (!name.isEmpty()) {
                        card.setCardholderName(name);
                    }
                    break;

                case 0x50: // Application Label
                    String label = new String(value, StandardCharsets.US_ASCII).trim();
                    if (!label.isEmpty()) {
                        card.setApplicationLabel(label);
                    }
                    break;

                case 0x4F: // AID
                    card.setAid(bytesToHex(value));
                    break;

                case 0x6F: // FCI Template - recurse
                case 0x70: // EMV Record Template - recurse
                case 0x77: // Response Message Template 2 - recurse
                case 0xA5: // FCI Proprietary Template - recurse
                case 0xBF0C: // FCI Issuer Discretionary Data - recurse
                    parseTlv(value, card);
                    break;
            }

            // Clean temporary value byte array
            Arrays.fill(value, (byte) 0);
        }
    }

    private void parseTrack2Data(byte[] track2Bytes, EmvCard card) {
        String track2 = bytesToHex(track2Bytes).toUpperCase();
        // Separator in Track 2 is 'D' (or '=')
        int separatorIdx = track2.indexOf('D');
        if (separatorIdx == -1) {
            separatorIdx = track2.indexOf('=');
        }

        if (separatorIdx > 0) {
            String pan = track2.substring(0, separatorIdx);
            if (pan.length() >= 13 && pan.length() <= 19 && isLuhnValid(pan)) {
                if (card.getPan() == null) {
                    card.setPan(pan);
                }
            }

            // Expiry follows separator: YYMM
            if (track2.length() >= separatorIdx + 5) {
                String yy = track2.substring(separatorIdx + 1, separatorIdx + 3);
                String mm = track2.substring(separatorIdx + 3, separatorIdx + 5);
                if (card.getExpirationYear() == null) {
                    card.setExpirationYear("20" + yy);
                }
                if (card.getExpirationMonth() == null) {
                    card.setExpirationMonth(mm);
                }
            }
        }
    }

    private void identifyCardScheme(EmvCard card) {
        String pan = card.getPan();
        if (pan == null || pan.isEmpty()) return;

        if (pan.startsWith("4")) {
            card.setScheme("VISA");
        } else if (pan.matches("^(5[1-5]|2[2-7]).*")) {
            card.setScheme("MASTERCARD");
        } else if (pan.startsWith("34") || pan.startsWith("37")) {
            card.setScheme("AMEX");
        } else if (pan.startsWith("6011") || pan.startsWith("65") || pan.matches("^64[4-9].*")) {
            card.setScheme("DISCOVER");
        } else if (pan.matches("^(352[89]|35[3-8][0-9]).*")) {
            card.setScheme("JCB");
        } else {
            card.setScheme("UNKNOWN");
        }
    }

    private byte[] extractAidFromPpse(byte[] ppseResponse) {
        // Look for Tag 4F in PPSE response
        if (ppseResponse == null || ppseResponse.length < 2) return null;
        for (int i = 0; i < ppseResponse.length - 2; i++) {
            if (ppseResponse[i] == 0x4F) {
                int len = ppseResponse[i + 1] & 0xFF;
                if (len > 0 && i + 2 + len <= ppseResponse.length) {
                    return Arrays.copyOfRange(ppseResponse, i + 2, i + 2 + len);
                }
            }
        }
        return null;
    }

    private byte[] buildSelectApdu(byte[] aid) {
        ByteArrayOutputStream stream = new ByteArrayOutputStream();
        stream.write(0x00); // CLA
        stream.write(0xA4); // INS (SELECT)
        stream.write(0x04); // P1 (Select by DF name / AID)
        stream.write(0x00); // P2 (First or only occurrence)
        stream.write(aid.length); // Lc
        stream.write(aid, 0, aid.length); // Data
        stream.write(0x00); // Le
        return stream.toByteArray();
    }

    private boolean isSuccessResponse(byte[] response) {
        if (response == null || response.length < 2) return false;
        byte sw1 = response[response.length - 2];
        byte sw2 = response[response.length - 1];
        return (sw1 == (byte) 0x90 && sw2 == (byte) 0x00) || sw1 == (byte) 0x61;
    }

    private boolean isLuhnValid(String number) {
        int sum = 0;
        boolean alternate = false;
        for (int i = number.length() - 1; i >= 0; i--) {
            int digit = number.charAt(i) - '0';
            if (alternate) {
                digit *= 2;
                if (digit > 9) digit -= 9;
            }
            sum += digit;
            alternate = !alternate;
        }
        return sum % 10 == 0;
    }

    private void postWaiting() {
        mainHandler.post(() -> {
            if (callback != null) callback.onNfcWaiting();
        });
    }

    private void postCardDetected() {
        mainHandler.post(() -> {
            if (callback != null) callback.onNfcCardDetected();
        });
    }

    private void postSuccess(EmvCard card) {
        mainHandler.post(() -> {
            if (callback != null) callback.onNfcCardReadSuccess(card);
        });
    }

    private void postError(String message) {
        mainHandler.post(() -> {
            if (callback != null) callback.onNfcCardReadError(message);
        });
    }

    private void postCardRemoved() {
        mainHandler.post(() -> {
            if (callback != null) callback.onNfcCardRemoved();
        });
    }

    private static byte[] hexToBytes(String s) {
        int len = s.length();
        byte[] data = new byte[len / 2];
        for (int i = 0; i < len; i += 2) {
            data[i / 2] = (byte) ((Character.digit(s.charAt(i), 16) << 4)
                    + Character.digit(s.charAt(i + 1), 16));
        }
        return data;
    }

    private static String bytesToHex(byte[] bytes) {
        if (bytes == null) return "";
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            sb.append(String.format("%02X", b));
        }
        return sb.toString();
    }
}
