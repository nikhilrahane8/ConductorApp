package com.smartbus.conductorapp;

import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.view.View;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.RadioGroup;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.zxing.BarcodeFormat;
import com.journeyapps.barcodescanner.BarcodeEncoder;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class TicketGenerationActivity extends AppCompatActivity {

    // Views
    private Spinner spinnerFrom, spinnerTo;
    private TextView tvTicketCount, tvRouteName, tvQrTimer;
    private Button btnCashTicket, btnUpiTicket, btnEndTrip, btnConfirmPayment;
    private CardView cardQrCode;
    private ImageView imgQrCode;
    private String routeName;
    private RadioGroup rgTicketType;

    // DATA
    private String vehicleId;
    private int ticketCount = 0;
    private DatabaseReference busRef;
    private CountDownTimer qrTimer;

    // CURRENT ROUTE STOPS (Dynamic list based on selection)
    private ArrayList<String> currentRouteStops;

    // UPI CONFIG
    final String UPI_ID = "vikirahane@ibl";
    final String UPI_NAME = "Smart Bus";

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        androidx.appcompat.app.AppCompatDelegate.setDefaultNightMode(androidx.appcompat.app.AppCompatDelegate.MODE_NIGHT_NO);
        if (android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.M) {
            getWindow().getDecorView().setSystemUiVisibility(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
            getWindow().setStatusBarColor(android.graphics.Color.WHITE);
        }
        setContentView(R.layout.activity_ticket_generation);

        vehicleId = getIntent().getStringExtra("VEHICLE_ID");
        SharedPreferences prefs = getSharedPreferences("BusAppPrefs", MODE_PRIVATE);

        // 1. Get Route Name
        routeName = prefs.getString("savedRoute", "Unknown Route");

        // Init Views
        spinnerFrom = findViewById(R.id.spinnerFrom);
        spinnerTo = findViewById(R.id.spinnerTo);
        tvTicketCount = findViewById(R.id.tvTicketCount);
        tvRouteName = findViewById(R.id.tvRouteName);
        tvQrTimer = findViewById(R.id.tvQrTimer);
        rgTicketType = findViewById(R.id.rgTicketType);

        btnCashTicket = findViewById(R.id.btnGenerateTicket);
        btnUpiTicket = findViewById(R.id.btnUpiTicket);
        btnEndTrip = findViewById(R.id.btnEndTrip);
        btnConfirmPayment = findViewById(R.id.btnConfirmPayment);

        cardQrCode = findViewById(R.id.cardQrCode);
        imgQrCode = findViewById(R.id.imgQrCode);

        tvRouteName.setText("Route: " + routeName + "\nBus: " + vehicleId);

        // 2. SETUP SPINNERS WITH CORRECT DATA
        // We prioritize the list passed from the previous activity
        currentRouteStops = getIntent().getStringArrayListExtra("STOPS_LIST");

        // Fallback: If intent is empty, try to load from RouteData class
        if (currentRouteStops == null || currentRouteStops.isEmpty()) {
            currentRouteStops = RouteData.getRoutes().get(routeName);
        }

        // Safety Fallback
        if (currentRouteStops == null || currentRouteStops.isEmpty()) {
            currentRouteStops = new ArrayList<>();
            currentRouteStops.add("Source");
            currentRouteStops.add("Destination");
        }

        ArrayAdapter<String> adapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_dropdown_item, currentRouteStops);
        spinnerFrom.setAdapter(adapter);
        spinnerTo.setAdapter(adapter);

        // Select Start (0) and End (Last) by default
        if (currentRouteStops.size() > 1) {
            spinnerFrom.setSelection(0);
            spinnerTo.setSelection(currentRouteStops.size() - 1);
        }

        busRef = FirebaseDatabase.getInstance().getReference("buses").child(vehicleId);

        // --- BUTTON ACTIONS ---

        btnCashTicket.setOnClickListener(v -> {
            stopQrTimer();
            generateTicket("CASH");
        });

        btnUpiTicket.setOnClickListener(v -> showUpiQrCode());

        btnConfirmPayment.setOnClickListener(v -> {
            stopQrTimer();
            generateTicket("UPI");
            Toast.makeText(this, "Payment Received!", Toast.LENGTH_SHORT).show();
        });

        btnEndTrip.setOnClickListener(v -> {
            Intent serviceIntent = new Intent(this, LocationService.class);
            stopService(serviceIntent);

            busRef.removeValue(); // Clear tickets and location
            prefs.edit().putBoolean("isTracking", false).apply();

            Intent intent = new Intent(TicketGenerationActivity.this, RouteSelectionActivity.class);
            intent.putExtra("VEHICLE_ID", vehicleId);
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
            finish();
            Toast.makeText(this, "Trip Ended.", Toast.LENGTH_SHORT).show();
        });
    }

    private void showUpiQrCode() {
        int fromIdx = spinnerFrom.getSelectedItemPosition();
        int toIdx = spinnerTo.getSelectedItemPosition();

        if (toIdx <= fromIdx) {
            Toast.makeText(this, "Destination must be after Source!", Toast.LENGTH_SHORT).show();
            return;
        }

        // Price Logic
        int basePrice = (toIdx - fromIdx) * 50;
        int finalPrice = basePrice;
        if (rgTicketType.getCheckedRadioButtonId() == R.id.rbHalf) {
            finalPrice = basePrice / 2;
        }

        String amount = finalPrice + ".00";
        String note = "Bus " + vehicleId;
        String upiStr = "upi://pay?pa=" + UPI_ID + "&pn=" + UPI_NAME + "&am=" + amount + "&tn=" + note;

        try {
            BarcodeEncoder barcodeEncoder = new BarcodeEncoder();
            Bitmap bitmap = barcodeEncoder.encodeBitmap(upiStr, BarcodeFormat.QR_CODE, 400, 400);
            imgQrCode.setImageBitmap(bitmap);

            cardQrCode.setVisibility(View.VISIBLE);
            startQrTimer();
            Toast.makeText(this, "Waiting for ₹" + amount, Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    private void startQrTimer() {
        if (qrTimer != null) qrTimer.cancel();
        qrTimer = new CountDownTimer(30000, 1000) {
            public void onTick(long millisUntilFinished) {
                tvQrTimer.setText("Expires in: " + millisUntilFinished / 1000 + "s");
            }
            public void onFinish() {
                cardQrCode.setVisibility(View.GONE);
                Toast.makeText(TicketGenerationActivity.this, "QR Expired!", Toast.LENGTH_LONG).show();
            }
        }.start();
    }

    private void stopQrTimer() {
        if (qrTimer != null) qrTimer.cancel();
        cardQrCode.setVisibility(View.GONE);
    }

    private void generateTicket(String type) {
        // 1. Get Indices directly from Spinner (This works because Spinner holds the correct Route stops)
        int startIdx = spinnerFrom.getSelectedItemPosition();
        int endIdx = spinnerTo.getSelectedItemPosition();

        // 2. Validation
        if (startIdx >= endIdx) {
            Toast.makeText(this, "Destination must be after Source!", Toast.LENGTH_SHORT).show();
            return;
        }

        // 3. Save to Firebase
        ticketCount++;
        tvTicketCount.setText(String.valueOf(ticketCount));

        String id = busRef.child("active_tickets").push().getKey();

        // Save indices (Example: Pune=0, Mumbai=3 for Route 2)
        TicketModel ticket = new TicketModel(startIdx, endIdx, type);

        if (id != null) {
            busRef.child("active_tickets").child(id).setValue(ticket);
        }

        if(type.equals("CASH")) Toast.makeText(this, "Ticket Created!", Toast.LENGTH_SHORT).show();
    }

    public static class TicketModel {
        public int startIdx, endIdx;
        public String type, time;

        public TicketModel(int f, int t, String type) {
            this.startIdx = f;
            this.endIdx = t;
            this.type = type;
            this.time = new SimpleDateFormat("HH:mm", Locale.getDefault()).format(new Date());
        }
    }
}