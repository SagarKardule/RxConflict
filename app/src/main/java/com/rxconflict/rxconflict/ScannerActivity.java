package com.rxconflict.rxconflict;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageCapture;
import androidx.camera.core.ImageCaptureException;
import androidx.camera.core.ImageProxy;
import androidx.camera.view.CameraController;
import androidx.camera.view.LifecycleCameraController;
import androidx.camera.view.PreviewView;
import androidx.core.content.ContextCompat;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;

import java.io.IOException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;


public class ScannerActivity extends AppCompatActivity {

    private PreviewView previewView;
    private Button btnCapture, btnFlash;
    private ProgressBar progressBar;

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
//        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.scannermain), (v, insets) -> {
//            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
//            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
//            return insets;
//        });


        previewView = findViewById(R.id.previewView);
        btnCapture = findViewById(R.id.btnCapture);
        btnFlash = findViewById(R.id.btnFlash);
        progressBar = findViewById(R.id.progressBar);

        ocrHelper = new OCRHelper();

        btnFlash.setEnabled(false);

        btnCapture.setOnClickListener(v -> captureImage());
        btnFlash.setOnClickListener(v -> toggleFlash());

        checkCameraPermission();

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
                            // Convert captured image for ML Kit
                            InputImage inputImage =
                                    InputImage.fromBitmap(
                                            image.toBitmap(),
                                            image.getImageInfo()
                                                    .getRotationDegrees()
                                    );

                            runOnUiThread(() -> {
                                if (!isDestroyed() && !isFinishing()) {
                                    performOCR(inputImage);
                                }
                            });

                        } catch (Exception e) {

                            runOnUiThread(() ->
                                    showError("Image conversion failed")
                            );

                        } finally {
                            image.close();
                        }
                    }

                    @Override
                    public void onError(
                            @NonNull ImageCaptureException exception) {

                        runOnUiThread(() ->
                                showError("Image capture failed")
                        );
                    }
                }
        );
    }

    private void performOCR(InputImage image) {

        ocrHelper.extractText(image, new OCRHelper.OCRCallback() {

            @Override
            public void onSuccess(Text result) {

                String extractedText = result.getText().trim();

                if (extractedText.isEmpty()) {
                    showError("No text detected. Try again.");
                    return;
                }

                Intent intent = new Intent();
                intent.putExtra("ocr_text", extractedText);

                setResult(RESULT_OK, intent);

                finish();
            }

            @Override
            public void onFailure(Exception e) {
                showError("Unable to recognize text");
            }
        });
    }

    private void showError(String message) {

        if (isDestroyed() || isFinishing()) return;

        processing = false;

        progressBar.setVisibility(View.GONE);

        btnCapture.setEnabled(
                previewView.getPreviewStreamState().getValue()
                        == PreviewView.StreamState.STREAMING
        );

        Toast.makeText(this, message, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onDestroy() {

        if (cameraController != null) {
            cameraController.unbind();
        }

        cameraExecutor.shutdown();
        ocrHelper.close();

        super.onDestroy();
    }
}