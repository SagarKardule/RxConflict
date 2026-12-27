package com.rxconflict.rxconflict;

import android.graphics.Bitmap;

import com.google.mlkit.vision.common.InputImage;
import com.google.mlkit.vision.text.Text;
import com.google.mlkit.vision.text.TextRecognition;
import com.google.mlkit.vision.text.TextRecognizer;
import com.google.mlkit.vision.text.latin.TextRecognizerOptions;

public class OCRHelper {

    private final TextRecognizer recognizer;

    public OCRHelper() {
        recognizer = TextRecognition.getClient(
                TextRecognizerOptions.DEFAULT_OPTIONS
        );
    }

    public interface OCRCallback {
        void onSuccess(Text result);
        void onFailure(Exception e);
    }

    public void extractText(InputImage image, OCRCallback callback) {

        recognizer.process(image)
                .addOnSuccessListener(callback::onSuccess)
                .addOnFailureListener(callback::onFailure);
    }

    public void extractText(Bitmap bitmap, OCRCallback callback) {

        InputImage image = InputImage.fromBitmap(bitmap, 0);
        extractText(image, callback);
    }

    public void close() {
        recognizer.close();
    }
}
