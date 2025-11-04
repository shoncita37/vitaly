package com.example.vitaly;

import android.Manifest;
import android.content.Context;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.media.Ringtone; // Importar Ringtone
import android.media.RingtoneManager; // Importar RingtoneManager
import android.net.Uri;
import android.os.BatteryManager;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.Button;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.cardview.widget.CardView;
import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.vitaly.Controller.AbueloController;
import com.example.vitaly.Controller.AlertaController;
import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.Controller.FirebaseDataCallback;
import com.example.vitaly.models.Abuelo;
import com.example.vitaly.models.Alerta;

import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.ValueEventListener;
import com.google.firebase.functions.FirebaseFunctions;
import com.google.firebase.functions.HttpsCallableResult;
import java.util.HashMap;
import java.util.Map;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

import android.content.SharedPreferences;


import static android.content.pm.PackageManager.PERMISSION_GRANTED;

public class MonitorAbuelo extends AppCompatActivity {

    private TextView tvSaludo, tvMoodQuestion, tvMotivationalPhrase, tvBatteryLevel;
    private Button btnMoodBien, btnMoodMasOMenos, btnMoodMal;
    private Button btnSOS, btnAmbulancia, btnEstoyBien, btnCerrarSesion;

    private boolean isAlertActive = false; // Estado actual de la alerta SOS

    private AlertaController alertaController;
    private AbueloController abueloController;
    // private FirebaseFunctions mFunctions; // Se comenta si no se usa

    private String currentAbueloRut;
    private String nombreAbuelo;
    // private String abueloSecretKey; // Ya no se usa para login solo RUT

    private static final String TAG = "MonitorAbuelo";
    private static final int REQUEST_CALL_PHONE_PERMISSION = 1; // Constante para permiso de llamada
    private static final String EMERGENCY_NUMBER = "131"; // Número de emergencia (SAMU)


    private Handler phraseHandler; // Para frases motivadoras
    private Runnable phraseRunnable;
    private Random phraseRandom;
    private List<String> motivationalPhrases;
    private static final int PHRASE_UPDATE_INTERVAL_MS = 4000;

    private Handler batteryHandler; // Para nivel de batería
    private Runnable batteryRunnable;
    private Random batteryRandom;
    private static final int BATTERY_UPDATE_INTERVAL_MS = 10000;

    private Ringtone currentRingtone; // ✅ AGREGADO: Declarar la variable de miembro para el Ringtone


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_monitor_abuelo);

        initUI();
        initControllers();
        initMotivationalPhrases(); // Inicializar frases
        initBatterySimulation(); // Inicializar simulación/lectura de batería

        currentAbueloRut = getIntent().getStringExtra("RUT_ABUELO");

        String PREFS_NAME = "abuelo_prefs";
        String PREF_ABUELO_RUT = "logged_in_abuelo_rut";

        if (TextUtils.isEmpty(currentAbueloRut)) {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            currentAbueloRut = prefs.getString(PREF_ABUELO_RUT, null);
        }

        if (TextUtils.isEmpty(currentAbueloRut)) {
            Toast.makeText(this, "Error de autenticación del abuelo. Re-inicia sesión.", Toast.LENGTH_LONG).show();
            startActivity(new Intent(MonitorAbuelo.this, LoginAbueloActivity.class).addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
            return;
        }

        cargarDatosDelAbuelo();

        // Conectar los botones con sus ClickListeners
        btnSOS.setOnClickListener(v -> toggleAlertaSOS());
        btnAmbulancia.setOnClickListener(v -> llamarAmbulancia());
        btnEstoyBien.setOnClickListener(v -> sendEstoyBienCheckIn());
        btnCerrarSesion.setOnClickListener(v -> cerrarSesion());

        // Listeners para los botones de estado de ánimo
        btnMoodBien.setOnClickListener(v -> guardarEstadoAnimo("Bien"));
        btnMoodMasOMenos.setOnClickListener(v -> guardarEstadoAnimo("Más o menos"));
        btnMoodMal.setOnClickListener(v -> guardarEstadoAnimo("Mal"));

        // Verificar permisos de llamada al iniciar la actividad
        verificarPermisosLlamada();
    }

    private void initControllers() {
        alertaController = new AlertaController();
        abueloController = new AbueloController();
        // mFunctions = FirebaseFunctions.getInstance(); // Si no se usa para enviar FCM, se puede comentar
    }

    private void initUI() {
        tvSaludo = findViewById(R.id.tvSaludo);
        tvMoodQuestion = findViewById(R.id.tvMoodQuestion);
        tvMotivationalPhrase = findViewById(R.id.tvMotivationalPhrase);
        tvBatteryLevel = findViewById(R.id.tvBatteryLevel);

        btnMoodBien = findViewById(R.id.btnMoodBien);
        btnMoodMasOMenos = findViewById(R.id.btnMoodMasOMenos);
        btnMoodMal = findViewById(R.id.btnMoodMal);

        btnSOS = findViewById(R.id.btnSOS);
        btnAmbulancia = findViewById(R.id.btnAmbulancia);
        btnEstoyBien = findViewById(R.id.btnEstoyBien);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
    }

    private void initMotivationalPhrases() {
        motivationalPhrases = Arrays.asList(
                "¡Tú eres fuerte y valiente!",
                "Cada día es una nueva oportunidad.",
                "¡No estás solo, estamos contigo!",
                "Tu fortaleza inspira a todos.",
                "Hoy es un gran día para sonreír.",
                "Con calma y paso firme."
        );
        phraseRandom = new Random();
        phraseHandler = new Handler(Looper.getMainLooper());
        phraseRunnable = new Runnable() {
            int currentPhraseIndex = 0;
            @Override
            public void run() {
                tvMotivationalPhrase.setText(motivationalPhrases.get(currentPhraseIndex));
                currentPhraseIndex = (currentPhraseIndex + 1) % motivationalPhrases.size();
                phraseHandler.postDelayed(this, PHRASE_UPDATE_INTERVAL_MS);
            }
        };
    }

    private void initBatterySimulation() {
        batteryRandom = new Random();
        batteryHandler = new Handler(Looper.getMainLooper());
        batteryRunnable = new Runnable() {
            @Override
            public void run() {
                updateBatteryLevel();
                batteryHandler.postDelayed(this, BATTERY_UPDATE_INTERVAL_MS);
            }
        };
    }

    private void updateBatteryLevel() {
        BatteryManager bm = (BatteryManager) getSystemService(Context.BATTERY_SERVICE);
        if (bm != null && Build.VERSION.SDK_INT >= Build.VERSION_CODES.LOLLIPOP) {
            int batteryLevel = bm.getIntProperty(BatteryManager.BATTERY_PROPERTY_CAPACITY);
            tvBatteryLevel.setText("Batería: " + batteryLevel + "%");
        } else {
            int simulatedLevel = 50 + batteryRandom.nextInt(50);
            tvBatteryLevel.setText("Batería: " + simulatedLevel + "% (Simulado)");
        }
    }


    private void cargarDatosDelAbuelo() {
        abueloController.obtenerAbuelo(currentAbueloRut, new FirebaseDataCallback<Abuelo>() {
            @Override
            public void onDataReceived(Abuelo abuelo) {
                if (abuelo != null) {
                    nombreAbuelo = abuelo.getNombre();
                    tvSaludo.setText("¡Hola, " + nombreAbuelo + "!");
                    Toast.makeText(MonitorAbuelo.this, "Monitoreando a " + nombreAbuelo, Toast.LENGTH_SHORT).show();
                    if (abuelo.getEstadoAnimoActual() != null && !abuelo.getEstadoAnimoActual().isEmpty()) {
                        btnEstoyBien.setText(abuelo.getEstadoAnimoActual());
                    }
                } else {
                    Toast.makeText(MonitorAbuelo.this, "Error: Abuelo no encontrado.", Toast.LENGTH_LONG).show();
                    finish();
                }
            }
            @Override
            public void onFailure(String errorMessage) {
                Toast.makeText(MonitorAbuelo.this, "Error al cargar datos: " + errorMessage, Toast.LENGTH_LONG).show();
                finish();
            }
        });
    }

    private void guardarEstadoAnimo(String estado) {
        if (currentAbueloRut == null) {
            Toast.makeText(this, "No se puede guardar el estado de ánimo, abuelo no identificado.", Toast.LENGTH_SHORT).show();
            return;
        }

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.getDefault());
        String fechaHora = sdf.format(new Date());

        Map<String, Object> estadoAnimoData = new HashMap<>();
        estadoAnimoData.put("estado", estado);
        estadoAnimoData.put("fechaHora", fechaHora);
        estadoAnimoData.put("registradoPor", nombreAbuelo);

        abueloController.getAbueloRef(currentAbueloRut)
                .child("historialEstadoAnimo")
                .child(String.valueOf(System.currentTimeMillis()))
                .setValue(estadoAnimoData)
                .addOnSuccessListener(aVoid -> {
                    Toast.makeText(MonitorAbuelo.this, "Estado de ánimo guardado: " + estado, Toast.LENGTH_SHORT).show();
                    btnEstoyBien.setText(estado);
                })
                .addOnFailureListener(e -> Toast.makeText(MonitorAbuelo.this, "Error al guardar estado de ánimo: " + e.getMessage(), Toast.LENGTH_LONG).show());

        abueloController.actualizarEstadoAnimoActual(currentAbueloRut, estado, new FirebaseCallback() {
            @Override
            public void onSuccess() {
                Log.d(TAG, "Estado de ánimo actual actualizado en el perfil del abuelo.");
            }

            @Override
            public void onFailure(String errorMessage) {
                Log.e(TAG, "Fallo al actualizar estado de ánimo actual: " + errorMessage);
            }
        });
        switch (estado) {
            case "Bien":
                Toast.makeText(this, "¡Qué bueno que te encuentres bien hoy!", Toast.LENGTH_LONG).show();
                break;
            case "Más o menos":
                Toast.makeText(this, "A veces los días son así, estamos aquí para ayudarte a sentirte mejor.", Toast.LENGTH_LONG).show();
                break;
            case "Mal":
                Toast.makeText(this, "¿Qué podemos hacer por ti hoy? Por favor, presiona SOS si necesitas ayuda urgente.", Toast.LENGTH_LONG).show();
                break;
        }
    }

    // Maneja el toggle (activar/desactivar) de la alerta SOS simulada
    private void toggleAlertaSOS() {
        if (currentAbueloRut == null) {
            Toast.makeText(this, "No se puede enviar alerta, no se identificó al abuelo.", Toast.LENGTH_SHORT).show();
            return;
        }

        // Si la alerta está activa, la desactivamos
        if (isAlertActive) {
            Log.d(TAG, "Desactivando alerta SOS simulada...");
            Toast.makeText(this, "Alerta SOS desactivada.", Toast.LENGTH_SHORT).show();
            isAlertActive = false;
            // Detener el sonido si se está reproduciendo
            if (currentRingtone != null && currentRingtone.isPlaying()) {
                currentRingtone.stop();
                Log.d(TAG, "Ringtone SOS detenido.");
            }
            // Desactivar la bandera en la base de datos
            abueloController.getAbueloRef(currentAbueloRut).child("simulacionAlertaSOSActiva").setValue(false)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Bandera simulacionAlertaSOSActiva desactivada en DB."))
                    .addOnFailureListener(e -> Log.e(TAG, "Fallo al desactivar bandera de simulación SOS: " + e.getMessage()));
        } else { // Si la alerta está inactiva, la activamos
            Log.d(TAG, "Simulando alerta SOS localmente y enviando a DB...");
            Toast.makeText(this, "¡Alerta SOS simulada! (Enviando señal a la familia)", Toast.LENGTH_SHORT).show();
            isAlertActive = true;

            // 1. Reproducir sonido localmente en el dispositivo del abuelo
            Uri notificationSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM);
            currentRingtone = RingtoneManager.getRingtone(getApplicationContext(), notificationSoundUri);
            if (currentRingtone != null) {
                currentRingtone.play();
                Log.d(TAG, "Ringtone SOS iniciado.");
            }

            // 2. Activar una bandera en la base de datos para que el MonitorActivity del Familiar/Cuidador la detecte
            abueloController.getAbueloRef(currentAbueloRut).child("simulacionAlertaSOSActiva").setValue(true)
                    .addOnSuccessListener(aVoid -> Log.d(TAG, "Bandera simulacionAlertaSOSActiva activada en DB."))
                    .addOnFailureListener(e -> Log.e(TAG, "Fallo al activar bandera de simulación SOS: " + e.getMessage()));

            new Handler(Looper.getMainLooper()).postDelayed(() -> {
                if (isAlertActive) { // Solo desactivar si sigue activa
                    abueloController.getAbueloRef(currentAbueloRut).child("simulacionAlertaSOSActiva").setValue(false)
                            .addOnSuccessListener(aVoid -> Log.d(TAG, "Bandera simulacionAlertaSOSActiva (temporizador) desactivada en DB."))
                            .addOnFailureListener(e -> Log.e(TAG, "Fallo al desactivar bandera de simulación SOS (temporizador): " + e.getMessage()));
                    isAlertActive = false;
                    actualizarBotonSOS();
                    if (currentRingtone != null && currentRingtone.isPlaying()) {
                        currentRingtone.stop();
                        Log.d(TAG, "Ringtone SOS detenido por temporizador.");
                    }
                    Toast.makeText(MonitorAbuelo.this, "Alerta SOS simulada terminada por temporizador.", Toast.LENGTH_SHORT).show();
                }
            }, 30000); // Se desactiva automáticamente después de 30 segundos
        }
        actualizarBotonSOS();
    }

    private void actualizarBotonSOS() {
        btnSOS.setText(isAlertActive ? "ALERTA ACTIVA" : "S.O.S");
        btnSOS.setBackgroundColor(ContextCompat.getColor(this, isAlertActive ? R.color.red_alert : R.color.blue_normal));
    }

    private void sendEstoyBienCheckIn() {
        if (currentAbueloRut == null) {
            Toast.makeText(this, "No se puede enviar check-in, no se identificó al abuelo.", Toast.LENGTH_SHORT).show();
            return;
        }

        String tipoAlerta = "ESTOY_BIEN_SIMULADO";
        String mensajeAlerta = (nombreAbuelo != null ? nombreAbuelo : "El abuelo") + " ha enviado un mensaje de que está bien.";
        String alertaId = currentAbueloRut + "_CHECKIN_SIM_" + System.currentTimeMillis();
        Alerta nuevaAlerta = new Alerta(alertaId, currentAbueloRut, tipoAlerta, System.currentTimeMillis(), mensajeAlerta, false);

        alertaController.registrarAlerta(nuevaAlerta, new FirebaseCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(MonitorAbuelo.this, "Confirmación 'Estoy Bien' enviada (Simulada).", Toast.LENGTH_LONG).show();
                abueloController.getAbueloRef(currentAbueloRut).child("simulacionEstoyBienActiva").setValue(true)
                        .addOnSuccessListener(aVoid -> Log.d(TAG, "Bandera simulacionEstoyBienActiva activada en DB."))
                        .addOnFailureListener(e -> Log.e(TAG, "Fallo al activar bandera de simulación Estoy Bien: " + e.getMessage()));
            }
            @Override
            public void onFailure(String errorMessage) {
                Toast.makeText(MonitorAbuelo.this, "Error al enviar confirmación (Simulada): " + errorMessage, Toast.LENGTH_LONG).show();
            }
        });
    }

    private void llamarAmbulancia() {
        Log.d(TAG, "Intentando llamar a emergencia: " + EMERGENCY_NUMBER);
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) == PackageManager.PERMISSION_GRANTED) {
            Log.d(TAG, "Permiso CALL_PHONE concedido. Iniciando llamada.");
            Intent callIntent = new Intent(Intent.ACTION_CALL);
            callIntent.setData(Uri.parse("tel:" + EMERGENCY_NUMBER));
            try {
                startActivity(callIntent);
                Toast.makeText(this, "Llamando a emergencia (" + EMERGENCY_NUMBER + ")...", Toast.LENGTH_SHORT).show();
            } catch (SecurityException e) {
                Toast.makeText(this, "Error de seguridad al intentar llamar. Verifica permisos o formato del número.", Toast.LENGTH_LONG).show();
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
            Toast.makeText(this, "Permiso de llamada necesario para realizar la emergencia.", Toast.LENGTH_LONG).show();
        }
    }

    private void verificarPermisosLlamada() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.CALL_PHONE) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, new String[]{Manifest.permission.CALL_PHONE}, REQUEST_CALL_PHONE_PERMISSION);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_CALL_PHONE_PERMISSION) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Log.d(TAG, "Permiso CALL_PHONE concedido por el usuario.");
                Toast.makeText(this, "Permiso de llamada concedido. Intentando llamar...", Toast.LENGTH_SHORT).show();
                llamarAmbulancia();
            } else {
                Log.w(TAG, "Permiso CALL_PHONE denegado por el usuario.");
                Toast.makeText(this, "Permiso de llamada denegado. No se puede realizar la llamada de emergencia.", Toast.LENGTH_LONG).show();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (phraseHandler != null && phraseRunnable != null) {
            phraseHandler.post(phraseRunnable);
        }
        if (batteryHandler != null && batteryRunnable != null) {
            batteryHandler.post(batteryRunnable);
        }
        // Actualizar el estado del botón SOS al reanudar, para que refleje el estado real de la DB
        if (!TextUtils.isEmpty(currentAbueloRut)) {
            abueloController.getAbueloRef(currentAbueloRut).child("simulacionAlertaSOSActiva").addListenerForSingleValueEvent(new ValueEventListener() {
                @Override
                public void onDataChange(@NonNull DataSnapshot snapshot) {
                    Boolean isActive = snapshot.getValue(Boolean.class);
                    isAlertActive = (isActive != null && isActive);
                    actualizarBotonSOS();
                }

                @Override
                public void onCancelled(@NonNull DatabaseError error) {
                    Log.e(TAG, "Error al leer estado de alerta SOS al reanudar: " + error.getMessage());
                    isAlertActive = false;
                    actualizarBotonSOS();
                }
            });
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        if (phraseHandler != null && phraseRunnable != null) {
            phraseHandler.removeCallbacks(phraseRunnable);
        }
        if (batteryHandler != null && batteryRunnable != null) {
            batteryHandler.removeCallbacks(batteryRunnable);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        if (phraseHandler != null && phraseRunnable != null) {
            phraseHandler.removeCallbacks(phraseRunnable);
        }
        if (batteryHandler != null && batteryRunnable != null) {
            batteryHandler.removeCallbacks(batteryRunnable);
        }
        // Asegurarse de detener el Ringtone si la actividad se destruye
        if (currentRingtone != null && currentRingtone.isPlaying()) {
            currentRingtone.stop();
        }
    }

    private void cerrarSesion() {
        FirebaseAuth.getInstance().signOut();
        String PREFS_NAME = "abuelo_prefs";
        String PREF_ABUELO_RUT = "logged_in_abuelo_rut";
        String PREF_ABUELO_SECRET_KEY = "logged_in_abuelo_secret_key";

        SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
        editor.remove(PREF_ABUELO_RUT);
        editor.remove(PREF_ABUELO_SECRET_KEY);
        editor.apply();

        startActivity(new Intent(MonitorAbuelo.this, LoginActivity.class)
                .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
        finish();
    }
}