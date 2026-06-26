package com.wallet.wandroid.ui.cards;

import android.app.Dialog;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.DialogFragment;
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

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        binding.btnAdd.setOnClickListener(v -> {
            AddCardRequest req = new AddCardRequest();
            req.cardholderName = binding.etCardholderName.getText().toString();
            req.cardNumber = binding.etCardNumber.getText().toString();
            req.expirationMonth = binding.etExpiryMonth.getText().toString();
            req.expirationYear = binding.etExpiryYear.getText().toString();
            req.cvv = binding.etCvv.getText().toString();
            req.cardType = "Debit";
            req.cardCategory = "Visa";
            req.billingAddress = "Unknown";

            listener.onCardAdded(req);
            dismiss();
        });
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
