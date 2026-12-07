package com.konkan.sagarsuraksha;

import android.os.Bundle;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;

public class SafetyGuideActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_safety_guide);

        ImageButton btnBack = findViewById(R.id.btnSafetyBack);
        btnBack.setOnClickListener(v -> finish());
    }
}
