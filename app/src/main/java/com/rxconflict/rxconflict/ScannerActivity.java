package com.rxconflict.rxconflict;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Bitmap;
import android.graphics.ImageDecoder;
import android.graphics.Matrix;
import android.net.Uri;
import android.os.Bundle;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.annotation.StringRes;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.view.CameraController;
import androidx.camera.view.LifecycleCameraController;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.view.WindowCompat;

import com.google.gson.JsonObject;
import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.rxconflict.rxconflict.helpers.RetrofitClient;
import com.rxconflict.rxconflict.helpers.ScanSession;
import com.rxconflict.rxconflict.helpers.SessionManager;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import retrofit2.Call;
import retrofit2.Callback;
import retrofit2.Response;


public class ScannerActivity extends AppCompatActivity {

    private PreviewView previewView;
    private Button btnCapture, btnFlash;
    private ProgressBar progressBar;

    private Call<JsonObject> extraction;

    private LifecycleCameraController cameraController;
    private OCRHelper ocrHelper;

    private final ExecutorService cameraExecutor =
            Executors.newSingleThreadExecutor();

    private boolean flashEnabled = false;
    private boolean processing = false;

    // Request camera permission
    private final ActivityResultLauncher<String> permissionLauncher =
            registerForActivityResult(
                    new ActivityResultContracts.RequestPermission(),
                    granted -> {

                        if (granted) {
                            startCamera();
                        } else {
                            Toast.makeText(this,
                                    "Camera permission denied",
                                    Toast.LENGTH_SHORT).show();
                            finish();
                        }
                    }
            );


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_scanner);

        progressBar = findViewById(R.id.progressBar);
        ocrHelper = new OCRHelper();

        Uri importedImage = getIntent().getData();
        if (importedImage != null) {
            importImage(importedImage);
            return;
        }

        previewView = findViewById(R.id.previewView);
        btnCapture = findViewById(R.id.btnCapture);
        btnFlash = findViewById(R.id.btnFlash);
        btnFlash.setEnabled(false);
        btnCapture.setOnClickListener(v -> captureImage());
        btnFlash.setOnClickListener(v -> toggleFlash());

        checkCameraPermission();
    }

    private void importImage(Uri uri) {
        findViewById(R.id.cameraContent).setVisibility(View.GONE);
        progressBar.setVisibility(View.VISIBLE);
        cameraExecutor.execute(() -> {
            try {
                ImageDecoder.Source source = ImageDecoder.createSource(getContentResolver(), uri);
                Bitmap bitmap = ImageDecoder.decodeBitmap(source, (decoder, info, src) -> {
                    decoder.setAllocator(ImageDecoder.ALLOCATOR_SOFTWARE);
                    int longest = Math.max(info.getSize().getWidth(), info.getSize().getHeight());
                    decoder.setTargetSampleSize((int) Math.ceil(longest / 2560.0));
                });
                // ImageDecoder already applies the photo's orientation.
                processPhoto(bitmap, 0);
            } catch (IOException | RuntimeException e) {
                runOnUiThread(() -> showError(R.string.image_read_failed));
            }
        });
    }

    private void checkCameraPermission() {

        if (ContextCompat.checkSelfPermission(
                this, Manifest.permission.CAMERA)
                == PackageManager.PERMISSION_GRANTED) {

            startCamera();

        } else {
            permissionLauncher.launch(Manifest.permission.CAMERA);
        }
    }

    private void startCamera() {

        try {
            cameraController = new LifecycleCameraController(this);

            cameraController.setCameraSelector(
                    CameraSelector.DEFAULT_BACK_CAMERA
            );

            cameraController.setEnabledUseCases(
                    CameraController.IMAGE_CAPTURE
            );

            cameraController.setTapToFocusEnabled(true);
            cameraController.setPinchToZoomEnabled(true);

            previewView.setController(cameraController);

            cameraController.bindToLifecycle(this);

            previewView.getPreviewStreamState().observe(this, state -> {

                boolean ready = state == PreviewView.StreamState.STREAMING;

                btnCapture.setEnabled(ready && !processing);

                btnFlash.setEnabled(
                        ready
                                && cameraController.getCameraInfo() != null
                                && cameraController.getCameraInfo().hasFlashUnit()
                );
            });

            var initialization = cameraController.getInitializationFuture();

            initialization.addListener(() -> {
                try {
                    initialization.get();

                    if (!cameraController.hasCamera(
                            CameraSelector.DEFAULT_BACK_CAMERA)) {
                        cameraUnavailable();
                    }

                } catch (Exception e) {
                    cameraUnavailable();
                }
            }, ContextCompat.getMainExecutor(this));

        } catch (Exception e) {
            cameraUnavailable();
        }
    }

    private void cameraUnavailable() {
        if (isDestroyed() || isFinishing()) return;

        Toast.makeText(this,
                "Back camera unavailable",
                Toast.LENGTH_SHORT).show();

        finish();
    }

    private void toggleFlash() {

        if (cameraController == null) return;

        flashEnabled = !flashEnabled;

        cameraController.enableTorch(flashEnabled);

        btnFlash.setText(flashEnabled ? "Flash ON" : "Flash OFF");
    }

    private void captureImage() {

        if (cameraController == null || processing) return;

        processing = true;

        btnCapture.setEnabled(false);
        progressBar.setVisibility(View.VISIBLE);

        cameraController.takePicture(
                cameraExecutor,
                new ImageCapture.OnImageCapturedCallback() {

                    @Override
                    public void onCaptureSuccess(
                            @NonNull ImageProxy image) {

                        try {
                            processPhoto(image.toBitmap(), image.getImageInfo().getRotationDegrees());
                        } catch (RuntimeException e) {
                            runOnUiThread(() -> showError(R.string.image_read_failed));
                        } finally {
                            image.close();
                        }
                    }

                    @Override
                    public void onError(@NonNull ImageCaptureException exception) {
                        runOnUiThread(() -> showError(R.string.image_capture_failed));
                    }
                }
        );
    }

    // Run on the image executor. Keep the original resolution for OCR, but only retain a preview.
    private void processPhoto(Bitmap bitmap, int rotation) {
        float scale = Math.min(1f, 960f / Math.max(bitmap.getWidth(), bitmap.getHeight()));
        Matrix matrix = new Matrix();
        matrix.setScale(scale, scale);
        matrix.postRotate(rotation);
        Bitmap preview = Bitmap.createBitmap(bitmap, 0, 0, bitmap.getWidth(), bitmap.getHeight(),
                matrix, true);
        InputImage image = InputImage.fromBitmap(bitmap, rotation);

        runOnUiThread(() -> {
            if (isDestroyed() || isFinishing()) return;
            if (getIntent().getData() != null) {
                ImageView importPreview = findViewById(R.id.importPreview);
                importPreview.setImageBitmap(preview);
                importPreview.setVisibility(View.VISIBLE);
            }
            performOCR(image, preview);
        });
    }

    private void performOCR(InputImage image, Bitmap preview) {
        ocrHelper.extractText(image, new OCRHelper.OCRCallback() {
            @Override
            public void onSuccess(Text result) {
                if (isDestroyed() || isFinishing()) return;
                String text = result.getText().trim();
                if (text.isEmpty()) {
                    showError(R.string.no_label_text);
                    return;
                }
                extractMedicine(text, preview);
            }

            @Override
            public void onFailure(Exception e) {
                showError(R.string.ocr_failed);
            }
        });
    }

    private void extractMedicine(String text, Bitmap preview) {
        JsonObject request = new JsonObject();
        request.addProperty("ocr_text", text);
        Log.d("et", text);
        extraction = RetrofitClient.getApi().extract(request);
        extraction.enqueue(new Callback<JsonObject>() {
            @Override
            public void onResponse(Call<JsonObject> call, Response<JsonObject> response) {
                if (isDestroyed() || isFinishing()) return;
                JsonObject medicine = response.body();
                if (!response.isSuccessful() || medicine == null) {
                    showError(R.string.extraction_failed);
                    return;
                }
                // A second side belongs to the open draft, not a new session entry.
                if (getIntent().getBooleanExtra(ReviewMedicineActivity.ADD_SIDE, false)) {
                    if (!ScanSession.isValidMedicine(medicine)) {
                        showError(R.string.medicine_not_identified);
                        return;
                    }
                    setResult(RESULT_OK, new Intent().putExtra(
                            ReviewMedicineActivity.ADD_SIDE, medicine.toString()));
                    finish();
                    return;
                }
                if (!SessionManager.getSession().startReview(medicine, preview)) {
                    showError(R.string.medicine_not_identified);
                    return;
                }
                startActivity(new Intent(ScannerActivity.this, ReviewMedicineActivity.class));
                finish();
            }

            @Override
            public void onFailure(Call<JsonObject> call, Throwable t) {
                if (!call.isCanceled()) showError(R.string.extraction_failed);
            }
        });
    }

    private void showError(@StringRes int message) {
        if (isDestroyed() || isFinishing()) return;

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
        if (getIntent().getData() != null) {
            finish();
            return;
        }

        processing = false;
        progressBar.setVisibility(View.GONE);
        btnCapture.setEnabled(previewView.getPreviewStreamState().getValue()
                == PreviewView.StreamState.STREAMING);
    }

    @Override
    protected void onDestroy() {

        if (cameraController != null) {
            cameraController.unbind();
        }

        if (extraction != null) extraction.cancel();
        cameraExecutor.shutdown();
        ocrHelper.close();

        super.onDestroy();
    }
}