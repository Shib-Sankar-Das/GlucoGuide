package com.faltenreich.diaguard.feature.export.job.csv;

import android.os.AsyncTask;
import android.util.Log;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.feature.export.job.Export;
import com.faltenreich.diaguard.feature.export.job.ExportCallback;
import com.faltenreich.diaguard.feature.export.job.FileType;
import com.faltenreich.diaguard.shared.Helper;
import com.faltenreich.diaguard.shared.data.database.DatabaseHelper;
import com.faltenreich.diaguard.shared.data.database.dao.EntryDao;
import com.faltenreich.diaguard.shared.data.database.dao.EntryTagDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodEatenDao;
import com.faltenreich.diaguard.shared.data.database.dao.TagDao;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Entry;
import com.faltenreich.diaguard.shared.data.database.entity.EntryTag;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.shared.data.database.entity.Meal;
import com.faltenreich.diaguard.shared.data.database.entity.Measurement;
import com.faltenreich.diaguard.shared.data.database.entity.Tag;
import com.faltenreich.diaguard.shared.security.CsvSanitizer;
import com.opencsv.CSVWriterBuilder;
import com.opencsv.ICSVWriter;

import org.apache.commons.lang3.ArrayUtils;
import org.apache.commons.lang3.StringUtils;
import org.joda.time.DateTime;

import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Locale;

public class CsvExport extends AsyncTask<Void, String, File> {

    private static final String TAG = CsvExport.class.getSimpleName();

    private final CsvExportConfig config;

    public CsvExport(CsvExportConfig config) {
        this.config = config;
    }

    private ExportCallback getCallback() {
        return config.getCallback();
    }

    @Override
    protected File doInBackground(Void... params) {
        DateTime dateStart = config.getDateStart();
        DateTime dateEnd = config.getDateEnd();
        Category[] categories = config.getCategories();
        boolean isBackup = config.isBackup();

        File file = isBackup ?
            Export.getBackupFile(config, FileType.CSV) :
            Export.getExportFile(config);
        try (ICSVWriter writer = new CSVWriterBuilder(new FileWriter(file))
            .withSeparator(CsvMeta.CSV_DELIMITER)
            .build()) {

            if (isBackup) {
                // Meta information to detect the data scheme in future iterations
                String[] meta = new String[]{
                    CsvMeta.CSV_KEY_META,
                    Integer.toString(DatabaseHelper.getVersion())};
                writer.writeNext(meta);

                List<Tag> tags = TagDao.getInstance().getAll();
                for (Tag tag : tags) {
                    writer.writeNext(ArrayUtils.add(tag.getValuesForBackup(), 0, tag.getKeyForBackup()));
                }

                Map<Long, Food> foods = new LinkedHashMap<>();
                for (Food food : FoodDao.getInstance().getAllFromUser()) {
                    foods.put(food.getId(), food);
                }
                // Meals may also contain food from the online database or of another language
                for (FoodEaten foodEaten : FoodEatenDao.getInstance().getAll()) {
                    if (foodEaten.getFood() != null) {
                        foods.put(foodEaten.getFood().getId(), foodEaten.getFood());
                    }
                }
                for (Food food : foods.values()) {
                    writer.writeNext(ArrayUtils.add(food.getValuesForBackup(), 0, food.getKeyForBackup()));
                }
            }

            List<Entry> entries = dateStart != null && dateEnd != null ?
                EntryDao.getInstance().getEntriesBetween(dateStart, dateEnd) :
                EntryDao.getInstance().getAll();
            int position = 0;
            for (Entry entry : entries) {
                publishProgress(String.format(Locale.getDefault(), "%s %d/%d",
                    config.getContext().getString(R.string.entry),
                    position,
                    entries.size())
                );

                if (isBackup) {
                    for (String[] line : getLinesForBackup(entry)) {
                        writer.writeNext(line);
                    }
                } else {
                    String dateTime = String.format("%s %s",
                        Helper.getDateFormat().print(entry.getDate()),
                        Helper.getTimeFormat().print(entry.getDate())
                    );
                    writer.writeNext(new String[] { dateTime});

                    if (config.exportNotes() && !StringUtils.isBlank(entry.getNote())) {
                        writer.writeNext(new String[] {
                            config.getContext().getString(R.string.note),
                            CsvSanitizer.escape(entry.getNote())
                        });
                    }
                    if (config.exportTags()) {
                        List<String> tags = new ArrayList<>();
                        for (EntryTag entryTag : EntryTagDao.getInstance().getAll(entry)) {
                            Tag tag = entryTag.getTag();
                            if (tag != null) {
                                tags.addAll(Arrays.asList(entryTag.getValuesForExport(config.getContext())));
                            }
                        }
                        if (!tags.isEmpty()) {
                            writer.writeNext(new String[]{
                                config.getContext().getString(R.string.tags),
                                CsvSanitizer.escape(StringUtils.join(tags, ", "))
                            });
                        }
                    }

                    List<Measurement> measurements = categories != null ?
                        EntryDao.getInstance().getMeasurements(entry, categories) :
                        EntryDao.getInstance().getMeasurements(entry);
                    for (Measurement measurement : measurements) {
                        writer.writeNext(CsvSanitizer.escape(measurement.getValuesForExport(config.getContext())));
                    }
                }

                position++;
            }

            // The writer remembers failures, e.g. a full storage, instead of throwing them
            if (writer.checkError()) {
                throw new IOException("File could not be written completely");
            }
        } catch (IOException exception) {
            Log.e(TAG, exception.toString());
            if (file != null && file.exists() && !file.delete()) {
                Log.e(TAG, "Incomplete file could not be deleted");
            }
            return null;
        }

        return file;
    }

    /** Everything that belongs to an entry, including data of categories that are currently hidden */
    static List<String[]> getLinesForBackup(Entry entry) {
        List<String[]> lines = new ArrayList<>();
        lines.add(ArrayUtils.add(entry.getValuesForBackup(), 0, entry.getKeyForBackup()));

        for (Measurement measurement : EntryDao.getInstance().getMeasurements(entry, Category.values())) {
            lines.add(ArrayUtils.add(measurement.getValuesForBackup(), 0, measurement.getKeyForBackup()));

            if (measurement instanceof Meal) {
                for (FoodEaten foodEaten : ((Meal) measurement).getFoodEaten()) {
                    if (foodEaten.getMeal() != null && foodEaten.getFood() != null) {
                        lines.add(ArrayUtils.add(foodEaten.getValuesForBackup(), 0, foodEaten.getKeyForBackup()));
                    }
                }
            }
        }

        for (EntryTag entryTag : EntryTagDao.getInstance().getAll(entry)) {
            if (entryTag.getEntry() != null && entryTag.getTag() != null) {
                lines.add(ArrayUtils.add(entryTag.getValuesForBackup(), 0, entryTag.getKeyForBackup()));
            }
        }
        return lines;
    }

    @Override
    protected void onProgressUpdate(String... message) {
        if (getCallback() != null) {
            getCallback().onProgress(message[0]);
        }
    }

    @Override
    protected void onPostExecute(File file) {
        super.onPostExecute(file);
        if (getCallback() != null) {
            if (file != null) {
                getCallback().onSuccess(file, FileType.CSV.mimeType);
            } else {
                getCallback().onError(config.getContext().getString(R.string.error_unexpected));
            }
        }
    }
}
