package com.faltenreich.diaguard;

import android.util.ArrayMap;

import com.google.android.gms.tasks.Task;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.CollectionReference;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.QuerySnapshot;
import com.google.firebase.firestore.WriteBatch;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class DbQuery {

    public static final List<TestModle> g_testList = new ArrayList<>();
    public static final List<DoctorModle> g_doctorList = new ArrayList<>();

    static void clear() {
        g_testList.clear();
        g_doctorList.clear();
    }

    static FirebaseFirestore firestore() {
        return FirebaseFirestore.getInstance();
    }

    /** Collection below the document of the signed-in user. */
    static CollectionReference userCollection(String name) {
        return userDocument().collection(name);
    }

    private static DocumentReference userDocument() {
        return firestore().collection("USERS").document(currentUser().getUid());
    }

    private static FirebaseUser currentUser() {
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        if (user == null) {
            throw new IllegalStateException("No user is signed in");
        }
        return user;
    }

    private static void report(Task<?> task, MyCompleteListener listener) {
        task.addOnSuccessListener(result -> listener.onSuccess())
            .addOnFailureListener(exception -> listener.onFailure());
    }

    public static void createUserData(String name, MyCompleteListener listener) {
        String email = currentUser().getEmail();
        Map<String, Object> userData = new ArrayMap<>();
        userData.put("EMAIL", email);
        userData.put("NAME", name != null ? name : "");

        WriteBatch batch = firestore().batch();
        batch.set(userDocument(), userData);
        batch.update(firestore().collection("USERS").document("TOTAL_USERS"), "COUNT", FieldValue.increment(1));

        User.setEmail(email);
        User.setName(name);
        report(batch.commit(), listener);
    }

    public static void loadUserData(MyCompleteListener listener) {
        FirebaseUser user = currentUser();
        // Fallback for when the profile cannot be loaded
        User.setEmail(user.getEmail());
        User.setName(user.getDisplayName());

        userDocument().get()
            .addOnSuccessListener(document -> {
                if (document.exists()) {
                    User.setEmail(document.getString("EMAIL"));
                    User.setName(document.getString("NAME"));
                    listener.onSuccess();
                } else if (document.getMetadata().isFromCache()) {
                    listener.onFailure();
                } else {
                    // The profile could not be created during sign-up
                    createUserData(user.getDisplayName(), listener);
                }
            })
            .addOnFailureListener(exception -> listener.onFailure());
    }

    /** Without a connection, Firestore answers from its cache, which is empty until the first successful request. */
    static boolean isUnavailable(QuerySnapshot result) {
        return result.isEmpty() && result.getMetadata().isFromCache();
    }

    public static void loadTestData(MyCompleteListener listener) {
        firestore().collection("LAB_TEST_DATA").get()
            .addOnSuccessListener(result -> {
                if (isUnavailable(result)) {
                    listener.onFailure();
                    return;
                }
                Map<String, DocumentSnapshot> documents = new ArrayMap<>();
                for (DocumentSnapshot document : result) {
                    documents.put(document.getId(), document);
                }

                g_testList.clear();
                DocumentSnapshot index = documents.get("Lab_List");
                Long count = index != null ? index.getLong("COUNT") : null;
                for (int i = 1; count != null && i <= count; i++) {
                    String labId = index.getString("Lab_" + i + "_ID");
                    DocumentSnapshot lab = documents.get(labId);
                    if (lab != null) {
                        g_testList.add(new TestModle(
                            labId,
                            lab.getString("NAME"),
                            lab.getString("ADDRESS"),
                            lab.getString("CONTACT")
                        ));
                    }
                }
                listener.onSuccess();
            })
            .addOnFailureListener(exception -> listener.onFailure());
    }

    public static void createDoctor(DoctorModle doctor, MyCompleteListener listener) {
        report(userCollection("DOCTOR").document(doctor.getDocEmail()).set(toMap(doctor)), listener);
    }

    public static void loadDoctorsData(MyCompleteListener listener) {
        userCollection("DOCTOR").get()
            .addOnSuccessListener(result -> {
                g_doctorList.clear();
                for (DocumentSnapshot document : result) {
                    g_doctorList.add(new DoctorModle(
                        document.getString("DOC_NAME"),
                        document.getString("DOC_SPECIALITY"),
                        document.getString("DOC_ADDRESS"),
                        document.getString("DOC_HOSPITAL"),
                        document.getId(),
                        document.getString("DOC_PHONE"),
                        Boolean.TRUE.equals(document.getBoolean("DOC_STATUS"))
                    ));
                }
                listener.onSuccess();
            })
            .addOnFailureListener(exception -> listener.onFailure());
    }

    public static void updateDoctorStatus(String doctorEmail, boolean newStatus, MyCompleteListener listener) {
        userCollection("DOCTOR").document(doctorEmail).update("DOC_STATUS", newStatus)
            .addOnSuccessListener(result -> {
                for (DoctorModle doctor : g_doctorList) {
                    if (doctor.getDocEmail().equals(doctorEmail)) {
                        doctor.setDocStatus(newStatus);
                        break;
                    }
                }
                listener.onSuccess();
            })
            .addOnFailureListener(exception -> listener.onFailure());
    }

    public static void updateDoctorData(String originalEmail, DoctorModle updatedDoctor, MyCompleteListener listener) {
        CollectionReference doctors = userCollection("DOCTOR");
        WriteBatch batch = firestore().batch();
        batch.set(doctors.document(updatedDoctor.getDocEmail()), toMap(updatedDoctor));
        if (!originalEmail.equals(updatedDoctor.getDocEmail())) {
            // The address is the document id, so a new one requires a new document
            batch.delete(doctors.document(originalEmail));
        }
        batch.commit()
            .addOnSuccessListener(result -> {
                for (int i = 0; i < g_doctorList.size(); i++) {
                    if (g_doctorList.get(i).getDocEmail().equals(originalEmail)) {
                        g_doctorList.set(i, updatedDoctor);
                        break;
                    }
                }
                listener.onSuccess();
            })
            .addOnFailureListener(exception -> listener.onFailure());
    }

    private static Map<String, Object> toMap(DoctorModle doctor) {
        Map<String, Object> data = new ArrayMap<>();
        data.put("DOC_NAME", doctor.getDoctorName());
        data.put("DOC_SPECIALITY", doctor.getDocSpeciality());
        data.put("DOC_ADDRESS", doctor.getDocAddress());
        data.put("DOC_HOSPITAL", doctor.getDocHospital());
        data.put("DOC_EMAIL", doctor.getDocEmail());
        data.put("DOC_PHONE", doctor.getDocContact());
        data.put("DOC_STATUS", doctor.isDocStatus());
        return data;
    }

    /** Removes one medicine from an order, or the whole order if it was the last one. */
    static void cancelOrderItem(Order order, String medicineName, MyCompleteListener listener) {
        List<Medicine> remaining = new ArrayList<>();
        for (Medicine medicine : order.getCartList()) {
            if (!medicine.getName().equals(medicineName)) {
                remaining.add(medicine);
            }
        }
        DocumentReference document = userCollection("ORDERS").document(order.getOrderId());
        report(remaining.isEmpty() ? document.delete() : document.update("cartList", remaining), listener);
    }
}
