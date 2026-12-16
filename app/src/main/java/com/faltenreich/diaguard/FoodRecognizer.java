package com.faltenreich.diaguard;

import android.content.Context;
import android.content.res.AssetFileDescriptor;
import android.graphics.Bitmap;
import android.media.ThumbnailUtils;

import androidx.annotation.VisibleForTesting;

import org.tensorflow.lite.Interpreter;

import java.io.BufferedReader;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.FileChannel;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

/**
 * Suggests the name of a dish on a photo without sending it anywhere. Runs the model "food_V1" by Google (Apache 2.0).
 * According to its authors, it must not be used to determine nutrition values or whether something is edible.
 * So the name has to be confirmed by the user and the values always come from a food database.
 */
final class FoodRecognizer {

    static final class Suggestion {

        final String name;
        final int percent;

        Suggestion(String name, int percent) {
            this.name = name;
            this.percent = percent;
        }
    }

    private static final String MODEL = "food_v1.tflite";
    private static final String LABELS = "food_v1_labels.csv";
    /** Stands for photos without food */
    private static final String LABEL_BACKGROUND = "__background__";
    private static final int IMAGE_SIZE = 192;
    private static final int MAX_SUGGESTIONS = 5;
    private static final int MIN_PERCENT = 6;

    private FoodRecognizer() {
    }

    /** Takes some time, so it must not be called on the main thread. The best suggestion comes first. */
    static List<Suggestion> recognize(Context context, Bitmap photo) throws IOException {
        List<String> labels;
        try (BufferedReader reader = new BufferedReader(
            new InputStreamReader(context.getAssets().open(LABELS), StandardCharsets.UTF_8))) {
            labels = parseLabels(reader);
        }
        byte[][] scores = new byte[1][labels.size()];
        Interpreter.Options options = new Interpreter.Options();
        options.setNumThreads(Math.min(4, Runtime.getRuntime().availableProcessors()));
        try (Interpreter interpreter = new Interpreter(readModel(context), options)) {
            interpreter.run(toInput(photo), scores);
        }
        return getSuggestions(scores[0], labels);
    }

    private static ByteBuffer readModel(Context context) throws IOException {
        try (AssetFileDescriptor file = context.getAssets().openFd(MODEL);
             FileInputStream stream = new FileInputStream(file.getFileDescriptor())) {
            return stream.getChannel().map(FileChannel.MapMode.READ_ONLY, file.getStartOffset(), file.getDeclaredLength());
        }
    }

    /** The model expects the red, green and blue of every pixel of a small square. */
    private static ByteBuffer toInput(Bitmap photo) {
        Bitmap software = photo.getConfig() == Bitmap.Config.ARGB_8888 ? photo : photo.copy(Bitmap.Config.ARGB_8888, false);
        Bitmap square = ThumbnailUtils.extractThumbnail(software, IMAGE_SIZE, IMAGE_SIZE);
        int[] pixels = new int[IMAGE_SIZE * IMAGE_SIZE];
        square.getPixels(pixels, 0, IMAGE_SIZE, 0, 0, IMAGE_SIZE, IMAGE_SIZE);
        ByteBuffer input = ByteBuffer.allocateDirect(pixels.length * 3).order(ByteOrder.nativeOrder());
        for (int pixel : pixels) {
            input.put((byte) (pixel >> 16));
            input.put((byte) (pixel >> 8));
            input.put((byte) pixel);
        }
        input.rewind();
        return input;
    }

    /** Every line has the format "index,name" and some names contain a comma. */
    @VisibleForTesting
    static List<String> parseLabels(BufferedReader reader) throws IOException {
        List<String> labels = new ArrayList<>();
        // Skips the header
        reader.readLine();
        for (String line = reader.readLine(); line != null; line = reader.readLine()) {
            if (!line.isEmpty()) {
                labels.add(line.substring(line.indexOf(',') + 1).replace("\"", "").trim());
            }
        }
        return labels;
    }

    /**
     * @param scores Unsigned bytes, of which 255 stands for almost certain
     * @return Empty, if the photo rather shows something else than food
     */
    @VisibleForTesting
    static List<Suggestion> getSuggestions(byte[] scores, List<String> labels) {
        List<Suggestion> suggestions = new ArrayList<>();
        int background = 0;
        for (int i = 0; i < scores.length; i++) {
            String label = labels.get(i);
            int percent = Math.round((scores[i] & 0xFF) * 100 / 256f);
            if (label.equals(LABEL_BACKGROUND)) {
                background = percent;
            } else if (!label.startsWith("/") && percent >= MIN_PERCENT) {
                // Labels that start with a slash have no name
                suggestions.add(new Suggestion(label, percent));
            }
        }
        suggestions.sort((first, second) -> second.percent - first.percent);
        if (!suggestions.isEmpty() && suggestions.get(0).percent < background) {
            return new ArrayList<>();
        }
        return suggestions.subList(0, Math.min(MAX_SUGGESTIONS, suggestions.size()));
    }
}
