package com.faltenreich.diaguard;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import com.google.firebase.Timestamp;
import com.google.firebase.firestore.Exclude;

import org.joda.time.LocalDate;
import org.junit.Test;

import java.io.IOException;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.HashSet;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public class MedicineTest {

    /** Firestore stores every public getter, so a new one would make the rules reject the whole document. */
    @Test
    public void everythingThatIsStoredIsAllowedByTheRules() throws IOException {
        assertAllowed(Medicine.class, "name");
        assertAllowed(Order.class, "cartList");
        assertAllowed(AppointmentModel.class, "labName");
    }

    @Test
    public void quantityIsLimitedByTheStock() {
        assertEquals(0, createMedicine(10, 0, 1).getMaxQuantity());
        assertEquals(3, createMedicine(10, 3, 1).getMaxQuantity());
        assertEquals(Cart.MAX_QUANTITY, createMedicine(10, 500, 1).getMaxQuantity());
    }

    @Test
    public void totalIncludesQuantities() {
        Medicine first = createMedicine(42.5, 100, 3);
        Medicine second = createMedicine(72, 100, 1);
        assertEquals(127.5, first.getTotal(), .001);
        assertEquals(199.5, Medicine.getTotal(Arrays.asList(first, second)), .001);
    }

    @Test
    public void medicineCanBeUsedUntilTheLastDay() {
        assertTrue(Stock.isExpired(createMedicine(LocalDate.now().minusDays(1))));
        assertFalse(Stock.isExpired(createMedicine(LocalDate.now())));
        assertFalse(Stock.isExpired(createMedicine(LocalDate.now().plusDays(1))));
        assertFalse(Stock.isExpired(createMedicine((LocalDate) null)));
    }

    private static Medicine createMedicine(double price, int availableUnits, int quantity) {
        Medicine medicine = new Medicine();
        medicine.setName("Medicine " + price);
        medicine.setPrice(price);
        medicine.setAvailableUnits(availableUnits);
        medicine.setQuantity(quantity);
        return medicine;
    }

    private static Medicine createMedicine(LocalDate expiryDate) {
        Medicine medicine = createMedicine(1, 1, 1);
        medicine.setExpiryDate(expiryDate != null ? new Timestamp(expiryDate.toDate()) : null);
        return medicine;
    }

    private static void assertAllowed(Class<?> type, String firstField) throws IOException {
        Set<String> stored = getStoredFields(type);
        assertFalse(stored.isEmpty());
        stored.removeAll(getAllowedFields(firstField));
        assertEquals("Fields of " + type.getSimpleName() + " without a rule", new HashSet<>(), stored);
    }

    private static Set<String> getStoredFields(Class<?> type) {
        Set<String> fields = new HashSet<>();
        for (Class<?> current = type; current != Object.class; current = current.getSuperclass()) {
            for (Method method : current.getDeclaredMethods()) {
                String name = method.getName().replaceFirst("^(get|is)(?=[A-Z])", "");
                boolean isGetter = name.length() < method.getName().length()
                    && Modifier.isPublic(method.getModifiers())
                    && !Modifier.isStatic(method.getModifiers())
                    && method.getParameterTypes().length == 0
                    && !method.isAnnotationPresent(Exclude.class);
                if (isGetter) {
                    fields.add(name.substring(0, 1).toLowerCase() + name.substring(1));
                }
            }
        }
        return fields;
    }

    private static Set<String> getAllowedFields(String firstField) throws IOException {
        String rules = new String(Files.readAllBytes(Paths.get("../firebase/firestore.rules")), StandardCharsets.UTF_8);
        Matcher matcher = Pattern.compile("keys\\(\\)\\.hasOnly\\(\\[('" + firstField + "'.*?)]\\)", Pattern.DOTALL).matcher(rules);
        assertTrue("No rule for " + firstField, matcher.find());
        return new HashSet<>(Arrays.asList(matcher.group(1).replaceAll("[\\s']", "").split(",")));
    }
}
