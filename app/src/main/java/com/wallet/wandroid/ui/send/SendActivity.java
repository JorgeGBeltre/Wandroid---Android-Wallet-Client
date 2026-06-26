package com.wallet.wandroid.ui.send;

import android.os.Bundle;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import com.wallet.wandroid.R;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.textfield.TextInputEditText;
import android.widget.ImageView;

public class SendActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_send);

        ImageView btnBack = findViewById(R.id.btnBack);
        MaterialButton btnSend = findViewById(R.id.btnSend);

        btnBack.setOnClickListener(v -> finish());

        btnSend.setOnClickListener(v -> {
            Toast.makeText(this, "Funcionalidad de envío en desarrollo", Toast.LENGTH_SHORT).show();
            finish();
        });
    }
}
