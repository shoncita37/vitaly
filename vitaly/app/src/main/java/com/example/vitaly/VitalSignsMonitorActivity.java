package com.example.vitaly;

import android.Manifest;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.google.android.gms.maps.CameraUpdateFactory;
import com.google.android.gms.maps.GoogleMap;
import com.google.android.gms.maps.OnMapReadyCallback;
import com.google.android.gms.maps.SupportMapFragment;
import com.google.android.gms.maps.model.LatLng;
import com.google.android.gms.maps.model.Marker;
import com.google.android.gms.maps.model.MarkerOptions;

import java.util.Locale;
import java.util.Random;


public class VitalSignsMonitorActivity extends AppCompatActivity implements OnMapReadyCallback {

    private TextView tvHeartRate, tvSpO2, tvSleepQuality, tvRespiratoryRate;
    private Button btnBackFromVitalSigns, btnEmergencyCall, btnRegisterEmergencyContact;

    private ImageView imgBraceletStatus;
    private TextView tvBraceletStatus;
    private boolean isBraceletConnected = false;
    private Handler braceletStatusHandler;
    private Runnable braceletStatusRunnable;
    private static final int BRACELET_STATUS_CHECK_INTERVAL_MS = 10000;

    private Handler handlerVitalSigns;
    private Runnable runnableVitalSigns;
    private Random randomVitalSigns;

    private Handler handlerGeolocation;
    private Runnable runnableGeolocation;
    private Random randomGeolocation;

    private static final int UPDATE_INTERVAL_MS = 2000;
    private static final int GEO_UPDATE_INTERVAL_MS = 5000;

    private static final int REQUEST_CALL_PHONE_PERMISSION = 123;
    private static final String EMERGENCY_NUMBER = "+56987274966";

    private static final String TAG = "VitalSignsMonitor";

    private String idUsuarioLogeado;
    private String tipoUsuarioLogeado;
    private String nombreUsuarioLogeado;

    private GoogleMap mMap;
    private Marker abueloMarker;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_vital_signs_monitor);

        idUsuarioLogeado = getIntent().getStringExtra("ID_USUARIO_LOGEADO");
        tipoUsuarioLogeado = getIntent().getStringExtra("TIPO_USUARIO_LOGEADO");
        nombreUsuarioLogeado = getIntent().getStringExtra("NOMBRE_USUARIO_LOGEADO");

        if (TextUtils.isEmpty(idUsuarioLogeado) || TextUtils.isEmpty(tipoUsuarioLogeado)) {
            SharedPreferences prefs = getSharedPreferences("user_prefs", MODE_PRIVATE);
            idUsuarioLogeado = prefs.getString("logged_in_user_id", null);
            tipoUsuarioLogeado = prefs.getString("logged_in_user_type", null);
            nombreUsuarioLogeado = prefs.getString("logged_in_user_name", null);
        }

        initUI();

        randomVitalSigns = new Random();
        randomGeolocation = new Random();

        handlerVitalSigns = new Handler(Looper.getMainLooper());
        handlerGeolocation = new Handler(Looper.getMainLooper());
        braceletStatusHandler = new Handler(Looper.getMainLooper());


        runnableVitalSigns = new Runnable() {
            @Override
            public void run() {
                if (isBraceletConnected) {
                    updateVitalSigns();
                } else {
                    tvHeartRate.setText("--");
                    tvSpO2.setText("--");
                    tvSleepQuality.setText("--");
                    tvRespiratoryRate.setText("--");
                }
                handlerVitalSigns.postDelayed(this, UPDATE_INTERVAL_MS);
            }
        };

        runnableGeolocation = new Runnable() {
            @Override
            public void run() {
                updateGeolocationOnMap();
                handlerGeolocation.postDelayed(this, GEO_UPDATE_INTERVAL_MS);
            }
        };

        braceletStatusRunnable = new Runnable() {
            @Override
            public void run() {
                isBraceletConnected = new Random().nextBoolean();
                updateBraceletStatusUI();
                braceletStatusHandler.postDelayed(this, BRACELET_STATUS_CHECK_INTERVAL_MS);
            }
        };


        initVitalSignsSimulation();
        braceletStatusHandler.post(braceletStatusRunnable);


        btnBackFromVitalSigns.setOnClickListener(v -> regresarAMonitor());
        btnEmergencyCall.setOnClickListener(v -> performDirectCall());
        btnRegisterEmergencyContact.setOnClickListener(v -> goToEmergencyContactsActivity());


        SupportMapFragment mapFragment = (SupportMapFragment) getSupportFragmentManager()
                .findFragmentById(R.id.mapFragment);
        if (mapFragment != null) {
            mapFragment.getMapAsync(this);
        } else {
            Log.e(TAG, "Error: mapFragment es nulo en onCreate.");
            Toast.makeText(this, "Error al cargar el mapa.", Toast.LENGTH_LONG).show();
        }
    }

    private void initUI() {
        tvHeartRate = findViewById(R.id.tvHeartRate);
        tvSpO2 = findViewById(R.id.tvSpO2);
        tvSleepQuality = findViewById(R.id.tvSleepQuality);
        tvRespiratoryRate = findViewById(R.id.tvRespiratoryRate);
        btnBackFromVitalSigns = findViewById(R.id.btnBackFromVitalSigns);
        btnEmergencyCall = findViewById(R.id.btnEmergencyCall);
        btnRegisterEmergencyContact = findViewById(R.id.btnRegisterEmergencyContact);

        imgBraceletStatus = findViewById(R.id.imgBraceletStatus);
        tvBraceletStatus = findViewById(R.id.tvBraceletStatus);
    }

    private void initVitalSignsSimulation() {
        handlerVitalSigns.post(runnableVitalSigns);
        handlerGeolocation.post(runnableGeolocation);
    }

    private void updateBraceletStatusUI() {
        if (isBraceletConnected) {
            imgBraceletStatus.setImageResource(R.drawable.ic_status_connected);
            tvBraceletStatus.setText("Pulsera: Conectada");
            tvBraceletStatus.setTextColor(ContextCompat.getColor(this, R.color.green));
            Toast.makeText(this, "Pulsera conectada. Monitoreando signos vitales.", Toast.LENGTH_SHORT).show();
        } else {
            imgBraceletStatus.setImageResource(R.drawable.ic_status_disconnected);
            tvBraceletStatus.setText("Pulsera: Desconectada");
            tvBraceletStatus.setTextColor(ContextCompat.getColor(this, R.color.red500));
            Toast.makeText(this, "Pulsera desconectada. Datos no disponibles.", Toast.LENGTH_SHORT).show();
        }
    }


    private void updateVitalSigns() {
        int heartRate = 60 + randomVitalSigns.nextInt(40);
        tvHeartRate.setText(String.valueOf(heartRate));

        double spo2 = 95.0 + randomVitalSigns.nextDouble() * 4.0;
        tvSpO2.setText(String.format(Locale.getDefault(), "%.1f", spo2));

        String[] sleepQualities = {"Excelente", "Buena", "Regular", "Mala"};
        String sleepQuality = sleepQualities[randomVitalSigns.nextInt(sleepQualities.length)];
        tvSleepQuality.setText(sleepQuality);

        int respiratoryRate = 12 + randomVitalSigns.nextInt(8);
        tvRespiratoryRate.setText(String.valueOf(respiratoryRate));
    }

    private void updateGeolocationOnMap() {
        if (mMap == null) {
            Log.w(TAG, "Mapa no listo para actualizar ubicación.");
            return;
        }

        double simulatedLatitude = -33.50 + (randomGeolocation.nextDouble() * 0.1) - 0.05;
        double simulatedLongitude = -70.65 + (randomGeolocation.nextDouble() * 0.1) - 0.05;

        LatLng simulatedLocation = new LatLng(simulatedLatitude, simulatedLongitude);

        if (abueloMarker == null) {
            abueloMarker = mMap.addMarker(new MarkerOptions().position(simulatedLocation).title("Ubicación del Abuelo"));
        } else {
            abueloMarker.setPosition(simulatedLocation);
        }
        mMap.animateCamera(CameraUpdateFactory.newLatLngZoom(simulatedLocation, 15));
    }

    @Override
    public void onMapReady(@NonNull GoogleMap googleMap) {
        mMap = googleMap;
        mMap.getUiSettings().setZoomControlsEnabled(true);

        LatLng santiago = new LatLng(-33.4489, -70.6693);
        mMap.moveCamera(CameraUpdateFactory.newLatLngZoom(santiago, 12));

        handlerGeolocation.post(runnableGeolocation);
    }

    private void regresarAMonitor() {
        Intent intent = new Intent(VitalSignsMonitorActivity.this, MonitorActivity.class);
        intent.putExtra("ID_USUARIO_LOGEADO", idUsuarioLogeado);
        intent.putExtra("TIPO_USUARIO_LOGEADO", tipoUsuarioLogeado);
        intent.putExtra("NOMBRE_USUARIO_LOGEADO", nombreUsuarioLogeado);
        startActivity(intent);
        finish();
    }

    private void performDirectCall() {
        Log.d(TAG, "Intentando llamar directamente a: " + EMERGENCY_NUMBER);

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "Permiso CALL_PHONE concedido. Iniciando llamada.");
            Intent callIntent = new Intent(Intent.ACTION_CALL);
            callIntent.setData(Uri.parse("tel:" + EMERGENCY_NUMBER));
            try {
                startActivity(callIntent);
                Toast.makeText(this, "Llamando a contacto de emergencia...", Toast.LENGTH_SHORT).show();
            } catch (SecurityException e) {
                Toast.makeText(this, "Error de seguridad. Verifica permisos o formato del número.", Toast.LENGTH_LONG).show();
                Log.e(TAG, "SecurityException al llamar: " + e.getMessage());
            } catch (Exception e) {
                Toast.makeText(this, "Error inesperado al intentar llamar: " + e.getMessage(), Toast.LENGTH_LONG).show();
                Log.e(TAG, "Error inesperado al llamar: " + e.getMessage(), e);
            }
        } else {
            Log.d(TAG, "Permiso CALL_PHONE no concedido. Solicitando permiso.");
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.CALL_PHONE},
                    REQUEST_CALL_PHONE_PERMISSION);
            Toast.makeText(this, "Permiso de llamada necesario para realizar la llamada.", Toast.LENGTH_LONG).show();
        }
    }

    private void goToEmergencyContactsActivity() {
        Intent intent = new Intent(VitalSignsMonitorActivity.this, EmergencyContactsActivity.class);
        startActivity(intent);
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CALL_PHONE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Permiso de llamada concedido. Ahora puedes intentar la llamada.", Toast.LENGTH_SHORT).show();
            } else {
                Toast.makeText(this, "Permiso de llamada denegado. No se puede realizar la llamada.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (handlerVitalSigns != null && runnableVitalSigns != null) {
            handlerVitalSigns.removeCallbacks(runnableVitalSigns);
        }
        if (handlerGeolocation != null && runnableGeolocation != null) {
            handlerGeolocation.removeCallbacks(runnableGeolocation);
        }
        // AGREGADO: Detener el handler del estado de la pulsera al pausar
        if (braceletStatusHandler != null && braceletStatusRunnable != null) {
            braceletStatusHandler.removeCallbacks(braceletStatusRunnable);
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (handlerVitalSigns != null && runnableVitalSigns != null) {
            handlerVitalSigns.post(runnableVitalSigns);
        }
        if (mMap != null && handlerGeolocation != null && runnableGeolocation != null) {
            handlerGeolocation.post(runnableGeolocation);
        }
        // AGREGADO: Reanudar el handler del estado de la pulsera al reanudar
        if (braceletStatusHandler != null && braceletStatusRunnable != null) {
            braceletStatusHandler.post(braceletStatusRunnable);
        }
        updateBraceletStatusUI();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (handlerVitalSigns != null && runnableVitalSigns != null) {
            handlerVitalSigns.removeCallbacks(runnableVitalSigns);
        }
        if (handlerGeolocation != null && runnableGeolocation != null) {
            handlerGeolocation.removeCallbacks(runnableGeolocation);
        }
        // AGREGADO: Detener el handler del estado de la pulsera al destruir
        if (braceletStatusHandler != null && braceletStatusRunnable != null) {
            braceletStatusHandler.removeCallbacks(braceletStatusRunnable);
        }
    }
}