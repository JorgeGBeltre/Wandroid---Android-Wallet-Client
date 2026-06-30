package com.wallet.wandroid.ui.cards;

import android.app.Activity;
import android.app.Dialog;
import android.content.Intent;
import android.os.Bundle;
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

        // Setup scan button listener — opens the live camera + OCR scanner.
        binding.btnScanCard.setOnClickListener(v ->
                scanLauncher.launch(new Intent(requireContext(), CardScanActivity.class)));

        binding.btnAdd.setOnClickListener(v -> {
            AddCardRequest req = new AddCardRequest();
            req.cardholderName = binding.etCardholderName.getText().toString().trim();
            req.cardNumber = binding.etCardNumber.getText().toString().trim();
            req.expirationMonth = binding.etExpiryMonth.getText().toString().trim();
            req.expirationYear = binding.etExpiryYear.getText().toString().trim();
            req.cvv = binding.etCvv.getText().toString().trim();
            req.cardType = "Debit";
            req.cardCategory = "Visa";
            req.billingAddress = "Unknown";
            req.cardSkin = selectedSkin;

            if (req.cardholderName.isEmpty() || req.cardNumber.isEmpty() || req.expirationMonth.isEmpty() || req.expirationYear.isEmpty()) {
                Toast.makeText(requireContext(), "Por favor complete los campos obligatorios", Toast.LENGTH_SHORT).show();
                return;
            }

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
