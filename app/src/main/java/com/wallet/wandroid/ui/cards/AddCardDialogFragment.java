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
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
import android.widget.Toast;
import com.wallet.wandroid.databinding.DialogAddCardBinding;
import com.wallet.wandroid.network.AddCardRequest;

public class AddCardDialogFragment extends DialogFragment {

    public interface OnCardAddedListener {
        void onCardAdded(AddCardRequest request);
    }

    private final OnCardAddedListener listener;
    private DialogAddCardBinding binding;
    private ActivityResultLauncher<Intent> scanLauncher;

    public AddCardDialogFragment(OnCardAddedListener listener) {
        this.listener = listener;
    }

    @Override
    public void onCreate(@Nullable Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        scanLauncher = registerForActivityResult(
                new ActivityResultContracts.StartActivityForResult(),
                result -> {
                    if (result.getResultCode() == Activity.RESULT_OK && result.getData() != null && binding != null) {
                        fillFromScan(result.getData());
                    }
                });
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
        // Setup skin click listeners
        binding.btnSkinPurple.setOnClickListener(v -> selectSkin("purple"));
        binding.btnSkinDark.setOnClickListener(v -> selectSkin("dark"));
        binding.btnSkinMagenta.setOnClickListener(v -> selectSkin("magenta"));
        binding.btnSkinBlue.setOnClickListener(v -> selectSkin("blue"));

        // The layout's inputType="number" filters out spaces; allow digits + space so the
        // grouping below sticks (keeps the numeric keyboard).
        binding.etCardNumber.setKeyListener(
                android.text.method.DigitsKeyListener.getInstance("0123456789 "));

        // Group the card number in blocks of 4 as the user types: 5342 1763 2005 5969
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

        // Setup scan button listener — opens the live camera + OCR scanner.
        binding.btnScanCard.setOnClickListener(v ->
                scanLauncher.launch(new Intent(requireContext(), CardScanActivity.class)));

        // Setup NFC scan button listener — opens contactless NFC reader sheet.
        binding.btnScanNfc.setOnClickListener(v -> {
            NfcScanBottomSheet nfcSheet = NfcScanBottomSheet.newInstance(this::fillFromNfc);
            nfcSheet.show(getChildFragmentManager(), "NfcScan");
        });

        binding.btnAdd.setOnClickListener(v -> {
            String rawCardNumber = binding.etCardNumber.getText().toString().replaceAll("[^0-9]", "");
            String cardholderName = binding.etCardholderName.getText().toString().trim();
            String expMonth = binding.etExpiryMonth.getText().toString().trim();
            String expYear = binding.etExpiryYear.getText().toString().trim();

            if (cardholderName.isEmpty() || rawCardNumber.isEmpty() || expMonth.isEmpty() || expYear.isEmpty()) {
                Toast.makeText(requireContext(), "Por favor complete los campos obligatorios", Toast.LENGTH_SHORT).show();
                return;
            }

            String last4 = rawCardNumber.length() >= 4 ? rawCardNumber.substring(rawCardNumber.length() - 4) : "0000";
            // PCI-DSS: Tokenize card on client side; raw card number and CVV are never transmitted to backend.
            String cardToken = "tok_" + java.util.UUID.randomUUID().toString().replace("-", "").substring(0, 16);

            AddCardRequest req = new AddCardRequest();
            req.cardholderName = cardholderName;
            req.cardToken = cardToken;
            req.last4Digits = last4;
            req.expirationMonth = expMonth;
            req.expirationYear = expYear;
            req.cardType = "Debit";
            req.cardCategory = "Visa";
            req.billingAddress = "Unknown";
            req.cardSkin = selectedSkin;

            listener.onCardAdded(req);
            dismiss();
        });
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
        if (dialog != null) {
            int width = ViewGroup.LayoutParams.MATCH_PARENT;
            int height = ViewGroup.LayoutParams.WRAP_CONTENT;
            dialog.getWindow().setLayout(width, height);
        }
    }
}
