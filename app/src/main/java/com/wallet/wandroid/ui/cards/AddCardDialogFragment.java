package com.wallet.wandroid.ui.cards;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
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

    public AddCardDialogFragment(OnCardAddedListener listener) {
        this.listener = listener;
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

        // Setup scan button listener
        binding.btnScanCard.setOnClickListener(v -> startScanningSimulation());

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

    private void startScanningSimulation() {
        binding.layoutScannerOverlay.setVisibility(View.VISIBLE);

        // Start scanning line translate animation
        android.view.animation.TranslateAnimation anim = new android.view.animation.TranslateAnimation(
                android.view.animation.Animation.RELATIVE_TO_PARENT, 0.0f,
                android.view.animation.Animation.RELATIVE_TO_PARENT, 0.0f,
                android.view.animation.Animation.RELATIVE_TO_PARENT, 0.0f,
                android.view.animation.Animation.RELATIVE_TO_PARENT, 0.9f
        );
        anim.setDuration(1200);
        anim.setRepeatCount(android.view.animation.Animation.INFINITE);
        anim.setRepeatMode(android.view.animation.Animation.REVERSE);
        binding.viewScanLine.startAnimation(anim);

        // Auto-fill after 2.5 seconds
        binding.layoutScannerOverlay.postDelayed(() -> {
            if (isAdded() && getContext() != null) {
                binding.viewScanLine.clearAnimation();
                binding.layoutScannerOverlay.setVisibility(View.GONE);

                binding.etCardholderName.setText("JORGE G BELTRE");
                binding.etCardNumber.setText("4532718293810284");
                binding.etExpiryMonth.setText("12");
                binding.etExpiryYear.setText("30");
                binding.etCvv.setText("123");

                Toast.makeText(requireContext(), "Tarjeta escaneada con éxito", Toast.LENGTH_LONG).show();
            }
        }, 2500);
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
