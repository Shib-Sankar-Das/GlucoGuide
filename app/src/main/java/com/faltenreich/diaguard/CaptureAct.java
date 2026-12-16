package com.faltenreich.diaguard;

import android.content.pm.PackageManager;
import android.view.View;
import android.widget.ImageButton;

import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

import com.journeyapps.barcodescanner.CaptureActivity;
import com.journeyapps.barcodescanner.DecoratedBarcodeView;

/** Code scanner with buttons to close it and to turn on the light. */
public class CaptureAct extends CaptureActivity {

    private boolean isTorchOn;

    @Override
    protected DecoratedBarcodeView initializeContent() {
        setContentView(R.layout.activity_capture);
        View controls = findViewById(R.id.controls);
        ViewCompat.setOnApplyWindowInsetsListener(controls, (view, insets) -> {
            androidx.core.graphics.Insets bars = insets.getInsets(
                WindowInsetsCompat.Type.systemBars() | WindowInsetsCompat.Type.displayCutout());
            view.setPadding(bars.left, bars.top, bars.right, bars.bottom);
            return insets;
        });
        findViewById(R.id.close).setOnClickListener(view -> finish());

        DecoratedBarcodeView scanner = findViewById(R.id.scanner);
        ImageButton torch = findViewById(R.id.torch);
        boolean hasTorch = getPackageManager().hasSystemFeature(PackageManager.FEATURE_CAMERA_FLASH);
        torch.setVisibility(hasTorch ? View.VISIBLE : View.GONE);
        torch.setOnClickListener(view -> {
            if (isTorchOn) {
                scanner.setTorchOff();
            } else {
                scanner.setTorchOn();
            }
        });
        // Also called if the light is switched with the volume keys
        scanner.setTorchListener(new DecoratedBarcodeView.TorchListener() {
            @Override
            public void onTorchOn() {
                showTorch(torch, true);
            }

            @Override
            public void onTorchOff() {
                showTorch(torch, false);
            }
        });
        return scanner;
    }

    private void showTorch(ImageButton torch, boolean isOn) {
        isTorchOn = isOn;
        torch.setImageResource(isOn ? R.drawable.care_ic_flash_on : R.drawable.care_ic_flash_off);
        torch.setContentDescription(getString(isOn ? R.string.scan_light_off : R.string.scan_light_on));
    }
}
