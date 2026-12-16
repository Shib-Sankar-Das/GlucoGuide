package com.faltenreich.diaguard;

import android.content.Intent;
import android.content.pm.ActivityInfo;
import android.os.Bundle;
import android.view.View;
import android.widget.Button;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

public class FindDoctorActivity extends AppCompatActivity {

    private RecyclerView DoctorView;
    private DoctorAdapter adapter;
    private Button AddDoctor;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_find_doctor);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });



        this.setRequestedOrientation(ActivityInfo.SCREEN_ORIENTATION_PORTRAIT);


        DoctorView = findViewById(R.id.doc_recycler_view);
        AddDoctor = findViewById(R.id.addDocButton);

        AddDoctor.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View view) {startActivity(new Intent(FindDoctorActivity.this, AddDoctor.class));
                finish();

            }
        });

        LinearLayoutManager layoutManager = new LinearLayoutManager(this);
        layoutManager.setOrientation(RecyclerView.VERTICAL);
        DoctorView.setLayoutManager(layoutManager);


        adapter = new DoctorAdapter(DbQuery.g_doctorList, this);
        DoctorView.setAdapter(adapter);


    }

    @Override
    protected void onResume() {
        super.onResume();
        // Refresh the list when returning to this activity
        adapter.notifyDataSetChanged();
    }
}
