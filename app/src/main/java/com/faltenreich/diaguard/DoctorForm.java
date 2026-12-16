package com.faltenreich.diaguard;

import android.text.InputFilter;
import android.widget.EditText;

import androidx.annotation.Nullable;

import com.faltenreich.diaguard.databinding.ActivityDoctorFormBinding;
import com.faltenreich.diaguard.shared.security.InputValidator;

/** Inputs shared by the screens to add and to edit a doctor. The limits match the Firestore rules. */
class DoctorForm {

    private final ActivityDoctorFormBinding binding;

    DoctorForm(ActivityDoctorFormBinding binding) {
        this.binding = binding;
        limit(binding.name, 100);
        limit(binding.speciality, 100);
        limit(binding.hospital, 200);
        limit(binding.address, 300);
        limit(binding.email, InputValidator.MAX_EMAIL_LENGTH);
        limit(binding.phone, 20);
    }

    private static void limit(EditText input, int maxLength) {
        input.setFilters(new InputFilter[] { new InputFilter.LengthFilter(maxLength) });
        Inputs.clearErrorOnChange(input);
    }

    void show(DoctorModle doctor) {
        binding.name.setText(doctor.getDoctorName());
        binding.speciality.setText(doctor.getDocSpeciality());
        binding.hospital.setText(doctor.getDocHospital());
        binding.address.setText(doctor.getDocAddress());
        binding.email.setText(doctor.getDocEmail());
        binding.phone.setText(doctor.getDocContact());
        binding.current.setChecked(doctor.isDocStatus());
    }

    /**
     * Returns the entered doctor, or null after marking the invalid input.
     *
     * @param originalEmail Address of the edited doctor, or null for a new one
     */
    @Nullable
    DoctorModle read(@Nullable String originalEmail) {
        String name = Inputs.text(binding.name);
        String email = Inputs.text(binding.email);
        if (name.isEmpty()) {
            return reject(binding.name, R.string.error_doctor_name);
        }
        if (!InputValidator.isEmail(email)) {
            return reject(binding.email, R.string.error_email);
        }
        // The address is the document id, so a second doctor with the same one would replace the first
        if (!email.equals(originalEmail) && DbQuery.findDoctor(email) != null) {
            return reject(binding.email, R.string.error_doctor_exists);
        }
        return new DoctorModle(
            name,
            Inputs.text(binding.speciality),
            Inputs.text(binding.address),
            Inputs.text(binding.hospital),
            email,
            Inputs.text(binding.phone),
            binding.current.isChecked()
        );
    }

    @Nullable
    private static DoctorModle reject(EditText input, int error) {
        Inputs.reject(input, input.getContext().getString(error));
        return null;
    }
}
