package com.wallet.wandroid.ui.cards;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
import android.text.Editable;
import android.text.TextWatcher;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.wallet.wandroid.BuildConfig;
import com.wallet.wandroid.databinding.DialogAddCardBinding;
import com.wallet.wandroid.network.AddCardRequest;
import java.io.IOException;
import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.FormBody;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.Response;

public class AddCardDialogFragment extends DialogFragment {

    public static final String REQUEST_KEY_ADD_CARD = "add_card_result";
    public static final String EXTRA_CARDHOLDER = "cardholderName";
    public static final String EXTRA_TOKEN = "cardToken";
    public static final String EXTRA_LAST4 = "last4Digits";
    public static final String EXTRA_EXP_MONTH = "expirationMonth";
    public static final String EXTRA_EXP_YEAR = "expirationYear";
    public static final String EXTRA_CARD_TYPE = "cardType";
    public static final String EXTRA_CARD_CATEGORY = "cardCategory";
    public static final String EXTRA_CARD_SKIN = "cardSkin";
    private static final String STATE_SELECTED_SKIN = "state_selected_skin";

    public interface OnCardAddedListener {
        void onCardAdded(AddCardRequest request);
    }

    @Nullable
    private OnCardAddedListener listener;
    private DialogAddCardBinding binding;
    private ActivityResultLauncher<Intent> scanLauncher;
    private final OkHttpClient stripeHttpClient = new OkHttpClient();

    public AddCardDialogFragment() {
        this.listener = null;
    }

    public AddCardDialogFragment(@Nullable OnCardAddedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        if (savedInstanceState != null) {
            selectedSkin = savedInstanceState.getString(STATE_SELECTED_SKIN, "purple");
        }
        scanLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null && binding != null) {
                        fillFromScan(result.getData());
                    }
                });
    }

    @Override
    public void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        outState.putString(STATE_SELECTED_SKIN, selectedSkin);
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = DialogAddCardBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    private String selectedSkin = "purple";

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        selectSkin(selectedSkin);
        binding.btnSkinPurple.setOnClickListener(v -> selectSkin("purple"));
        binding.btnSkinDark.setOnClickListener(v -> selectSkin("dark"));
        binding.btnSkinMagenta.setOnClickListener(v -> selectSkin("magenta"));
        binding.btnSkinBlue.setOnClickListener(v -> selectSkin("blue"));

        getChildFragmentManager().setFragmentResultListener(
                NfcScanBottomSheet.REQUEST_KEY_NFC_CARD,
                getViewLifecycleOwner(),
                (requestKey, bundle) -> {
                    if (binding == null) return;
                    String pan = bundle.getString(NfcScanBottomSheet.EXTRA_PAN, "");
                    String month = bundle.getString(NfcScanBottomSheet.EXTRA_EXP_MONTH, "");
                    String year = bundle.getString(NfcScanBottomSheet.EXTRA_EXP_YEAR, "");
                    String holder = bundle.getString(NfcScanBottomSheet.EXTRA_HOLDER, "");
                    if (!pan.isEmpty()) binding.etCardNumber.setText(pan);
                    if (!month.isEmpty()) binding.etExpiryMonth.setText(month);
                    if (!year.isEmpty()) {
                        binding.etExpiryYear.setText(year.length() == 4 ? year.substring(2) : year);
                    }
                    if (!holder.isEmpty()) binding.etCardholderName.setText(holder);
                    Toast.makeText(requireContext(), "Tarjeta leída con éxito vía NFC", Toast.LENGTH_SHORT).show();
                });

        binding.etCardNumber.setKeyListener(
                android.text.method.DigitsKeyListener.getInstance("0123456789 "));

        binding.etCardNumber.addTextChangedListener(new TextWatcher() {
            private boolean editing = false;

            @Override public void beforeTextChanged(CharSequence s, int start, int count, int after) { }
            @Override public void onTextChanged(CharSequence s, int start, int before, int count) { }

            @Override
            public void afterTextChanged(Editable s) {
                if (editing) return;
                editing = true;

                String digits = s.toString().replaceAll("[^0-9]", "");
                if (digits.length() > 19) digits = digits.substring(0, 19);

                StringBuilder formatted = new StringBuilder();
                for (int i = 0; i < digits.length(); i++) {
                    if (i > 0 && i % 4 == 0) formatted.append(' ');
                    formatted.append(digits.charAt(i));
                }

                s.replace(0, s.length(), formatted.toString());
                editing = false;
            }
        });

        binding.btnScanCard.setOnClickListener(v ->
                scanLauncher.launch(new Intent(requireContext(), CardScanActivity.class)));

        binding.btnScanNfc.setOnClickListener(v -> {
            NfcScanBottomSheet nfcSheet = NfcScanBottomSheet.newInstance(this::fillFromNfc);
            nfcSheet.show(getChildFragmentManager(), "NfcScan");
        });

        binding.btnAdd.setOnClickListener(v -> submitCard());
    }

    private void submitCard() {
        String rawCardNumber = binding.etCardNumber.getText() != null
                ? binding.etCardNumber.getText().toString().replaceAll("[^0-9]", "") : "";
        String cardholderName = binding.etCardholderName.getText() != null
                ? binding.etCardholderName.getText().toString().trim() : "";
        String expMonth = binding.etExpiryMonth.getText() != null
                ? binding.etExpiryMonth.getText().toString().trim() : "";
        String expYear = binding.etExpiryYear.getText() != null
                ? binding.etExpiryYear.getText().toString().trim() : "";
        String cvv = binding.etCvv.getText() != null
                ? binding.etCvv.getText().toString().trim() : "";

        if (cardholderName.isEmpty() || rawCardNumber.isEmpty() || expMonth.isEmpty() || expYear.isEmpty()) {
            Toast.makeText(requireContext(), "Por favor completa los campos obligatorios", Toast.LENGTH_SHORT).show();
            return;
        }

        if (rawCardNumber.length() < 13 || rawCardNumber.length() > 19 || !passesLuhn(rawCardNumber)) {
            Toast.makeText(requireContext(), "Número de tarjeta inválido", Toast.LENGTH_SHORT).show();
            return;
        }

        java.util.Calendar cal = java.util.Calendar.getInstance();
        if (!isValidCardExpiry(expMonth, expYear, cal.get(java.util.Calendar.YEAR), cal.get(java.util.Calendar.MONTH) + 1)) {
            Toast.makeText(requireContext(), "Fecha de expiración inválida o tarjeta vencida", Toast.LENGTH_SHORT).show();
            return;
        }

        int monthInt = Integer.parseInt(expMonth);
        String normalizedMonth = String.format(java.util.Locale.US, "%02d", monthInt);
        String normalizedYear = expYear.length() == 2 ? "20" + expYear : expYear;
        String last4 = rawCardNumber.substring(rawCardNumber.length() - 4);
        String detectedBrand = detectCardBrand(rawCardNumber);

        String publishableKey = BuildConfig.STRIPE_PUBLISHABLE_KEY;
        if (publishableKey != null && !publishableKey.trim().isEmpty()) {
            if (cvv.length() < 3) {
                Toast.makeText(requireContext(), "Ingresa el código CVV de la tarjeta", Toast.LENGTH_SHORT).show();
                return;
            }
            tokenizeViaStripe(publishableKey.trim(), rawCardNumber, normalizedMonth, normalizedYear, cvv, cardholderName, last4, detectedBrand);
            return;
        }

        if (!BuildConfig.DEBUG) {
            Toast.makeText(requireContext(),
                    "El procesamiento de tarjetas aún no está configurado en esta versión.",
                    Toast.LENGTH_LONG).show();
            return;
        }

        // Debug-only fallback when Stripe publishable key is unset locally
        String devToken = "tok_dev_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16);
        dispatchAddCard(cardholderName, devToken, last4, normalizedMonth, normalizedYear, detectedBrand);
    }

    private void tokenizeViaStripe(
            String publishableKey,
            String pan,
            String expMonth,
            String expYear4,
            String cvc,
            String cardholderName,
            String fallbackLast4,
            String fallbackBrand) {
        binding.btnAdd.setEnabled(false);
        binding.btnAdd.setText("Tokenizando…");

        FormBody formBody = new FormBody.Builder()
                .add("type", "card")
                .add("card[number]", pan)
                .add("card[exp_month]", expMonth)
                .add("card[exp_year]", expYear4)
                .add("card[cvc]", cvc)
                .add("billing_details[name]", cardholderName)
                .build();

        Request request = new Request.Builder()
                .url("https://api.stripe.com/v1/payment_methods")
                .header("Authorization", "Bearer " + publishableKey)
                .post(formBody)
                .build();

        stripeHttpClient.newCall(request).enqueue(new Callback() {
            @Override
            public void onFailure(@NonNull Call call, @NonNull IOException e) {
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    if (binding != null) {
                        binding.btnAdd.setEnabled(true);
                        binding.btnAdd.setText("Agregar tarjeta");
                    }
                    Toast.makeText(requireContext(), "Error de conexión con Stripe: " + e.getMessage(), Toast.LENGTH_LONG).show();
                });
            }

            @Override
            public void onResponse(@NonNull Call call, @NonNull Response response) throws IOException {
                final String bodyStr = response.body() != null ? response.body().string() : "";
                if (!isAdded()) return;
                requireActivity().runOnUiThread(() -> {
                    if (binding != null) {
                        binding.btnAdd.setEnabled(true);
                        binding.btnAdd.setText("Agregar tarjeta");
                    }
                    if (!response.isSuccessful()) {
                        String errMsg = "No se pudo tokenizar la tarjeta";
                        try {
                            JsonObject errRoot = JsonParser.parseString(bodyStr).getAsJsonObject();
                            if (errRoot.has("error") && errRoot.getAsJsonObject("error").has("message")) {
                                errMsg = errRoot.getAsJsonObject("error").get("message").getAsString();
                            }
                        } catch (Exception ignored) {
                        }
                        Toast.makeText(requireContext(), errMsg, Toast.LENGTH_LONG).show();
                        return;
                    }

                    try {
                        JsonObject json = JsonParser.parseString(bodyStr).getAsJsonObject();
                        String pmId = json.get("id").getAsString();
                        String brand = fallbackBrand;
                        String last4 = fallbackLast4;
                        if (json.has("card") && json.get("card").isJsonObject()) {
                            JsonObject cardObj = json.getAsJsonObject("card");
                            if (cardObj.has("brand") && !cardObj.get("brand").isJsonNull()) {
                                brand = cardObj.get("brand").getAsString().toUpperCase(java.util.Locale.US);
                            }
                            if (cardObj.has("last4") && !cardObj.get("last4").isJsonNull()) {
                                last4 = cardObj.get("last4").getAsString();
                            }
                        }
                        dispatchAddCard(cardholderName, pmId, last4, expMonth, expYear4, brand);
                    } catch (Exception ex) {
                        Toast.makeText(requireContext(), "Respuesta inválida del procesador de pagos", Toast.LENGTH_LONG).show();
                    }
                });
            }
        });
    }

    private void dispatchAddCard(String cardholderName, String cardToken, String last4, String expMonth, String expYear4, String brand) {
        AddCardRequest req = new AddCardRequest();
        req.cardholderName = cardholderName;
        req.cardToken = cardToken;
        req.last4Digits = last4;
        req.expirationMonth = expMonth;
        req.expirationYear = expYear4;
        req.cardType = brand;
        req.cardCategory = "DEBIT";
        req.billingAddress = "";
        req.cardSkin = selectedSkin;

        if (listener != null) {
            listener.onCardAdded(req);
        } else if (isAdded()) {
            Bundle result = new Bundle();
            result.putString(EXTRA_CARDHOLDER, req.cardholderName);
            result.putString(EXTRA_TOKEN, req.cardToken);
            result.putString(EXTRA_LAST4, req.last4Digits);
            result.putString(EXTRA_EXP_MONTH, req.expirationMonth);
            result.putString(EXTRA_EXP_YEAR, req.expirationYear);
            result.putString(EXTRA_CARD_TYPE, req.cardType);
            result.putString(EXTRA_CARD_CATEGORY, req.cardCategory);
            result.putString(EXTRA_CARD_SKIN, req.cardSkin);
            getParentFragmentManager().setFragmentResult(REQUEST_KEY_ADD_CARD, result);
        }
        dismissAllowingStateLoss();
    }

    public static boolean isValidCardExpiry(String monthStr, String yearStr, int currentYear, int currentMonth) {
        if (monthStr == null || yearStr == null) return false;
        String m = monthStr.trim();
        String y = yearStr.trim();
        if (y.length() == 2) {
            y = "20" + y;
        }
        if (!m.matches("^\\d{1,2}$") || !y.matches("^\\d{4}$")) {
            return false;
        }
        int month;
        int year;
        try {
            month = Integer.parseInt(m);
            year = Integer.parseInt(y);
        } catch (NumberFormatException e) {
            return false;
        }
        if (month < 1 || month > 12) return false;
        if (year < currentYear || year > currentYear + 25) return false;
        return !(year == currentYear && month < currentMonth);
    }

    private static boolean passesLuhn(String digits) {
        int sum = 0;
        boolean alternate = false;
        for (int i = digits.length() - 1; i >= 0; i--) {
            int n = digits.charAt(i) - '0';
            if (alternate) {
                n *= 2;
                if (n > 9) n -= 9;
            }
            sum += n;
            alternate = !alternate;
        }
        return sum > 0 && (sum % 10 == 0);
    }

    private static String detectCardBrand(String digits) {
        if (digits.startsWith("4")) return "VISA";
        if (digits.startsWith("5") || digits.startsWith("2")) return "MASTERCARD";
        if (digits.startsWith("34") || digits.startsWith("37")) return "AMEX";
        return "CARD";
    }

    private void selectSkin(String skin) {
        selectedSkin = skin;
        binding.ivSelectedPurple.setVisibility("purple".equals(skin) ? View.VISIBLE : View.GONE);
        binding.ivSelectedDark.setVisibility("dark".equals(skin) ? View.VISIBLE : View.GONE);
        binding.ivSelectedMagenta.setVisibility("magenta".equals(skin) ? View.VISIBLE : View.GONE);
        binding.ivSelectedBlue.setVisibility("blue".equals(skin) ? View.VISIBLE : View.GONE);
    }

    private void fillFromScan(Intent data) {
        String number = data.getStringExtra(CardScanActivity.EXTRA_CARD_NUMBER);
        String month = data.getStringExtra(CardScanActivity.EXTRA_EXP_MONTH);
        String year = data.getStringExtra(CardScanActivity.EXTRA_EXP_YEAR);

        if (number != null && !number.isEmpty()) {
            binding.etCardNumber.setText(number);
        }
        if (month != null && !month.isEmpty()) {
            binding.etExpiryMonth.setText(month);
        }
        if (year != null && !year.isEmpty()) {
            binding.etExpiryYear.setText(year);
        }

        Toast.makeText(requireContext(), "Tarjeta escaneada. Revisa los datos.", Toast.LENGTH_LONG).show();
    }

    private void fillFromNfc(com.wallet.wandroid.core.nfc.EmvCard card) {
        if (card == null) return;
        if (card.getPan() != null && !card.getPan().isEmpty()) {
            binding.etCardNumber.setText(card.getPan());
        }
        if (card.getExpirationMonth() != null && !card.getExpirationMonth().isEmpty()) {
            binding.etExpiryMonth.setText(card.getExpirationMonth());
        }
        if (card.getExpirationYear() != null && !card.getExpirationYear().isEmpty()) {
            String yr = card.getExpirationYear();
            if (yr.length() == 4) {
                yr = yr.substring(2);
            }
            binding.etExpiryYear.setText(yr);
        }
        if (card.getCardholderName() != null && !card.getCardholderName().isEmpty()) {
            binding.etCardholderName.setText(card.getCardholderName());
        }

        Toast.makeText(requireContext(), "Tarjeta leída con éxito vía NFC", Toast.LENGTH_SHORT).show();
    }

    @Override
    public void onStart() {
        super.onStart();
        Dialog dialog = getDialog();
        if (dialog != null && dialog.getWindow() != null) {
            dialog.getWindow().setLayout(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        binding = null;
    }
}
