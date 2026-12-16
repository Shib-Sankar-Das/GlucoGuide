package com.faltenreich.diaguard.feature.entry.edit;

import android.content.Context;
import android.os.Bundle;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.faltenreich.diaguard.R;
import com.faltenreich.diaguard.feature.datetime.DateTimeUtils;
import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.data.async.DataLoader;
import com.faltenreich.diaguard.shared.data.async.DataLoaderListener;
import com.faltenreich.diaguard.shared.data.database.dao.EntryDao;
import com.faltenreich.diaguard.shared.data.database.dao.EntryTagDao;
import com.faltenreich.diaguard.shared.data.database.dao.FoodDao;
import com.faltenreich.diaguard.shared.data.database.dao.TagDao;
import com.faltenreich.diaguard.shared.data.database.entity.Category;
import com.faltenreich.diaguard.shared.data.database.entity.Entry;
import com.faltenreich.diaguard.shared.data.database.entity.EntryTag;
import com.faltenreich.diaguard.shared.data.database.entity.Food;
import com.faltenreich.diaguard.shared.data.database.entity.FoodEaten;
import com.faltenreich.diaguard.shared.data.database.entity.Meal;
import com.faltenreich.diaguard.shared.data.database.entity.Measurement;
import com.faltenreich.diaguard.shared.data.database.entity.Tag;
import com.faltenreich.diaguard.shared.data.primitive.Consumer;
import com.faltenreich.diaguard.shared.data.reflect.ObjectFactory;

import org.joda.time.DateTime;
import org.joda.time.DateTimeConstants;

import java.util.ArrayList;
import java.util.List;

public class EntryEditViewModel {

    private static final String STATE_DATE = "date";
    private static final String STATE_NOTE = "note";
    private static final String STATE_ALARM = "alarm";
    private static final String STATE_MEASUREMENTS = "measurements";
    private static final String STATE_TAG_IDS = "tagIds";
    private static final String STATE_TAG_NAMES = "tagNames";

    private long entryId;
    private long foodId;
    private int foodAmountInGrams;
    private DateTime dateTime;
    private Category category;

    private Entry entry;
    private List<EntryTag> entryTags;
    private int alarmInMinutes;

    protected EntryEditViewModel() {
        this.entryTags = new ArrayList<>();
    }

    Entry getEntry() {
        return entry;
    }

    List<Measurement> getMeasurements() {
        List<Measurement> measurements = new ArrayList<>();
        for (Measurement measurement : entry.getMeasurementCache()) {
            if (measurement.hasValue()) {
                measurements.add(measurement);
            }
        }
        return measurements;
    }

    List<EntryTag> getEntryTags() {
        return entryTags;
    }

    int getIndexOfTag(Tag tag) {
        for (int index = 0; index < entryTags.size(); index++) {
            EntryTag entryTag = entryTags.get(index);
            Tag other = entryTag.getTag();
            // New tags do not have a distinct id yet
            boolean isSame = tag.getId() > 0 ? other.equals(tag) : other.getId() <= 0 && other.getName().equals(tag.getName());
            if (isSame) {
                return index;
            }
        }
        return -1;
    }

    int getAlarmInMinutes() {
        return alarmInMinutes;
    }

    String getAlarmInMinutesAsText(Context context) {
        return alarmInMinutes > 0 ?
            String.format("%s %s",
                context.getString(R.string.alarm_reminder_in),
                DateTimeUtils.parseInterval(context, alarmInMinutes * DateTimeConstants.MILLIS_PER_MINUTE)) :
            context.getString(R.string.alarm_reminder_none);
    }

    void setAlarmInMinutes(int alarmInMinutes) {
        this.alarmInMinutes = alarmInMinutes;
    }

    boolean isEditing() {
        return entryId > 0;
    }

    Category[] getActiveCategories() {
        return PreferenceStore.getInstance().getActiveCategories();
    }

    Category[] getPinnedCategories() {
        return PreferenceStore.getInstance().getPinnedCategories();
    }

    void setArguments(@Nullable Bundle arguments) {
        entryId = arguments != null
            ? arguments.getLong(EntryEditFragment.EXTRA_ENTRY_ID, -1L)
            : -1L;
        foodId = arguments != null
            ? arguments.getLong(EntryEditFragment.EXTRA_FOOD_ID, -1L)
            : -1L;
        foodAmountInGrams = arguments != null
            ? arguments.getInt(EntryEditFragment.EXTRA_FOOD_AMOUNT, 0)
            : 0;
        dateTime = arguments != null && arguments.get(EntryEditFragment.EXTRA_DATE) != null
            ? (DateTime) arguments.getSerializable(EntryEditFragment.EXTRA_DATE)
            : DateTime.now();
        category = arguments != null && arguments.get(EntryEditFragment.EXTRA_CATEGORY) != null
            ? (Category) arguments.get(EntryEditFragment.EXTRA_CATEGORY)
            : null;
    }

    void saveState(Bundle state) {
        if (entry == null) {
            return;
        }
        state.putLong(STATE_DATE, entry.getDate().getMillis());
        state.putString(STATE_NOTE, entry.getNote());
        state.putInt(STATE_ALARM, alarmInMinutes);

        ArrayList<Bundle> measurements = new ArrayList<>();
        for (Measurement measurement : entry.getMeasurementCache()) {
            measurements.add(MeasurementState.save(measurement));
        }
        state.putParcelableArrayList(STATE_MEASUREMENTS, measurements);

        long[] tagIds = new long[entryTags.size()];
        String[] tagNames = new String[entryTags.size()];
        for (int index = 0; index < tagIds.length; index++) {
            Tag tag = entryTags.get(index).getTag();
            tagIds[index] = tag.getId();
            tagNames[index] = tag.getName();
        }
        state.putLongArray(STATE_TAG_IDS, tagIds);
        state.putStringArray(STATE_TAG_NAMES, tagNames);
    }

    /** Continues with the input that has been made before the system closed the page. */
    void restoreState(Bundle state) {
        if (!state.containsKey(STATE_DATE)) {
            return;
        }
        Entry persisted = entryId > 0 ? EntryDao.getInstance().getById(entryId) : null;
        if (persisted == null) {
            entryId = -1L;
        }
        List<Measurement> persistedMeasurements = persisted != null
            ? EntryDao.getInstance().getMeasurements(persisted)
            : new ArrayList<>();

        entry = persisted != null ? persisted : new Entry();
        entry.setDate(new DateTime(state.getLong(STATE_DATE)));
        entry.setNote(state.getString(STATE_NOTE));
        alarmInMinutes = state.getInt(STATE_ALARM);

        List<Measurement> measurements = new ArrayList<>();
        List<Bundle> measurementStates = state.getParcelableArrayList(STATE_MEASUREMENTS);
        for (Bundle measurementState : measurementStates) {
            Category category = MeasurementState.getCategory(measurementState);
            Measurement measurement = null;
            for (Measurement candidate : persistedMeasurements) {
                if (candidate.getCategory() == category) {
                    measurement = candidate;
                }
            }
            if (measurement == null) {
                measurement = ObjectFactory.createFromClass(category.toClass());
                measurement.setEntry(entry);
            }
            MeasurementState.restore(measurementState, measurement);
            measurements.add(measurement);
        }
        entry.setMeasurementCache(measurements);

        entryTags = new ArrayList<>();
        long[] tagIds = state.getLongArray(STATE_TAG_IDS);
        String[] tagNames = state.getStringArray(STATE_TAG_NAMES);
        for (int index = 0; index < tagIds.length; index++) {
            Tag tag = tagIds[index] > 0 ? TagDao.getInstance().getById(tagIds[index]) : null;
            if (tag == null) {
                tag = new Tag();
                tag.setId(-1);
                tag.setName(tagNames[index]);
            }
            EntryTag entryTag = new EntryTag();
            entryTag.setEntry(entry);
            entryTag.setTag(tag);
            entryTags.add(entryTag);
        }
    }

    /**
     * Loads the entry right away, since everything on the page depends on it.
     * Loading it in the background would allow to store or change an entry that does not exist yet.
     */
    @NonNull
    Entry loadEntry() {
        if (entry == null && entryId > 0) {
            entry = EntryDao.getInstance().getById(entryId);
            if (entry != null) {
                entry.setMeasurementCache(EntryDao.getInstance().getMeasurements(entry));
                entryTags = EntryTagDao.getInstance().getAll(entry);
            } else {
                // Has been deleted in the meantime
                entryId = -1L;
            }
        }
        if (entry == null) {
            entry = createEntry();
        }
        return entry;
    }

    private Entry createEntry() {
        Entry entry = new Entry();
        entry.setDate(dateTime);

        Food food = foodId > 0 ? FoodDao.getInstance().getById(foodId) : null;
        if (food != null) {
            Meal meal = new Meal();
            meal.setEntry(entry);
            entry.getMeasurementCache().add(meal);

            FoodEaten foodEaten = new FoodEaten();
            foodEaten.setMeal(meal);
            foodEaten.setFood(food);
            foodEaten.setAmountInGrams(foodAmountInGrams);
            meal.getFoodEatenCache().add(foodEaten);
        } else if (category != null) {
            Measurement measurement = ObjectFactory.createFromClass(category.toClass());
            measurement.setEntry(entry);
            entry.getMeasurementCache().add(measurement);
        }
        return entry;
    }

    void observeTags(Context context, Consumer<List<Tag>> callback) {
        DataLoader.getInstance().load(context, new DataLoaderListener<List<Tag>>() {
            @Override
            public List<Tag> onShouldLoad(Context context) {
                return TagDao.getInstance().getAll();
            }

            @Override
            public void onDidLoad(List<Tag> tags) {
                callback.accept(tags);
            }
        });
    }
}
