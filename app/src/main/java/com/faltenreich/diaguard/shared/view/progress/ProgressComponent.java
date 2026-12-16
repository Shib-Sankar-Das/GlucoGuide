package com.faltenreich.diaguard.shared.view.progress;

import android.content.Context;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;

import com.faltenreich.diaguard.R;

/** Blocks the page while it waits. It closes together with the page, for example when the screen is rotated. */
public class ProgressComponent implements DefaultLifecycleObserver {

    private AlertDialog dialog;
    private TextView messageLabel;

    public void show(Context context) {
        dismiss();
        dialog = new AlertDialog.Builder(context)
            .setView(R.layout.dialog_wait)
            .setCancelable(false)
            .create();
        dialog.show();
        messageLabel = dialog.findViewById(R.id.message);
        setMessage(context.getString(R.string.backup_import_progress));
        if (context instanceof LifecycleOwner) {
            ((LifecycleOwner) context).getLifecycle().addObserver(this);
        }
    }

    public void setMessage(String message) {
        if (messageLabel != null) {
            messageLabel.setText(message);
        }
    }

    public void dismiss() {
        if (dialog != null) {
            dialog.dismiss();
            dialog = null;
            messageLabel = null;
        }
    }

    @Override
    public void onDestroy(@NonNull LifecycleOwner owner) {
        dismiss();
    }
}
