package com.faltenreich.diaguard.feature.export.job.csv;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;
import android.net.Uri;

import androidx.annotation.Nullable;
import androidx.core.content.FileProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;
import androidx.test.platform.app.InstrumentationRegistry;

import com.faltenreich.diaguard.feature.export.job.ExportCallback;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.data.database.dao.EntryDao;
import com.faltenreich.diaguard.shared.data.database.dao.EntryTagDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodEatenDao;
import com.faltenreich.diaguard.shared.data.database.dao.MeasurementDao;
import com.faltenreich.diaguard.shared.data.database.dao.TagDao;
import com.faltenreich.diaguard.shared.data.database.entity.BloodSugar;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Entry;
import com.faltenreich.diaguard.shared.data.database.entity.EntryTag;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.shared.data.database.entity.Insulin;
import com.faltenreich.diaguard.shared.data.database.entity.Meal;
import com.faltenreich.diaguard.shared.data.database.entity.Measurement;
import com.faltenreich.diaguard.shared.data.database.entity.Pulse;
import com.faltenreich.diaguard.shared.data.database.entity.Tag;
import com.faltenreich.diaguard.test.junit.rule.CleanUpData;
import com.faltenreich.diaguard.test.junit.rule.GrantRuntimePermissions;

import org.joda.time.DateTime;
import org.junit.After;
import org.junit.Before;
import org.junit.Rule;
import org.junit.Test;
import org.junit.rules.TestRule;
import org.junit.runner.RunWith;

import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.List;

/** A backup is the only way to take the diary to another phone, so nothing may get lost or doubled. */
@RunWith(AndroidJUnit4.class)
public class BackupTest {

    private static final DateTime DATE = new DateTime(2026, 3, 5, 8, 15);

    @Rule public final TestRule dataCleanUp = new CleanUpData();
    @Rule public final TestRule grantPermissions = new GrantRuntimePermissions();

    private File backup;

    @Before
    public void setup() {
        deleteEverything();
    }

    @After
    public void cleanUp() {
        PreferenceStore.getInstance().setCategoryActive(Category.PULSE, true);
        if (backup != null) {
            assertTrue(backup.delete());
        }
    }

    @Test
    public void importingBackup_shouldRestoreEverything() throws Exception {
        createEntry();
        backup = export();
        deleteEverything();

        assertTrue(importFrom(backup));
        assertDiary();
    }

    @Test
    public void importingBackup_shouldRestoreCategoriesThatAreHidden() throws Exception {
        createEntry();
        PreferenceStore.getInstance().setCategoryActive(Category.PULSE, false);
        backup = export();
        deleteEverything();

        assertTrue(importFrom(backup));
        PreferenceStore.getInstance().setCategoryActive(Category.PULSE, true);
        assertDiary();
    }

    @Test
    public void importingBackupTwice_shouldNotDoubleAnything() throws Exception {
        createEntry();
        backup = export();

        assertTrue(importFrom(backup));
        assertTrue(importFrom(backup));
        assertDiary();
    }

    @Test
    public void importingBrokenBackup_shouldChangeNothing() throws Exception {
        createEntry();
        backup = export();
        try (FileOutputStream stream = new FileOutputStream(backup, true)) {
            stream.write("\"entry\";\"2026-03-06 08:15:00\";\"New\"\n\"entry\";\"no date\";\"\"\n".getBytes(StandardCharsets.UTF_8));
        }

        assertFalse(importFrom(backup));
        assertDiary();
    }

    @Test
    public void backup_shouldBeReadableForOtherApps() throws Exception {
        createEntry();
        backup = export();

        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        Uri uri = FileProvider.getUriForFile(context, context.getPackageName() + ".provider", backup);
        try (InputStream stream = context.getContentResolver().openInputStream(uri)) {
            assertNotNull(stream);
            assertEquals('"', stream.read());
        }
    }

    @Test
    public void importingAnythingElse_shouldFail() throws Exception {
        assertFalse(new CsvImport(new ByteArrayInputStream(new byte[0])).execute().get());
        assertFalse(new CsvImport(new ByteArrayInputStream("<html></html>".getBytes(StandardCharsets.UTF_8))).execute().get());
        assertTrue(EntryDao.getInstance().getAll().isEmpty());
    }

    private static void createEntry() {
        Entry entry = new Entry();
        entry.setDate(DATE);
        entry.setNote("Breakfast; \"at home\", with ü and 😀\nSecond line");
        EntryDao.getInstance().createOrUpdate(entry);

        createMeasurement(entry, new BloodSugar(), 123.5f);
        createMeasurement(entry, new Insulin(), 4, 1.5f, 0);
        createMeasurement(entry, new Pulse(), 71);
        Meal meal = createMeasurement(entry, new Meal(), 12);

        Food food = new Food();
        food.setName("Homemade dal");
        food.setIngredients("Lentils, water");
        food.setCarbohydrates(12.5f);
        food.setEnergy(90f);
        food.setLanguageCode("en");
        FoodDao.getInstance().createOrUpdate(food);

        FoodEaten foodEaten = new FoodEaten();
        foodEaten.setFood(food);
        foodEaten.setMeal(meal);
        foodEaten.setAmountInGrams(150);
        FoodEatenDao.getInstance().createOrUpdate(foodEaten);

        Tag tag = new Tag();
        tag.setName("Holiday");
        TagDao.getInstance().createOrUpdate(tag);
        EntryTag entryTag = new EntryTag();
        entryTag.setEntry(entry);
        entryTag.setTag(tag);
        EntryTagDao.getInstance().createOrUpdate(entryTag);
    }

    @SuppressWarnings("unchecked")
    private static <M extends Measurement> M createMeasurement(Entry entry, M measurement, float... values) {
        measurement.setValues(values);
        measurement.setEntry(entry);
        return (M) MeasurementDao.getInstance(measurement.getClass()).createOrUpdate(measurement);
    }

    private static void assertDiary() {
        List<Entry> entries = EntryDao.getInstance().getAll();
        assertEquals(1, entries.size());
        Entry entry = entries.get(0);
        assertEquals(DATE.getMillis(), entry.getDate().getMillis());
        assertEquals("Breakfast; \"at home\", with ü and 😀\nSecond line", entry.getNote());

        List<Measurement> measurements = EntryDao.getInstance().getMeasurements(entry, Category.values());
        assertEquals(4, measurements.size());
        assertEquals(123.5f, find(measurements, BloodSugar.class).getMgDl(), 0);
        assertEquals(4, find(measurements, Insulin.class).getBolus(), 0);
        assertEquals(1.5f, find(measurements, Insulin.class).getCorrection(), 0);
        assertEquals(71, find(measurements, Pulse.class).getFrequency(), 0);

        Meal meal = find(measurements, Meal.class);
        assertEquals(12, meal.getCarbohydrates(), 0);
        List<FoodEaten> foodEaten = FoodEatenDao.getInstance().getAll(meal);
        assertEquals(1, foodEaten.size());
        assertEquals(150, foodEaten.get(0).getAmountInGrams(), 0);
        assertEquals(1, FoodEatenDao.getInstance().getAll().size());

        List<Food> foods = FoodDao.getInstance().getAllFromUser();
        assertEquals(1, foods.size());
        assertEquals("Homemade dal", foods.get(0).getName());
        assertEquals("Lentils, water", foods.get(0).getIngredients());
        assertEquals(Float.valueOf(90), foods.get(0).getEnergy());
        assertEquals(foods.get(0).getId(), foodEaten.get(0).getFood().getId());

        assertEquals(1, TagDao.getInstance().getAll().size());
        List<EntryTag> tags = EntryTagDao.getInstance().getAll(entry);
        assertEquals(1, tags.size());
        assertEquals("Holiday", tags.get(0).getTag().getName());
    }

    private static <M extends Measurement> M find(List<Measurement> measurements, Class<M> clazz) {
        for (Measurement measurement : measurements) {
            if (clazz.isInstance(measurement)) {
                return clazz.cast(measurement);
            }
        }
        throw new AssertionError("Missing " + clazz.getSimpleName());
    }

    private static File export() throws Exception {
        Context context = InstrumentationRegistry.getInstrumentation().getTargetContext();
        File file = new CsvExport(new CsvExportConfig(context, new ExportCallback() {
            @Override public void onProgress(String message) {}
            @Override public void onSuccess(@Nullable File file, String mimeType) {}
            @Override public void onError(String message) {}
        })).execute().get();
        assertNotNull(file);
        return file;
    }

    private static boolean importFrom(File file) throws Exception {
        return new CsvImport(new FileInputStream(file)).execute().get();
    }

    private static void deleteEverything() {
        for (Category category : Category.values()) {
            MeasurementDao.getInstance(category.toClass()).deleteAll();
        }
        EntryTagDao.getInstance().deleteAll();
        FoodEatenDao.getInstance().deleteAll();
        EntryDao.getInstance().deleteAll();
        TagDao.getInstance().deleteAll();
        FoodDao.getInstance().deleteAll();
    }
}
