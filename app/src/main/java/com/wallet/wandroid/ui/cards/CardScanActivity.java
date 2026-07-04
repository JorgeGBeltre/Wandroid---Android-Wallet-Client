package com.wallet.wandroid.ui.cards;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.Image;
import android.annotation.SuppressLint;
import android.os.Bundle;
import android.util.Log;
import android.util.Size;
import android.view.MotionEvent;
import android.view.View;
import android.widget.Toast;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.Camera;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ExperimentalGetImage;
import androidx.camera.core.FocusMeteringAction;
import androidx.camera.core.MeteringPoint;
import androidx.camera.core.MeteringPointFactory;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.core.Preview;
import androidx.camera.core.resolutionselector.ResolutionSelector;
import androidx.camera.core.resolutionselector.ResolutionStrategy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import com.google.common.util.concurrent.ListenableFuture;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;
import com.wallet.wandroid.R;
import com.wallet.wandroid.databinding.ActivityCardScanBinding;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Scans the front of a payment card with the live camera and on-device OCR
 * (ML Kit). Returns the detected PAN (Luhn-validated) and expiry via the result
 * intent. No card data is persisted or sent anywhere from here.
 */
public class CardScanActivity extends AppCompatActivity {

    public static final String EXTRA_CARD_NUMBER = "extra_card_number";
    public static final String EXTRA_EXP_MONTH = "extra_exp_month";
    public static final String EXTRA_EXP_YEAR = "extra_exp_year";

    private static final String TAG = "CardScanActivity";
    // 13–19 digits, tolerant of arbitrary spaces/dashes between groups.
    private static final Pattern PAN_PATTERN = Pattern.compile("[0-9](?:[ \\-]*[0-9]){12,18}");
    private static final Pattern EXPIRY_PATTERN = Pattern.compile("(0[1-9]|1[0-2])\\s*/\\s*(\\d{2})");

    private ActivityCardScanBinding binding;
    private ExecutorService analysisExecutor;
    private TextRecognizer recognizer;
    private Camera camera;
    private boolean torchOn = false;
    private volatile boolean handled = false;

    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestPermission(), granted -> {
                if (granted) {
                    startCamera();
                } else {
                    Toast.makeText(this, "Se necesita permiso de cámara para escanear la tarjeta", Toast.LENGTH_LONG).show();
                    finish();
                }
            });

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        binding = ActivityCardScanBinding.inflate(getLayoutInflater());
        setContentView(binding.getRoot());

        analysisExecutor = Executors.newSingleThreadExecutor();
        recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS);

        binding.btnClose.setOnClickListener(v -> finish());

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED) {
            startCamera();
        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {
        ListenableFuture<ProcessCameraProvider> future = ProcessCameraProvider.getInstance(this);
        future.addListener(() -> {
            try {
                ProcessCameraProvider provider = future.get();

                Preview preview = new Preview.Builder().build();
                preview.setSurfaceProvider(binding.previewView.getSurfaceProvider());

                // Higher analysis resolution so small / embossed card digits are legible to OCR.
                ResolutionSelector resolutionSelector = new ResolutionSelector.Builder()
                        .setResolutionStrategy(new ResolutionStrategy(
                                new Size(1280, 720),
                                ResolutionStrategy.FALLBACK_RULE_CLOSEST_HIGHER_THEN_LOWER))
                        .build();

                ImageAnalysis analysis = new ImageAnalysis.Builder()
                        .setResolutionSelector(resolutionSelector)
                        .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                        .build();
                analysis.setAnalyzer(analysisExecutor, this::analyze);

                provider.unbindAll();
                camera = provider.bindToLifecycle(this, CameraSelector.DEFAULT_BACK_CAMERA, preview, analysis);
                setupTorch();
                setupTapToFocus();
            } catch (Exception e) {
                Log.e(TAG, "Failed to start camera", e);
                Toast.makeText(this, "No se pudo iniciar la cámara", Toast.LENGTH_LONG).show();
                finish();
            }
        }, ContextCompat.getMainExecutor(this));
    }

    private void setupTorch() {
        if (binding == null || camera == null) return;
        if (!camera.getCameraInfo().hasFlashUnit()) {
            binding.btnTorch.setVisibility(View.GONE);
            return;
        }
        binding.btnTorch.setOnClickListener(v -> {
            torchOn = !torchOn;
            camera.getCameraControl().enableTorch(torchOn);
            binding.btnTorch.setText(torchOn ? R.string.scan_card_torch_off : R.string.scan_card_torch_on);
        });
    }

    /** Tap anywhere on the preview to focus there; shows a brief focus ring. */
    @SuppressLint("ClickableViewAccessibility")
    private void setupTapToFocus() {
        if (binding == null) return;
        binding.scannerOverlay.setOnTouchListener((v, event) -> {
            if (event.getAction() != MotionEvent.ACTION_UP) return false;
            v.performClick();
            if (camera == null || binding == null) return true;
            MeteringPointFactory factory = binding.previewView.getMeteringPointFactory();
            MeteringPoint point = factory.createPoint(event.getX(), event.getY());
            FocusMeteringAction action = new FocusMeteringAction.Builder(point).build();
            camera.getCameraControl().startFocusAndMetering(action);
            showFocusRing(event.getX(), event.getY());
            return true;
        });
    }

    private void showFocusRing(float x, float y) {
        if (binding == null) return;
        final float half = getResources().getDisplayMetrics().density * 28f; // ring is 56dp
        View ring = binding.focusRing;
        ring.setTranslationX(x - half);
        ring.setTranslationY(y - half);
        ring.setVisibility(View.VISIBLE);
        ring.setAlpha(1f);
        ring.setScaleX(1.3f);
        ring.setScaleY(1.3f);
        ring.animate().alpha(0f).scaleX(1f).scaleY(1f).setDuration(600)
                .withEndAction(() -> {
                    if (binding != null) binding.focusRing.setVisibility(View.GONE);
                })
                .start();
    }

    @ExperimentalGetImage
    private void analyze(@NonNull ImageProxy imageProxy) {
        if (handled) {
            imageProxy.close();
            return;
        }
        Image mediaImage = imageProxy.getImage();
        if (mediaImage == null) {
            imageProxy.close();
            return;
        }

        InputImage image = InputImage.fromMediaImage(mediaImage, imageProxy.getImageInfo().getRotationDegrees());
        recognizer.process(image)
                .addOnSuccessListener(text -> handleRecognizedText(text.getText()))
                .addOnFailureListener(e -> Log.w(TAG, "OCR failed", e))
                .addOnCompleteListener(t -> imageProxy.close());
    }

    private void handleRecognizedText(String text) {
        if (handled || text == null || text.isEmpty()) return;

        String pan = findCardNumber(text);
        if (pan == null) return; // keep scanning until a valid number is seen

        handled = true;

        Intent result = new Intent();
        result.putExtra(EXTRA_CARD_NUMBER, pan);

        Matcher expiry = EXPIRY_PATTERN.matcher(text);
        if (expiry.find()) {
            result.putExtra(EXTRA_EXP_MONTH, expiry.group(1));
            result.putExtra(EXTRA_EXP_YEAR, expiry.group(2));
        }

        setResult(RESULT_OK, result);
        runOnUiThread(this::finish);
    }

    /** Returns the first Luhn-valid 13–19 digit number found, or null. */
    private String findCardNumber(String text) {
        Matcher matcher = PAN_PATTERN.matcher(text);
        while (matcher.find()) {
            String digits = matcher.group().replaceAll("[^0-9]", "");
            if (digits.length() >= 13 && digits.length() <= 19 && isLuhnValid(digits)) {
                return digits;
            }
        }
        return null;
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

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (analysisExecutor != null) analysisExecutor.shutdown();
        if (recognizer != null) recognizer.close();
        binding = null;
    }
}
