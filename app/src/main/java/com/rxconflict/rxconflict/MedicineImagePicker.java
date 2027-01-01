package com.rxconflict.rxconflict;

import android.content.Intent;

import androidx.activity.ComponentActivity;
import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.PickVisualMediaRequest;
import androidx.activity.result.contract.ActivityResultContracts.PickVisualMedia;

final class MedicineImagePicker {
    private final ActivityResultLauncher<PickVisualMediaRequest> launcher;

    MedicineImagePicker(ComponentActivity activity) {
        launcher = activity.registerForActivityResult(new PickVisualMedia(), uri -> {
            if (uri != null) {
                activity.startActivity(new Intent(activity, ScannerActivity.class).setData(uri));
            }
        });
    }

    void launch() {
        launcher.launch(new PickVisualMediaRequest.Builder()
                .setMediaType(PickVisualMedia.ImageOnly.INSTANCE)
                .build());
    }
}
