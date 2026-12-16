package com.faltenreich.diaguard.feature.preference.backup;

import android.app.Activity;
import android.content.Context;
import android.net.Uri;

import androidx.annotation.NonNull;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.feature.export.job.Export;
import com.faltenreich.diaguard.feature.export.job.ExportCallback;
import com.faltenreich.diaguard.feature.export.job.ImportCallback;
import com.faltenreich.diaguard.feature.export.job.csv.CsvExportConfig;
import com.faltenreich.diaguard.shared.data.file.FileUtils;
import com.faltenreich.diaguard.shared.event.Events;
import com.faltenreich.diaguard.shared.event.file.BackupImportedEvent;
import com.faltenreich.diaguard.shared.view.ViewUtils;
import com.faltenreich.diaguard.shared.view.progress.ProgressComponent;

import java.io.File;
import java.lang.ref.WeakReference;

public class Backup {

    private final ProgressComponent progressComponent = new ProgressComponent();

    public void exportBackup(Context context) {
        progressComponent.show(context);

        Context applicationContext = context.getApplicationContext();
        WeakReference<Context> contextReference = new WeakReference<>(context);
        ExportCallback callback = new ExportCallback() {

            @Override
            public void onProgress(@NonNull String message) {
                progressComponent.setMessage(message);
            }

            @Override
            public void onSuccess(@NonNull File file, @NonNull String mimeType) {
                progressComponent.dismiss();
                Context context = contextReference.get();
                if (context instanceof Activity && !((Activity) context).isDestroyed()) {
                    FileUtils.shareFile(context, file, R.string.backup_store);
                } else {
                    // The page has been closed in the meantime, but the file is listed in the history of exports
                    ViewUtils.showToast(applicationContext, applicationContext.getString(R.string.export_complete, file.getName()));
                }
            }

            @Override
            public void onError(@NonNull String message) {
                progressComponent.dismiss();
                ViewUtils.showToast(applicationContext, message);
            }
        };
        Export.exportCsv(new CsvExportConfig(context, callback));
    }

    public void searchBackups(Activity activity) {
        String mimeType = "text/*"; // Workaround: text/csv does not work for all apps
        FileUtils.searchFiles(activity, mimeType, BackupImportPreference.REQUEST_CODE_BACKUP_IMPORT);
    }

    public void importBackup(Context context, Uri uri) {
        progressComponent.show(context);
        Context applicationContext = context.getApplicationContext();
        Export.importCsv(context, uri, new ImportCallback() {

            @Override
            public void onSuccess(String mimeType) {
                progressComponent.dismiss();
                ViewUtils.showToast(applicationContext, applicationContext.getString(R.string.backup_complete));
                Events.post(new BackupImportedEvent());
            }

            @Override
            public void onError() {
                progressComponent.dismiss();
                ViewUtils.showToast(applicationContext, applicationContext.getString(R.string.error_import));
            }
        });
    }
}
