package com.example.vaccination.ui.citizen;

import android.Manifest;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.location.Location;
import android.os.Bundle;
import android.util.Log;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.core.app.ActivityCompat;
import androidx.fragment.app.FragmentActivity;

import com.example.vaccination.R;
import com.google.android.gms.location.FusedLocationProviderClient;
import com.google.android.gms.location.LocationServices;
import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.BitmapDescriptorFactory;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.MarkerOptions;
import com.google.android.gms.maps.model.PolylineOptions;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;

public class ClinicMapActivity extends FragmentActivity implements OnMapReadyCallback {

    private GoogleMap mMap;
    private String clinicName, address, phone, email;
    private double latitude, longitude;
    private TextView tvInfo;

    private FusedLocationProviderClient fusedLocationClient;
    private LatLng userLatLng;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_clinic_map);

        tvInfo = findViewById(R.id.tvInfo);

        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this);

        // Lấy dữ liệu từ Intent
        clinicName = getIntent().getStringExtra("name");
        address = getIntent().getStringExtra("address");
        phone = getIntent().getStringExtra("phone");
        email = getIntent().getStringExtra("email");
        latitude = getIntent().getDoubleExtra("lat", 0);
        longitude = getIntent().getDoubleExtra("lng", 0);

        Log.d("DEBUG_MAP", "Clinic name: " + clinicName);
        Log.d("DEBUG_MAP", "Lat: " + latitude + ", Lng: " + longitude);

        tvInfo.setText(clinicName + "\n" + address + "\n📞 " + phone + "\n✉️ " + email);

        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.map);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        }
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;

        if (ActivityCompat.checkSelfPermission(this,
                Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED &&
                ActivityCompat.checkSelfPermission(this,
                        Manifest.permission.ACCESS_COARSE_LOCATION) != PackageManager.PERMISSION_GRANTED) {

            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.ACCESS_FINE_LOCATION}, 1);
            return;
        }

        mMap.setMyLocationEnabled(true);
        fusedLocationClient.getLastLocation()
                .addOnSuccessListener(location -> {
                    if (location != null) {
                        userLatLng = new LatLng(location.getLatitude(), location.getLongitude());
                        LatLng clinicLatLng = new LatLng(latitude, longitude);

                        mMap.addMarker(new MarkerOptions()
                                .position(clinicLatLng)
                                .title(clinicName)
                                .snippet(address));

                        mMap.addMarker(new MarkerOptions()
                                .position(userLatLng)
                                .title("Your Location")
                                .icon(BitmapDescriptorFactory.defaultMarker(BitmapDescriptorFactory.HUE_BLUE)));

                        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(userLatLng, 13));

                        drawRoute(userLatLng, clinicLatLng);
                    } else {
                        Toast.makeText(this, "Cannot retrieve your location!", Toast.LENGTH_SHORT).show();
                    }
                })
                .addOnFailureListener(e -> {
                    Toast.makeText(this, "Lỗi khi lấy vị trí: " + e.getMessage(), Toast.LENGTH_SHORT).show();
                });
    }

    private void drawRoute(LatLng userLatLng, LatLng clinicLatLng) {
        String url = "https://router.project-osrm.org/route/v1/driving/"
                + userLatLng.longitude + "," + userLatLng.latitude + ";"
                + clinicLatLng.longitude + "," + clinicLatLng.latitude
                + "?overview=full&geometries=geojson";

        new Thread(() -> {
            try {
                URL apiUrl = new URL(url);
                HttpURLConnection conn = (HttpURLConnection) apiUrl.openConnection();
                conn.setRequestMethod("GET");
                conn.connect();

                BufferedReader reader = new BufferedReader(new InputStreamReader(conn.getInputStream()));
                StringBuilder response = new StringBuilder();
                String line;
                while ((line = reader.readLine()) != null) {
                    response.append(line);
                }
                reader.close();

                JSONObject json = new JSONObject(response.toString());
                JSONArray routes = json.getJSONArray("routes");

                if (routes.length() > 0) {
                    JSONArray coordinates = routes.getJSONObject(0)
                            .getJSONObject("geometry")
                            .getJSONArray("coordinates");

                    PolylineOptions polylineOptions = new PolylineOptions()
                            .color(Color.BLUE)
                            .width(10f);

                    for (int i = 0; i < coordinates.length(); i++) {
                        JSONArray coord = coordinates.getJSONArray(i);
                        double lng = coord.getDouble(0);
                        double lat = coord.getDouble(1);
                        polylineOptions.add(new LatLng(lat, lng));
                    }

                    runOnUiThread(() -> mMap.addPolyline(polylineOptions));
                } else {
                    Log.e("ROUTE", "No routes found!");
                }

            } catch (Exception e) {
                e.printStackTrace();
                Log.e("ROUTE", "Error: " + e.getMessage());
            }
        }).start();
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions,
                                           @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == 1 && grantResults.length > 0 &&
                grantResults[0] == PackageManager.PERMISSION_GRANTED) {
            onMapReady(mMap);
        }
    }
}