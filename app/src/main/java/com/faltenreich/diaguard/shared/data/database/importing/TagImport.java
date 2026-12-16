package com.faltenreich.diaguard.shared.data.database.importing;

import android.content.Context;
import android.util.Log;

import com.faltenreich.diaguard.feature.preference.data.PreferenceStore;
import com.faltenreich.diaguard.shared.data.database.dao.EntryTagDao;
import com.faltenreich.diaguard.shared.data.database.dao.TagDao;
import com.faltenreich.diaguard.shared.data.database.entity.Tag;
import com.opencsv.CSVReader;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

class TagImport implements Importing {

    private static final String TAG = TagImport.class.getSimpleName();
    private static final String TAGS_CSV_FILE_NAME = "tags.csv";

    private final Context context;
    private final Locale locale;

    TagImport(Context context, Locale locale) {
        this.context = context;
        this.locale = locale;
    }

    @Override
    public boolean requiresImport() {
        return !PreferenceStore.getInstance().didImportTags(locale);
    }

    @Override
    public void importData() {
        try {
            CSVReader reader = CsvImport.getCsvReader(context, TAGS_CSV_FILE_NAME);

            String languageCode = locale.getLanguage();
            String[] nextLine = reader.readNext();
            int languageRow = CsvImport.getLanguageColumn(languageCode, nextLine);

            List<String> names = new ArrayList<>();
            Set<String> namesInAllLanguages = new HashSet<>();
            while ((nextLine = reader.readNext()) != null) {
                if (nextLine.length > languageRow) {
                    names.add(nextLine[languageRow]);
                    namesInAllLanguages.addAll(Arrays.asList(nextLine));
                }
            }

            List<Tag> tags = new ArrayList<>();
            Set<String> existingNames = deleteUnusedTags(namesInAllLanguages);
            for (String name : names) {
                if (!existingNames.contains(name)) {
                    Tag tag = new Tag();
                    tag.setName(name);
                    tags.add(tag);
                }
            }

            Collections.reverse(tags);
            TagDao.getInstance().bulkCreateOrUpdate(tags);

            Log.i(TAG, String.format("Imported %d tags from csv", tags.size()));
            PreferenceStore.getInstance().setDidImportTags(locale);

        } catch (Exception exception) {
            Log.e(TAG, exception.toString());
        }
    }

    /**
     * Makes room for the tags of another language, but keeps tags of the user and everything that is part of an entry
     *
     * @return Names of all remaining tags
     */
    private Set<String> deleteUnusedTags(Set<String> defaultNames) {
        List<Tag> unused = new ArrayList<>();
        Set<String> remainingNames = new HashSet<>();
        for (Tag tag : TagDao.getInstance().getAll()) {
            if (defaultNames.contains(tag.getName()) && EntryTagDao.getInstance().count(tag) == 0) {
                unused.add(tag);
            } else {
                remainingNames.add(tag.getName());
            }
        }
        TagDao.getInstance().delete(unused);
        return remainingNames;
    }
}
