package com.faltenreich.diaguard;

import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertTrue;

import android.graphics.Bitmap;
import android.graphics.Color;

import androidx.test.core.app.ApplicationProvider;
import androidx.test.ext.junit.runners.AndroidJUnit4;

import org.junit.Test;
import org.junit.runner.RunWith;

import java.io.IOException;
import java.util.List;

/**
 * Runs the model itself. Its native library may need functions which older versions of Android do not have,
 * which neither the build nor the tests on the computer notice.
 */
@RunWith(AndroidJUnit4.class)
public class FoodRecognizerDeviceTest {

    @Test
    public void modelShouldRunOnThisVersionOfAndroid() throws IOException {
        assertSuggestions(createPhoto(Bitmap.Config.ARGB_8888));
    }

    @Test
    public void modelShouldAcceptPhotosWithFewerColors() throws IOException {
        assertSuggestions(createPhoto(Bitmap.Config.RGB_565));
    }

    private static void assertSuggestions(Bitmap photo) throws IOException {
        List<FoodRecognizer.Suggestion> suggestions =
            FoodRecognizer.recognize(ApplicationProvider.getApplicationContext(), photo);
        assertNotNull(suggestions);
        for (FoodRecognizer.Suggestion suggestion : suggestions) {
            assertTrue(suggestion.name, suggestion.percent > 0 && suggestion.percent <= 100);
        }
    }

    private static Bitmap createPhoto(Bitmap.Config config) {
        Bitmap photo = Bitmap.createBitmap(640, 480, config);
        photo.eraseColor(Color.rgb(200, 120, 40));
        return photo;
    }
}
