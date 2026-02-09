package com.smartbus.conductorapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.os.Build;
import android.os.Bundle;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.Spinner;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import com.google.firebase.database.FirebaseDatabase; // <--- ADDED IMPORT
import java.util.ArrayList;

public class RouteSelectionActivity extends AppCompatActivity {

    private static final int PERMISSION_REQUEST_CODE = 100;
    private Spinner spinnerRoutes;
    private Button btnStartTracking, btnLogout;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // --- UI SETUP ---
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            getWindow().setStatusBarColor(android.graphics.Color.WHITE);
        }

        // 1. SESSION CHECK
        SharedPreferences prefs = getSharedPreferences("BusAppPrefs", MODE_PRIVATE);
        boolean isTracking = prefs.getBoolean("isTracking", false);

        if (isTracking) {
            String savedRoute = prefs.getString("savedRoute", "");
            String savedVehicle = prefs.getString("savedVehicle", "");
            goToTicketPage(savedVehicle, savedRoute);
            return;
        }

        setContentView(R.layout.activity_route_selection);

        // 2. Init Views
        spinnerRoutes = findViewById(R.id.spinnerRoutes);
        btnStartTracking = findViewById(R.id.btnStartTracking);
        btnLogout = findViewById(R.id.btnLogout);

        // 3. Setup Routes Spinner
        String[] routeNames = {"Pune - Sangamner", "Pune - Mumbai","Pune - Ahilyanagar"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, routeNames);
        spinnerRoutes.setAdapter(adapter);

        // 4. Buttons
        btnStartTracking.setOnClickListener(v -> {
            if (checkPermissions()) startTheService();
            else requestPermissions();
        });

        btnLogout.setOnClickListener(v -> logOut());
    }

    private void logOut() {
        SharedPreferences prefs = getSharedPreferences("BusAppPrefs", MODE_PRIVATE);
        prefs.edit().clear().apply();

        Intent intent = new Intent(this, LoginActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        startActivity(intent);
        finish();
    }

    private void startTheService() {
        String vehicleNo = getIntent().getStringExtra("VEHICLE_ID");
        if (vehicleNo == null) {
            SharedPreferences prefs = getSharedPreferences("BusAppPrefs", MODE_PRIVATE);
            vehicleNo = prefs.getString("savedVehicle", "MH12-UNKNOWN");
        }

        String selectedRoute = spinnerRoutes.getSelectedItem().toString();

        // --- NEW CODE: SAVE ROUTE TO FIREBASE ---
        // This fixes the search issue in the Passenger App!
        FirebaseDatabase.getInstance().getReference("buses")
                .child(vehicleNo)
                .child("route")
                .setValue(selectedRoute);
        // ----------------------------------------

        SharedPreferences prefs = getSharedPreferences("BusAppPrefs", MODE_PRIVATE);
        prefs.edit()
                .putBoolean("isTracking", true)
                .putString("savedRoute", selectedRoute)
                .putString("savedVehicle", vehicleNo)
                .apply();

        Intent serviceIntent = new Intent(this, LocationService.class);
        serviceIntent.putExtra("VEHICLE_ID", vehicleNo);

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(serviceIntent);
        } else {
            startService(serviceIntent);
        }

        goToTicketPage(vehicleNo, selectedRoute);
        Toast.makeText(this, "Tracking Started!", Toast.LENGTH_SHORT).show();
    }

    private void goToTicketPage(String vehicleNo, String routeName) {
        Intent intent = new Intent(RouteSelectionActivity.this, TicketGenerationActivity.class);
        intent.putExtra("VEHICLE_ID", vehicleNo);

        if (RouteData.getRoutes().containsKey(routeName)) {
            ArrayList<String> stops = RouteData.getRoutes().get(routeName);
            intent.putStringArrayListExtra("STOPS_LIST", stops);
        } else {
            ArrayList<String> defaultStops = new ArrayList<>();
            defaultStops.add("Start");
            defaultStops.add("End");
            intent.putStringArrayListExtra("STOPS_LIST", defaultStops);
        }

        startActivity(intent);
        finish();
    }

    private boolean checkPermissions() {
        return ActivityCompat.checkSelfPermission(this, android.Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED;
    }

    private void requestPermissions() {
        ActivityCompat.requestPermissions(this, new String[]{
                android.Manifest.permission.ACCESS_FINE_LOCATION,
                android.Manifest.permission.ACCESS_COARSE_LOCATION,
                android.Manifest.permission.POST_NOTIFICATIONS
        }, PERMISSION_REQUEST_CODE);
    }
}