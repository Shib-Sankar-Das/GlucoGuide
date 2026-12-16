package com.faltenreich.diaguard.feature.export.job.csv;

import android.os.AsyncTask;
import android.util.Log;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.faltenreich.diaguard.feature.datetime.DateTimeUtils;
import com.faltenreich.diaguard.feature.export.job.Export;
import com.faltenreich.diaguard.feature.export.job.FileType;
import com.faltenreich.diaguard.feature.export.job.ImportCallback;
import com.faltenreich.diaguard.feature.export.job.date.DateStrategy;
import com.faltenreich.diaguard.shared.Helper;
import com.faltenreich.diaguard.shared.data.database.Database;
import com.faltenreich.diaguard.shared.data.database.DatabaseHelper;
import com.faltenreich.diaguard.shared.data.database.dao.EntryDao;
import com.faltenreich.diaguard.shared.data.database.dao.EntryTagDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodEatenDao;
import com.faltenreich.diaguard.shared.data.database.dao.MeasurementDao;
import com.faltenreich.diaguard.shared.data.database.dao.TagDao;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Entry;
import com.faltenreich.diaguard.shared.data.database.entity.EntryTag;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.shared.data.database.entity.Meal;
import com.faltenreich.diaguard.shared.data.database.entity.Measurement;
import com.faltenreich.diaguard.shared.data.database.entity.Tag;
import com.faltenreich.diaguard.shared.data.database.entity.deprecated.CategoryDeprecated;
import com.faltenreich.diaguard.shared.data.primitive.FloatUtils;
import com.j256.ormlite.misc.TransactionManager;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;

import org.apache.commons.lang3.StringUtils;
import org.joda.time.DateTime;
import org.joda.time.DateTimeZone;
import org.joda.time.LocalDateTime;
import org.joda.time.format.DateTimeFormat;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;

public class CsvImport extends AsyncTask<Void, Void, Boolean> {

    private static final String TAG = CsvImport.class.getSimpleName();

    @NonNull
    private final InputStream inputStream;

    @Nullable
    private DateStrategy dateStrategy;

    @Nullable
    private ImportCallback callback;

    public CsvImport(@NonNull InputStream inputStream) {
        this.inputStream = inputStream;
    }

    public void setCallback(@Nullable ImportCallback callback) {
        this.callback = callback;
    }

    public void setDateStrategy(@Nullable DateStrategy dateStrategy) {
        this.dateStrategy = dateStrategy;
    }

    @Override
    protected Boolean doInBackground(Void... params) {
        try (CSVReader reader = new CSVReaderBuilder(new InputStreamReader(inputStream, StandardCharsets.UTF_8))
            .withCSVParser(new CSVParserBuilder()
                .withSeparator(CsvMeta.CSV_DELIMITER)
                .build())
            .build()) {
            // All or nothing, because half of a backup would be hard to recognize
            TransactionManager.callInTransaction(
                Database.getInstance().getDatabaseHelper().getConnectionSource(),
                () -> {
                    importFrom(reader);
                    return null;
                });
            return true;

        } catch (Exception exception) {
            Log.e(TAG, exception.toString());
            return false;
        }
    }

    private void importFrom(CSVReader reader) throws Exception {
        String[] nextLine = reader.readNext();
        if (nextLine == null) {
            throw new IOException("File is empty");
        }

        // First version was without meta information
        if (!nextLine[0].equals(CsvMeta.CSV_KEY_META)) {
            importFromVersion1_0(reader, nextLine);
        } else {
            int databaseVersion = Integer.parseInt(nextLine[1]);
            if (databaseVersion == DatabaseHelper.DATABASE_VERSION_1_1) {
                importFromVersion1_1(reader, nextLine);
            } else if (databaseVersion <= DatabaseHelper.DATABASE_VERSION_2_2) {
                importFromVersion2_2(reader, nextLine);
            } else {
                importFromVersion3_0(reader, nextLine);
            }
        }
    }

    private void importFromVersion1_0(CSVReader reader, String[] nextLine) throws Exception {
        while (nextLine != null) {
            Entry entry = new Entry();
            entry.setDate(DateTimeFormat.forPattern(Export.BACKUP_DATE_FORMAT).parseDateTime(nextLine[1]));
            String note = nextLine[2];
            entry.setNote(note != null && note.length() > 0 ? note : null);
            EntryDao.getInstance().createOrUpdate(entry);
            try {
                CategoryDeprecated categoryDeprecated = Helper.valueOf(CategoryDeprecated.class, nextLine[2]);
                Category category = categoryDeprecated.toUpdate();
                Measurement measurement = category.toClass().newInstance();
                measurement.setValues(FloatUtils.parseNumber(nextLine[0]));
                measurement.setEntry(entry);
                MeasurementDao.getInstance(category.toClass()).createOrUpdate(measurement);
            } catch (InstantiationException exception) {
                Log.e(TAG, exception.toString());
            } catch (IllegalAccessException exception) {
                Log.e(TAG, exception.toString());
            }
            nextLine = reader.readNext();
        }
    }

    @SuppressWarnings("ParameterCanBeLocal")
    private void importFromVersion1_1(CSVReader reader, String[] nextLine) throws Exception {
        Entry entry = null;
        while ((nextLine = reader.readNext()) != null) {
            String key = nextLine[0];
            if (key.equalsIgnoreCase(Entry.BACKUP_KEY)) {
                entry = new Entry();
                entry.setDate(DateTimeFormat.forPattern(Export.BACKUP_DATE_FORMAT).parseDateTime(nextLine[1]));
                String note = nextLine[2];
                entry.setNote(note != null && note.length() > 0 ? note : null);
                entry = EntryDao.getInstance().createOrUpdate(entry);
            } else if (key.equalsIgnoreCase(Measurement.BACKUP_KEY) && entry != null) {
                try {
                    CategoryDeprecated categoryDeprecated = Helper.valueOf(CategoryDeprecated.class, nextLine[2]);
                    Category category = categoryDeprecated.toUpdate();
                    Measurement measurement = category.toClass().newInstance();
                    measurement.setValues(FloatUtils.parseNumber(nextLine[1]));
                    measurement.setEntry(entry);
                    MeasurementDao.getInstance(category.toClass()).createOrUpdate(measurement);
                } catch (InstantiationException exception) {
                    Log.e(TAG, exception.toString());
                } catch (IllegalAccessException exception) {
                    Log.e(TAG, exception.toString());
                }
            }
        }
    }

    @SuppressWarnings("ParameterCanBeLocal")
    private void importFromVersion2_2(CSVReader reader, String[] nextLine) throws Exception {
        Entry entry = null;
        while ((nextLine = reader.readNext()) != null) {
            String key = nextLine[0];
            if (key.equalsIgnoreCase(Entry.BACKUP_KEY)) {
                entry = new Entry();
                entry.setDate(DateTimeFormat.forPattern(Export.BACKUP_DATE_FORMAT).parseDateTime(nextLine[1]));
                String note = nextLine[2];
                entry.setNote(note != null && note.length() > 0 ? note : null);
                entry = EntryDao.getInstance().createOrUpdate(entry);
            } else if (key.equalsIgnoreCase(Measurement.BACKUP_KEY) && entry != null) {
                try {
                    Category category = Helper.valueOf(Category.class, nextLine[1]);
                    Measurement measurement = category.toClass().newInstance();

                    List<Float> valueList = new ArrayList<>();
                    for (int position = 2; position < nextLine.length; position++) {
                        String valueString = nextLine[position];
                        try {
                            valueList.add(FloatUtils.parseNumber(valueString));
                        } catch (NumberFormatException exception) {
                            Log.e(TAG, exception.toString());
                        }
                    }
                    float[] values = new float[valueList.size()];
                    for (int position = 0; position < valueList.size(); position++) {
                        values[position] = valueList.get(position);
                    }
                    measurement.setValues(values);
                    measurement.setEntry(entry);
                    MeasurementDao.getInstance(category.toClass()).createOrUpdate(measurement);
                } catch (InstantiationException exception) {
                    Log.e(TAG, exception.toString());
                } catch (IllegalAccessException exception) {
                    Log.e(TAG, exception.toString());
                }
            }
        }
    }

    @SuppressWarnings("ParameterCanBeLocal")
    private void importFromVersion3_0(CSVReader reader, String[] nextLine) throws Exception {
        // Lines of one entry are collected first in order to recognize entries that have already been imported
        List<String[]> entryLines = new ArrayList<>();
        while ((nextLine = reader.readNext()) != null) {
            switch (nextLine[0]) {
                case Tag.BACKUP_KEY:
                    if (nextLine.length >= 2) {
                        String tagName = nextLine[1];
                        if (TagDao.getInstance().getByName(tagName) == null) {
                            Tag tag = new Tag();
                            tag.setName(nextLine[1]);
                            TagDao.getInstance().createOrUpdate(tag);
                        }
                    }
                    break;
                case Food.BACKUP_KEY:
                    if (nextLine.length >= 5) {
                        String foodName = nextLine[1];
                        Food food = FoodDao.getInstance().get(foodName);
                        if (food == null) {
                            food = Food.fromBackup(Arrays.copyOfRange(nextLine, 1, nextLine.length));
                            if (food.getLanguageCode() == null) {
                                // Food without language would be hidden
                                food.setLanguageCode(Helper.getLanguageCode());
                            }
                            FoodDao.getInstance().createOrUpdate(food);
                        } else if (food.isDeleted()) {
                            // Reactivate previously deleted food that is being re-imported
                            food.setDeletedAt(null);
                            FoodDao.getInstance().createOrUpdate(food);
                        }
                    }
                    break;
                case Entry.BACKUP_KEY:
                    importEntry(entryLines);
                    entryLines.clear();
                    entryLines.add(nextLine);
                    break;
                case Measurement.BACKUP_KEY:
                case EntryTag.BACKUP_KEY:
                case FoodEaten.BACKUP_KEY:
                    if (!entryLines.isEmpty()) {
                        entryLines.add(nextLine);
                    }
                    break;
            }
        }
        importEntry(entryLines);
    }

    private void importEntry(List<String[]> lines) throws Exception {
        if (lines.isEmpty() || lines.get(0).length < 3) {
            return;
        }

        String[] entryLine = lines.get(0);
        DateTime dateTime = parseDateTime(entryLine[1]);
        if (dateStrategy != null) {
            dateTime = dateStrategy.convertDate(dateTime);
        } else if (isAlreadyImported(dateTime, lines)) {
            return;
        }

        Entry entry = new Entry();
        entry.setDate(dateTime);
        entry.setNote(StringUtils.isEmpty(entryLine[2]) ? null : entryLine[2]);
        entry = EntryDao.getInstance().createOrUpdate(entry);
        if (entry == null) {
            throw new IOException("Entry could not be stored");
        }

        Meal lastMeal = null;
        for (String[] line : lines.subList(1, lines.size())) {
            switch (line[0]) {
                case Measurement.BACKUP_KEY:
                    Measurement measurement = importMeasurement(entry, line);
                    if (measurement instanceof Meal) {
                        lastMeal = (Meal) measurement;
                    }
                    break;
                case EntryTag.BACKUP_KEY:
                    Tag tag = line.length >= 2 ? TagDao.getInstance().getByName(line[1]) : null;
                    if (tag != null) {
                        EntryTag entryTag = new EntryTag();
                        entryTag.setEntry(entry);
                        entryTag.setTag(tag);
                        EntryTagDao.getInstance().createOrUpdate(entryTag);
                    }
                    break;
                case FoodEaten.BACKUP_KEY:
                    Food food = line.length >= 3 ? FoodDao.getInstance().get(line[1]) : null;
                    if (lastMeal != null && food != null) {
                        FoodEaten foodEaten = new FoodEaten();
                        foodEaten.setMeal(lastMeal);
                        foodEaten.setFood(food);
                        foodEaten.setAmountInGrams(FloatUtils.parseNumber(line[2]));
                        FoodEatenDao.getInstance().createOrUpdate(foodEaten);
                    }
                    break;
            }
        }
    }

    @Nullable
    private Measurement importMeasurement(Entry entry, String[] line) throws Exception {
        Category category = line.length >= 3 ? Helper.valueOf(Category.class, line[1]) : null;
        if (category == null) {
            return null;
        }

        float[] values = new float[line.length - 2];
        for (int position = 0; position < values.length; position++) {
            try {
                values[position] = FloatUtils.parseNumber(line[position + 2]);
            } catch (NumberFormatException exception) {
                // Keeps the position of the following values, e.g. basal insulin must not become a correction
                Log.e(TAG, exception.toString());
            }
        }

        Measurement measurement = category.toClass().newInstance();
        measurement.setValues(values);
        measurement.setEntry(entry);
        //noinspection unchecked
        MeasurementDao.getInstance(category.toClass()).createOrUpdate(measurement);
        return measurement;
    }

    /** Importing a backup twice must not double entries, because this would also double insulin and carbohydrates */
    private boolean isAlreadyImported(DateTime dateTime, List<String[]> lines) {
        for (Entry entry : EntryDao.getInstance().getEntriesAt(dateTime)) {
            if (describe(CsvExport.getLinesForBackup(entry)).equals(describe(lines))) {
                return true;
            }
        }
        return false;
    }

    /** Independent of the order, because users can sort categories */
    static List<String> describe(List<String[]> lines) {
        List<String> descriptions = new ArrayList<>();
        for (String[] line : lines) {
            StringBuilder description = new StringBuilder();
            for (String value : line) {
                description.append(value != null ? value : "").append(CsvMeta.CSV_DELIMITER);
            }
            descriptions.add(description.toString());
        }
        Collections.sort(descriptions);
        return descriptions;
    }

    /** Entries may have been stored in a time zone, in which the clocks are changed at another time */
    static DateTime parseDateTime(String text) {
        LocalDateTime dateTime = DateTimeFormat.forPattern(Export.BACKUP_DATE_FORMAT).parseLocalDateTime(text);
        return DateTimeUtils.toDateTime(dateTime, DateTimeZone.getDefault());
    }

    @Override
    protected void onPostExecute(Boolean success) {
        if (callback != null) {
            if (success) {
                callback.onSuccess(FileType.CSV.mimeType);
            } else {
                callback.onError();
            }
        }
    }
}
