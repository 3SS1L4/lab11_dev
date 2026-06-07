package com.example.lab11;

import android.Manifest;
import android.annotation.SuppressLint;
import android.content.Context;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.location.LocationListener;
import android.location.LocationManager;
import android.os.Bundle;
import android.provider.Settings;
import android.view.View;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;

import com.android.volley.Request;
import com.android.volley.RequestQueue;
import com.android.volley.toolbox.StringRequest;
import com.android.volley.toolbox.Volley;
import com.google.android.material.button.MaterialButton;
import com.google.android.material.progressindicator.CircularProgressIndicator;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

public class MainActivity extends AppCompatActivity {

    // --- CONFIGURATION ---
    // Remplacez par votre IP locale (ex: 192.168.1.15)
    private static final String BASE_URL = "http://192.168.1.1/localisation/createPosition.php"; 
    private static final int REQUEST_CODE = 1001;

    private TextView tvCoordinates, tvAddress, tvLastSync, statusBadge;
    private CircularProgressIndicator syncProgress;
    private MaterialButton btnForceSync;
    
    private LocationManager locationManager;
    private RequestQueue requestQueue;
    private Location lastKnownLocation;
    private String deviceId;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initUI();
        setupServices();
        checkPermissionsAndStart();
    }

    private void initUI() {
        tvCoordinates = findViewById(R.id.tvCoordinates);
        tvAddress = findViewById(R.id.tvAddress);
        tvLastSync = findViewById(R.id.tvLastSync);
        statusBadge = findViewById(R.id.statusBadge);
        syncProgress = findViewById(R.id.syncProgress);
        btnForceSync = findViewById(R.id.btnForceSync);

        btnForceSync.setOnClickListener(v -> {
            if (lastKnownLocation != null) {
                sendToServer(lastKnownLocation);
            } else {
                Toast.makeText(this, "Attente du signal GPS...", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void setupServices() {
        locationManager = (LocationManager) getSystemService(Context.LOCATION_SERVICE);
        requestQueue = Volley.newRequestQueue(this);
        deviceId = Settings.Secure.getString(getContentResolver(), Settings.Secure.ANDROID_ID);
    }

    private void checkPermissionsAndStart() {
        if (ActivityCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION,
                    Manifest.permission.READ_PHONE_STATE
            }, REQUEST_CODE);
        } else {
            startTracking();
        }
    }

    @SuppressLint("MissingPermission")
    private void startTracking() {
        // On écoute le GPS et le Réseau pour plus de réactivité
        locationManager.requestLocationUpdates(LocationManager.GPS_PROVIDER, 10000, 5, locationListener);
        locationManager.requestLocationUpdates(LocationManager.NETWORK_PROVIDER, 10000, 5, locationListener);
        
        statusBadge.setText("TRACKING ACTIF");
        statusBadge.setBackgroundColor(Color.parseColor("#E8F5E9"));
        statusBadge.setTextColor(Color.parseColor("#2E7D32"));
    }

    private final LocationListener locationListener = new LocationListener() {
        @Override
        public void onLocationChanged(@NonNull Location location) {
            lastKnownLocation = location;
            updateDisplay(location);
            sendToServer(location);
        }

        @Override
        public void onProviderDisabled(@NonNull String provider) {
            statusBadge.setText("GPS DÉSACTIVÉ");
            statusBadge.setBackgroundColor(Color.parseColor("#FFEBEE"));
            statusBadge.setTextColor(Color.parseColor("#C62828"));
        }
    };

    private void updateDisplay(Location loc) {
        String coords = String.format(Locale.getDefault(), "%.6f , %.6f", loc.getLatitude(), loc.getLongitude());
        tvCoordinates.setText(coords);
        tvAddress.setText("Précision: " + (int)loc.getAccuracy() + "m | Altitude: " + (int)loc.getAltitude() + "m");
    }

    private void sendToServer(Location loc) {
        syncProgress.setVisibility(View.VISIBLE);
        
        StringRequest request = new StringRequest(Request.Method.POST, BASE_URL,
                response -> {
                    syncProgress.setVisibility(View.INVISIBLE);
                    String time = new SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(new Date());
                    tvLastSync.setText(time + " (Succès)");
                },
                error -> {
                    syncProgress.setVisibility(View.INVISIBLE);
                    tvLastSync.setText("Échec réseau");
                }
        ) {
            @Override
            protected Map<String, String> getParams() {
                Map<String, String> params = new HashMap<>();
                params.put("latitude", String.valueOf(loc.getLatitude()));
                params.put("longitude", String.valueOf(loc.getLongitude()));
                params.put("date_position", new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault()).format(new Date()));
                params.put("imei", deviceId);
                return params;
            }
        };

        requestQueue.add(request);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CODE && grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            startTracking();
        }
    }
}