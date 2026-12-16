package com.faltenreich.diaguard.shared.networking;

import com.google.gson.TypeAdapter;
import com.google.gson.stream.JsonReader;
import com.google.gson.stream.JsonWriter;

import java.io.IOException;

/** Reads lists as a single text. */
public class NetworkTypeStringAdapter extends TypeAdapter<String> {

    @Override
    public String read(JsonReader reader) throws IOException {
        switch (reader.peek()) {
            case STRING:
            case NUMBER:
                String text = reader.nextString();
                return text.isEmpty() ? null : text;
            case BEGIN_ARRAY:
                return readList(reader);
            default:
                reader.skipValue();
                return null;
        }
    }

    private String readList(JsonReader reader) throws IOException {
        StringBuilder texts = new StringBuilder();
        reader.beginArray();
        while (reader.hasNext()) {
            String text = read(reader);
            if (text != null) {
                texts.append(texts.length() > 0 ? ", " : "").append(text);
            }
        }
        reader.endArray();
        return texts.length() > 0 ? texts.toString() : null;
    }

    @Override
    public void write(JsonWriter writer, String value) throws IOException {
        if (value == null) {
            writer.nullValue();
            return;
        }
        writer.value(value);
    }
}
