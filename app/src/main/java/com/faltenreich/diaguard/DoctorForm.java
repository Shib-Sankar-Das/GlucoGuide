package com.faltenreich.diaguard;

import android.app.Activity;
import android.text.InputFilter;
import android.widget.EditText;

import com.faltenreich.diaguard.shared.security.InputValidator;

/** Inputs shared by the screens to add and to edit a doctor. The limits match the Firestore rules. */
class DoctorForm {

    private final EditText name, speciality, address, hospital, email, contact;

    DoctorForm(Activity activity) {
        name = input(activity, R.id.doctorName, 100);
        speciality = input(activity, R.id.docSpeciality, 100);
        address = input(activity, R.id.docAdd, 300);
        hospital = input(activity, R.id.docHospital, 200);
        email = input(activity, R.id.docEmail, InputValidator.MAX_EMAIL_LENGTH);
        contact = input(activity, R.id.docPhone, 20);
    }

    private static EditText input(Activity activity, int viewId, int maxLength) {
        EditText input = activity.findViewById(viewId);
        input.setSingleLine(true);
        input.setFilters(new InputFilter[] { new InputFilter.LengthFilter(maxLength) });
        return input;
    }

    void show(DoctorModle doctor) {
        name.setText(doctor.getDoctorName());
        speciality.setText(doctor.getDocSpeciality());
        address.setText(doctor.getDocAddress());
        hospital.setText(doctor.getDocHospital());
        email.setText(doctor.getDocEmail());
        contact.setText(doctor.getDocContact());
    }

    /**
     * Returns the entered doctor, or null after marking the invalid input.
     *
     * @param originalEmail Address of the edited doctor, or null for a new one
     */
    DoctorModle read(String originalEmail, boolean status) {
        if (text(name).isEmpty()) {
            return reject(name, "Enter the name of the doctor");
        }
        if (!InputValidator.isEmail(text(email))) {
            return reject(email, "Enter a valid email address");
        }
        if (!text(email).equals(originalEmail)) {
            for (DoctorModle doctor : DbQuery.g_doctorList) {
                if (doctor.getDocEmail().equals(text(email))) {
                    return reject(email, "There is already a doctor with this email address");
                }
            }
        }
        return new DoctorModle(text(name), text(speciality), text(address), text(hospital), text(email), text(contact), status);
    }

    private static DoctorModle reject(EditText input, String message) {
        input.setError(message);
        input.requestFocus();
        return null;
    }

    private static String text(EditText input) {
        return input.getText().toString().trim();
    }
}
