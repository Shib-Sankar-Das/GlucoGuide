package com.faltenreich.diaguard.shared.data.database.importing;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import android.content.Context;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import com.faltenreich.diaguard.shared.data.database.dao.EntryDao;
import com.faltenreich.diaguard.shared.data.database.dao.EntryTagDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodEatenDao;
import com.faltenreich.diaguard.shared.data.database.dao.TagDao;
import com.faltenreich.diaguard.shared.data.database.entity.Entry;
import com.faltenreich.diaguard.shared.data.database.entity.EntryTag;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.shared.data.database.entity.Tag;

import org.joda.time.DateTime;
import org.junit.Before;
import org.junit.Test;
import org.junit.runner.RunWith;

import java.util.Locale;

@RunWith(AndroidJUnit4.class)
public class ImportTest {

    private static final String FOOD_ENGLISH = "Agave syrup";
    private static final String FOOD_GERMAN = "Agavensirup";
    private static final String TAG_ENGLISH = "just woke up";
    private static final String TAG_GERMAN = "gerade aufgewacht";
    private static final String TAG_SPANISH = "recién desperté";

    private final Context context = ApplicationProvider.getApplicationContext();

    @Before
    public void startInEnglish() {
        changeLanguage("en");
    }

    @Test
    public void changingLanguageBackAndForth_shouldAlwaysShowFoodOfCurrentLanguage() {
        assertFood(FOOD_ENGLISH, FOOD_GERMAN);
        changeLanguage("de");
        assertFood(FOOD_GERMAN, FOOD_ENGLISH);
        changeLanguage("en");
        assertFood(FOOD_ENGLISH, FOOD_GERMAN);
    }

    @Test
    public void unsupportedLanguage_shouldShowFoodInEnglish() {
        changeLanguage("de");
        changeLanguage("hi");
        assertFood(FOOD_ENGLISH, FOOD_GERMAN);
    }

    @Test
    public void foodOfMeal_shouldBeKeptOnceWhenLanguageChanges() {
        Food food = FoodDao.getInstance().get(FOOD_ENGLISH);
        FoodEaten foodEaten = new FoodEaten();
        foodEaten.setFood(food);
        foodEaten.setAmountInGrams(20);
        FoodEatenDao.getInstance().createOrUpdate(foodEaten);

        changeLanguage("de");
        assertNotNull(FoodDao.getInstance().getById(food.getId()));
        changeLanguage("en");
        assertNotNull(FoodDao.getInstance().getById(food.getId()));
        assertEquals(1, countCommonFood(FOOD_ENGLISH));
    }

    @Test
    public void changingLanguage_shouldTranslateUnusedTags() {
        changeLanguage("es");
        assertNotNull(TagDao.getInstance().getByName(TAG_SPANISH));
        assertNull(TagDao.getInstance().getByName(TAG_ENGLISH));
        changeLanguage("en");
        assertNotNull(TagDao.getInstance().getByName(TAG_ENGLISH));
        assertNull(TagDao.getInstance().getByName(TAG_SPANISH));
    }

    @Test
    public void changingLanguage_shouldKeepTagsOfUserAndOfEntries() {
        Tag custom = new Tag();
        custom.setName("My own tag");
        custom = TagDao.getInstance().createOrUpdate(custom);

        Entry entry = new Entry();
        entry.setDate(DateTime.now());
        entry = EntryDao.getInstance().createOrUpdate(entry);
        Tag used = TagDao.getInstance().getByName(TAG_ENGLISH);
        EntryTag entryTag = new EntryTag();
        entryTag.setEntry(entry);
        entryTag.setTag(used);
        EntryTagDao.getInstance().createOrUpdate(entryTag);

        changeLanguage("de");
        assertNotNull(TagDao.getInstance().getById(custom.getId()));
        assertNotNull(TagDao.getInstance().getByName(TAG_GERMAN));
        assertEquals(TAG_ENGLISH, EntryTagDao.getInstance().getAll(entry).get(0).getTag().getName());

        changeLanguage("en");
        int count = 0;
        for (Tag tag : TagDao.getInstance().getAll()) {
            count += TAG_ENGLISH.equals(tag.getName()) ? 1 : 0;
        }
        assertEquals(1, count);
    }

    @Test
    public void sameLanguage_shouldNotImportAgain() {
        Locale locale = new Locale("en");
        assertFalse(new TagImport(context, locale).requiresImport());
        assertFalse(new FoodImport(context, locale).requiresImport());
        assertTrue(new TagImport(context, Locale.GERMAN).requiresImport());
        assertTrue(new FoodImport(context, Locale.GERMAN).requiresImport());
    }

    private void changeLanguage(String languageCode) {
        Locale locale = new Locale(languageCode);
        new TagImport(context, locale).importDataIfNeeded();
        new FoodImport(context, locale).importDataIfNeeded();
    }

    private void assertFood(String available, String missing) {
        assertEquals(1, countCommonFood(available));
        assertEquals(0, countCommonFood(missing));
    }

    private int countCommonFood(String name) {
        int count = 0;
        for (Food food : FoodDao.getInstance().getAllCommon()) {
            count += name.equals(food.getName()) ? 1 : 0;
        }
        return count;
    }
}
