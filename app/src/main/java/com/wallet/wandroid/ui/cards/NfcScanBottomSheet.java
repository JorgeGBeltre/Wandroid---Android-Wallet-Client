package com.wallet.wandroid.ui.cards;

import android.animation.ObjectAnimator;
import android.animation.PropertyValuesHolder;
import android.animation.ValueAnimator;
import android.content.Intent;
import android.os.Bundle;
import android.provider.Settings;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.wallet.wandroid.R;
import com.wallet.wandroid.core.nfc.EmvCard;
import com.wallet.wandroid.core.nfc.NfcCardReader;
import com.wallet.wandroid.core.nfc.NfcReadCallback;
import com.wallet.wandroid.databinding.BottomSheetNfcScanBinding;

public class NfcScanBottomSheet extends BottomSheetDialogFragment implements NfcReadCallback {

    public interface OnCardNfcReadListener {
        void onCardNfcRead(EmvCard card);
    }

    private BottomSheetNfcScanBinding binding;
    private NfcCardReader nfcCardReader;
    private OnCardNfcReadListener listener;
    private ObjectAnimator pulseAnimator;

    public static NfcScanBottomSheet newInstance(OnCardNfcReadListener listener) {
        NfcScanBottomSheet sheet = new NfcScanBottomSheet();
        sheet.listener = listener;
        return sheet;
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container, @Nullable Bundle savedInstanceState) {
        binding = BottomSheetNfcScanBinding.inflate(inflater, container, false);
        return binding.getRoot();
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        nfcCardReader = new NfcCardReader(requireActivity(), this);

        startPulseAnimation();

        binding.btnCancelNfc.setOnClickListener(v -> dismiss());

        if (!nfcCardReader.isNfcSupported()) {
            binding.tvNfcStatus.setText(R.string.nfc_scan_error_unsupported);
            binding.tvNfcErrorDetail.setVisibility(View.VISIBLE);
            binding.tvNfcErrorDetail.setText("Este dispositivo no cuenta con hardware NFC.");
            stopPulseAnimation();
        } else if (!nfcCardReader.isNfcEnabled()) {
            binding.tvNfcStatus.setText(R.string.nfc_scan_error_disabled);
            binding.tvNfcErrorDetail.setVisibility(View.VISIBLE);
            binding.tvNfcErrorDetail.setText("Toca aquí para abrir la configuración de NFC.");
            binding.tvNfcErrorDetail.setOnClickListener(v -> {
                try {
                    startActivity(new Intent(Settings.ACTION_NFC_SETTINGS));
                } catch (Exception e) {
                    startActivity(new Intent(Settings.ACTION_SETTINGS));
                }
            });
            stopPulseAnimation();
        }
    }

    @Override
    public void onResume() {
        super.onResume();
        if (nfcCardReader != null && nfcCardReader.isNfcEnabled()) {
            nfcCardReader.startScanning();
        }
    }

    @Override
    public void onPause() {
        super.onPause();
        if (nfcCardReader != null) {
            nfcCardReader.stopScanning();
        }
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        stopPulseAnimation();
        if (nfcCardReader != null) {
            nfcCardReader.release();
        }
        binding = null;
    }

    private void startPulseAnimation() {
        if (binding == null) return;
        PropertyValuesHolder scaleX = PropertyValuesHolder.ofFloat(View.SCALE_X, 1.0f, 1.25f);
        PropertyValuesHolder scaleY = PropertyValuesHolder.ofFloat(View.SCALE_Y, 1.0f, 1.25f);
        PropertyValuesHolder alpha = PropertyValuesHolder.ofFloat(View.ALPHA, 0.8f, 0.2f);

        pulseAnimator = ObjectAnimator.ofPropertyValuesHolder(binding.pulseOuterRing, scaleX, scaleY, alpha);
        pulseAnimator.setDuration(1200);
        pulseAnimator.setRepeatCount(ValueAnimator.INFINITE);
        pulseAnimator.setRepeatMode(ValueAnimator.REVERSE);
        pulseAnimator.start();
    }

    private void stopPulseAnimation() {
        if (pulseAnimator != null) {
            pulseAnimator.cancel();
            pulseAnimator = null;
        }
    }

    @Override
    public void onNfcWaiting() {
        if (binding == null) return;
        binding.tvNfcStatus.setText(R.string.nfc_scan_waiting);
        binding.tvNfcErrorDetail.setVisibility(View.GONE);
        binding.progressBarNfc.setVisibility(View.GONE);
        startPulseAnimation();
    }

    @Override
    public void onNfcCardDetected() {
        if (binding == null) return;
        binding.tvNfcStatus.setText(R.string.nfc_scan_detected);
        binding.tvNfcErrorDetail.setVisibility(View.GONE);
        binding.progressBarNfc.setVisibility(View.VISIBLE);
    }

    @Override
    public void onNfcCardReadSuccess(EmvCard card) {
        if (binding == null) return;
        stopPulseAnimation();
        binding.progressBarNfc.setVisibility(View.GONE);
        binding.tvNfcStatus.setText(R.string.nfc_scan_success);
        binding.tvNfcStatus.setTextColor(getResources().getColor(R.color.accent, null));
        binding.tvNfcErrorDetail.setVisibility(View.GONE);

        if (listener != null) {
            listener.onCardNfcRead(card);
        }

        // Delay dismissal slightly to let the user see success confirmation
        binding.getRoot().postDelayed(this::dismissAllowingStateLoss, 750);
    }

    @Override
    public void onNfcCardReadError(String errorMessage) {
        if (binding == null) return;
        binding.progressBarNfc.setVisibility(View.GONE);
        binding.tvNfcStatus.setText("Reintentando lectura...");
        binding.tvNfcErrorDetail.setVisibility(View.VISIBLE);
        binding.tvNfcErrorDetail.setText(errorMessage);
    }

    @Override
    public void onNfcCardRemoved() {
        if (binding == null) return;
        binding.progressBarNfc.setVisibility(View.GONE);
        binding.tvNfcStatus.setText(R.string.nfc_scan_error_too_fast);
    }
}
