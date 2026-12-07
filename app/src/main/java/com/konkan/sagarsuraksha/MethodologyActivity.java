package com.konkan.sagarsuraksha;

import android.os.Bundle;
import android.widget.ImageButton;

import androidx.appcompat.app.AppCompatActivity;

public class MethodologyActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_methodology);

        ImageButton btnBack = findViewById(R.id.btnMethodologyBack);
        btnBack.setOnClickListener(v -> finish());
    }
}
