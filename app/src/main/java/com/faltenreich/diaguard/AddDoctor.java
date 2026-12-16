package com.faltenreich.diaguard;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.Toast;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;


public class AddDoctor extends AppCompatActivity {

    private CheckBox DocStatus;
    private Button DocSubmit;

    @Override
    public void onBackPressed() {
        Intent intent = new Intent(AddDoctor.this, FindDoctorActivity.class);
        startActivity(intent);
        finish();
        super.onBackPressed();
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_add_doctor);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        this.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);



        DoctorForm form = new DoctorForm(this);
        DocStatus = findViewById(R.id.checkBox);
        DocSubmit = findViewById(R.id.addButton);

        DocSubmit.setOnClickListener(view -> {
            DoctorModle doctor = form.read(null, DocStatus.isChecked());
            if (doctor != null) {
                addDoctor(doctor);
            }
        });
    }

    private void addDoctor(DoctorModle doctor) {
        DocSubmit.setEnabled(false);
        DbQuery.createDoctor(doctor, new MyCompleteListener() {
            @Override
            public void onSuccess() {
                Toast.makeText(AddDoctor.this, "Doctor Added", Toast.LENGTH_SHORT).show();
                DbQuery.g_doctorList.add(doctor);
                startActivity(new Intent(AddDoctor.this, FindDoctorActivity.class));
                finish();
            }

            @Override
            public void onFailure() {
                DocSubmit.setEnabled(true);
                Toast.makeText(AddDoctor.this, "Failed to add Doctor", Toast.LENGTH_SHORT).show();
            }
        });
    }
}
