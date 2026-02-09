package com.smartbus.conductorapp;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import androidx.appcompat.app.AppCompatActivity;

public class LoginActivity extends AppCompatActivity {

    private EditText etVehicleNo;
    private Button btnContinue;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);

        // --- BLOCK 2: FORCE BLUE STATUS BAR (Java Override) ---
        // --- FORCE BLACK ICONS (Light Status Bar Mode) ---
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            android.view.Window window = getWindow();

            // 1. Allow us to paint the background
            window.addFlags(android.view.WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);

            // 2. Set Background to WHITE (So black icons show up)
            window.setStatusBarColor(android.graphics.Color.WHITE);

            // 3. FORCE ICONS TO BE BLACK
            // "SYSTEM_UI_FLAG_LIGHT_STATUS_BAR" tells Android:
            // "My background is light, so please draw the text/icons in BLACK."
            window.getDecorView().setSystemUiVisibility(android.view.View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
// -------------------------------------------------
        setContentView(R.layout.activity_login);


        etVehicleNo = findViewById(R.id.etVehicleNo);
        btnContinue = findViewById(R.id.btnContinue);

        // Check if we already saved a vehicle number (Auto-Login feature)
        SharedPreferences prefs = getSharedPreferences("BusAppPrefs", MODE_PRIVATE);
        String savedBusNo = prefs.getString("vehicle_no", null);

        if (savedBusNo != null) {
            // If already logged in, skip to next screen
            goToRoutePage(savedBusNo);
        }

        btnContinue.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String vehicleNo = etVehicleNo.getText().toString().trim().toUpperCase();

                if (TextUtils.isEmpty(vehicleNo)) {
                    etVehicleNo.setError("Vehicle Number is required");
                    return;
                }

                // Save the vehicle number locally so we don't ask for it again
                SharedPreferences.Editor editor = prefs.edit();
                editor.putString("vehicle_no", vehicleNo);
                editor.apply();

                goToRoutePage(vehicleNo);
            }
        });
    }

    private void goToRoutePage(String vehicleNo) {
        Intent intent = new Intent(LoginActivity.this, RouteSelectionActivity.class);
        // We pass the vehicle number to the next screen
        intent.putExtra("VEHICLE_ID", vehicleNo);
        startActivity(intent);
        finish();
    }
}