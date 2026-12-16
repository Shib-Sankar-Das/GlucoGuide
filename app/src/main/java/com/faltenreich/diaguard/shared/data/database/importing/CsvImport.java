package com.faltenreich.diaguard.shared.data.database.importing;

import android.content.Context;
import android.content.res.AssetManager;

import com.faltenreich.diaguard.feature.export.job.csv.CsvMeta;
import com.opencsv.CSVParserBuilder;
import com.opencsv.CSVReader;
import com.opencsv.CSVReaderBuilder;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.util.Arrays;
import java.util.List;

interface CsvImport {

    String FALLBACK_LANGUAGE_CODE = "en";

    /** Column of the given language or of English, if there is no translation */
    static int getLanguageColumn(String languageCode, String[] row) {
        List<String> columns = Arrays.asList(row);
        int column = columns.indexOf(languageCode);
        return column >= 0 ? column : Math.max(columns.indexOf(FALLBACK_LANGUAGE_CODE), 0);
    }

    static CSVReader getCsvReader(Context context, String fileName) throws IOException {
        AssetManager assetManager = context.getAssets();
        InputStream inputStream = assetManager.open(fileName);
        InputStreamReader inputStreamReader = new InputStreamReader(inputStream, "UTF-8");
        BufferedReader bufferedReader = new BufferedReader(inputStreamReader);
        return new CSVReaderBuilder(bufferedReader)
            .withCSVParser(new CSVParserBuilder()
                .withSeparator(CsvMeta.CSV_DELIMITER)
                .build())
            .build();
    }
}
