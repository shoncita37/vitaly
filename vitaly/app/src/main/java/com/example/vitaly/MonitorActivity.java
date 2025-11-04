package com.example.vitaly;

import android.content.Context; // ✅ Importar Context
import android.content.Intent;
import android.content.SharedPreferences; // ✅ Importar SharedPreferences
import android.media.Ringtone; // ✅ Importar Ringtone
import android.media.RingtoneManager; // ✅ Importar RingtoneManager
import android.net.Uri; // ✅ Importar Uri
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import com.bumptech.glide.Glide;
import com.example.vitaly.Controller.AbueloController;
import com.example.vitaly.Controller.ArduinoController;
import com.example.vitaly.Controller.CuidadorController;
import com.example.vitaly.Controller.FamiliarController;
import com.example.vitaly.Controller.FirebaseDataCallback;
import com.example.vitaly.models.Abuelo;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.database.DataSnapshot; // ✅ Importar DataSnapshot
import com.google.firebase.database.DatabaseError; // ✅ Importar DatabaseError
import com.google.firebase.database.DatabaseReference; // ✅ Importar DatabaseReference
import com.google.firebase.database.FirebaseDatabase; // ✅ Importar FirebaseDatabase
import com.google.firebase.database.ValueEventListener; // ✅ Importar ValueEventListener
import java.util.ArrayList;
import java.util.List;
import java.util.Locale; // ✅ Importar Locale (para String.format)


public class MonitorActivity extends AppCompatActivity {

    private TextView tvNombreAbuelo, tvEdadAbuelo, tvEnfermedadesAbuelo, tvSensorTemperatura, tvSensorOxigeno, tvSensorRuido, tvSensorCaidas;
    private ImageView ivFotoAbuelo;
    private Button btnAgregarAbuelo, btnCerrarSesion, btnEditarAbuelo,btnVerHistorial, btnVerSignosVitales;
    private Spinner spinnerAbuelos;

    private AbueloController abueloController;
    private FamiliarController familiarController;
    private CuidadorController cuidadorController;
    private ArduinoController arduinoController;
    private FirebaseAuth auth;

    private String idUsuarioLogeado;
    private String tipoUsuarioLogeado;
    private String nombreUsuarioLogeado; // ✅ Nuevo: Para guardar el nombre del usuario logeado
    private Abuelo abueloSeleccionado;

    private ArrayAdapter<Abuelo> spinnerAdapter;

    // ✅ Constantes para SharedPreferences (las mismas que en LoginActivity y MyFirebaseMessagingService)
    private static final String PREFS_NAME = "user_prefs";
    private static final String PREF_USER_ID = "logged_in_user_id";
    private static final String PREF_USER_TYPE = "logged_in_user_type";
    private static final String PREF_USER_NAME = "logged_in_user_name";

    // ✅ Variables para escuchar simulaciones SOS/Estoy Bien
    private ValueEventListener simulacionSOSListener;
    private ValueEventListener simulacionEstoyBienListener;
    private DatabaseReference simulacionSOSRef;
    private DatabaseReference simulacionEstoyBienRef;


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_monitor);

        initUI();
        initControllers();

        // ✅ Lógica de recuperación de ID, Tipo y NOMBRE de Usuario
        idUsuarioLogeado = getIntent().getStringExtra("ID_USUARIO_LOGEADO");
        tipoUsuarioLogeado = getIntent().getStringExtra("TIPO_USUARIO_LOGEADO");
        nombreUsuarioLogeado = getIntent().getStringExtra("NOMBRE_USUARIO_LOGEADO");

        // Si los datos no vienen del Intent (ej. al volver de otra actividad o si la app se lanzó por una notificación)
        if (TextUtils.isEmpty(idUsuarioLogeado) || TextUtils.isEmpty(tipoUsuarioLogeado) || TextUtils.isEmpty(nombreUsuarioLogeado)) {
            SharedPreferences prefs = getSharedPreferences(PREFS_NAME, MODE_PRIVATE);
            idUsuarioLogeado = prefs.getString(PREF_USER_ID, null);
            tipoUsuarioLogeado = prefs.getString(PREF_USER_TYPE, null);
            nombreUsuarioLogeado = prefs.getString(PREF_USER_NAME, null);
        }

        // Si aún así los datos son nulos, mostrar error y terminar
        if (TextUtils.isEmpty(idUsuarioLogeado) || TextUtils.isEmpty(tipoUsuarioLogeado)) {
            Toast.makeText(this, "Error de autenticación. Por favor, inicia sesión de nuevo.", Toast.LENGTH_LONG).show();
            finish();
            return;
        }

        configurarSpinner();
        cargarAbuelosAsignados();
        configurarBotones();
    }

    private void initControllers() {
        abueloController = new AbueloController();
        familiarController = new FamiliarController();
        cuidadorController = new CuidadorController();
        arduinoController = new ArduinoController();
        auth = FirebaseAuth.getInstance();
    }

    private void initUI() {
        tvNombreAbuelo = findViewById(R.id.tvNombreAbuelo);
        tvEdadAbuelo = findViewById(R.id.tvEdadAbuelo);
        tvEnfermedadesAbuelo = findViewById(R.id.tvEnfermedadesAbuelo);
        ivFotoAbuelo = findViewById(R.id.ivFotoAbuelo);
        spinnerAbuelos = findViewById(R.id.spinnerAbuelos);
        btnAgregarAbuelo = findViewById(R.id.btnAgregarAbuelo);
        btnEditarAbuelo = findViewById(R.id.btnEditarAbuelo);
        btnCerrarSesion = findViewById(R.id.btnCerrarSesion);
        tvSensorTemperatura = findViewById(R.id.tvSensorTemperatura);
        tvSensorOxigeno = findViewById(R.id.tvSensorOxigeno);
        tvSensorRuido = findViewById(R.id.tvSensorRuido);
        tvSensorCaidas = findViewById(R.id.tvSensorCaidas);

        btnVerHistorial = findViewById(R.id.btnVerHistorial);
        btnVerSignosVitales = findViewById(R.id.btnVerSignosVitales);
    }

    private void configurarSpinner() {
        spinnerAdapter = new ArrayAdapter<Abuelo>(this, android.R.layout.simple_spinner_item, new ArrayList<>()) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull android.view.ViewGroup parent) {
                TextView textView = (TextView) super.getView(position, convertView, parent);
                Abuelo abuelo = getItem(position);
                if(abuelo != null){
                    textView.setText(abuelo.getNombre() + " " + abuelo.getApellido());
                }
                return textView;
            }

            @Override
            public View getDropDownView(int position, View convertView, @NonNull android.view.ViewGroup parent) {
                TextView textView = (TextView) super.getDropDownView(position, convertView, parent);
                Abuelo abuelo = getItem(position);
                if(abuelo != null){
                    textView.setText(abuelo.getNombre() + " " + abuelo.getApellido());
                }
                return textView;
            }
        };
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAbuelos.setAdapter(spinnerAdapter);

        spinnerAbuelos.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (abueloSeleccionado != null) {
                    abueloController.detenerEscuchaDeCambios();
                    arduinoController.stopSimulation(abueloSeleccionado.getRut());
                    // ✅ Detener escucha de simulaciones anteriores
                    detenerEscuchaSimulaciones();
                }
                abueloSeleccionado = (Abuelo) parent.getItemAtPosition(position);
                if (abueloSeleccionado != null) {
                    iniciarMonitoreo(abueloSeleccionado.getRut());
                    // ✅ Iniciar escucha de simulaciones para el nuevo abuelo
                    iniciarEscuchaSimulaciones(abueloSeleccionado.getRut());
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                limpiarVista();
                // ✅ Detener escucha de simulaciones
                detenerEscuchaSimulaciones();
            }
        });
    }

    // ✅ NUEVO MÉTODO: Iniciar escucha de simulaciones para un abuelo
    private void iniciarEscuchaSimulaciones(String rutAbuelo) {
        // Escuchar bandera de SOS
        simulacionSOSRef = FirebaseDatabase.getInstance().getReference("abuelos").child(rutAbuelo).child("simulacionAlertaSOSActiva");
        simulacionSOSListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean isActive = snapshot.getValue(Boolean.class);
                if (isActive != null && isActive) {
                    reproducirAlertaSOSSimulada(abueloSeleccionado.getNombre());
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("MonitorActivity", "Error escuchando simulación SOS: " + error.getMessage());
            }
        };
        simulacionSOSRef.addValueEventListener(simulacionSOSListener);

        // Escuchar bandera de Estoy Bien
        simulacionEstoyBienRef = FirebaseDatabase.getInstance().getReference("abuelos").child(rutAbuelo).child("simulacionEstoyBienActiva");
        simulacionEstoyBienListener = new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot snapshot) {
                Boolean isActive = snapshot.getValue(Boolean.class);
                if (isActive != null && isActive) {
                    mostrarMensajeEstoyBienSimulado(abueloSeleccionado.getNombre());
                    // Desactivar la bandera después de mostrar el mensaje
                    simulacionEstoyBienRef.setValue(false);
                }
            }
            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e("MonitorActivity", "Error escuchando simulación Estoy Bien: " + error.getMessage());
            }
        };
        simulacionEstoyBienRef.addValueEventListener(simulacionEstoyBienListener);
    }

    // ✅ NUEVO MÉTODO: Detener escucha de simulaciones
    private void detenerEscuchaSimulaciones() {
        if (simulacionSOSRef != null && simulacionSOSListener != null) {
            simulacionSOSRef.removeEventListener(simulacionSOSListener);
        }
        if (simulacionEstoyBienRef != null && simulacionEstoyBienListener != null) {
            simulacionEstoyBienRef.removeEventListener(simulacionEstoyBienListener);
        }
    }

    // ✅ NUEVO MÉTODO: Reproducir sonido de alerta SOS simulada
    private void reproducirAlertaSOSSimulada(String nombreAbuelo) {
        Uri notificationSoundUri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM); // Sonido de alarma más fuerte
        Ringtone r = RingtoneManager.getRingtone(getApplicationContext(), notificationSoundUri);
        if (r != null) {
            r.play();
        }
        Toast.makeText(this, "¡Alerta SOS de " + nombreAbuelo + "!", Toast.LENGTH_LONG).show();
    }

    // ✅ NUEVO MÉTODO: Mostrar mensaje Estoy Bien simulado
    private void mostrarMensajeEstoyBienSimulado(String nombreAbuelo) {
        Toast.makeText(this, nombreAbuelo + " ha enviado un mensaje de que está bien.", Toast.LENGTH_LONG).show();
    }


    private void configurarBotones() {
        btnCerrarSesion.setOnClickListener(v -> {
            auth.signOut();
            abueloController.detenerEscuchaDeCambios();
            // ✅ Detener escucha de simulaciones al cerrar sesión
            detenerEscuchaSimulaciones();

            SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
            editor.remove(PREF_USER_ID);
            editor.remove(PREF_USER_TYPE);
            editor.remove(PREF_USER_NAME);
            editor.apply();

            startActivity(new Intent(MonitorActivity.this, LoginActivity.class)
                    .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
            finish();
        });

        if ("familiar".equals(tipoUsuarioLogeado)) {
            btnAgregarAbuelo.setVisibility(View.VISIBLE);
            btnEditarAbuelo.setVisibility(View.VISIBLE);
            btnVerHistorial.setVisibility(View.VISIBLE);
            btnVerSignosVitales.setVisibility(View.VISIBLE);

            btnAgregarAbuelo.setOnClickListener(v -> {
                Intent intent = new Intent(MonitorActivity.this, AgregarAbueloActivity.class);
                intent.putExtra("ID_USUARIO_LOGEADO", idUsuarioLogeado);
                intent.putExtra("TIPO_USUARIO_LOGEADO", tipoUsuarioLogeado);
                intent.putExtra("NOMBRE_USUARIO_LOGEADO", nombreUsuarioLogeado);
                startActivity(intent);
            });
            btnEditarAbuelo.setOnClickListener(v -> startActivity(new Intent(this, EditarAbueloActivity.class)
                    .putExtra("ID_USUARIO_LOGEADO", idUsuarioLogeado)
                    .putExtra("TIPO_USUARIO_LOGEADO", tipoUsuarioLogeado)));
            btnVerHistorial.setOnClickListener(v -> {
                if (abueloSeleccionado != null) {
                    Intent intent = new Intent(MonitorActivity.this, HistoryActivity.class);
                    intent.putExtra("ID_USUARIO_LOGEADO", idUsuarioLogeado);
                    intent.putExtra("TIPO_USUARIO_LOGEADO", tipoUsuarioLogeado);
                    intent.putExtra("RUT_ABUELO", abueloSeleccionado.getRut());
                    startActivity(intent);
                } else {
                    Toast.makeText(MonitorActivity.this, "Selecciona un abuelo para ver el historial.", Toast.LENGTH_SHORT).show();
                }
            });
            btnVerSignosVitales.setOnClickListener(v -> {
                startActivity(new Intent(MonitorActivity.this, VitalSignsMonitorActivity.class));
            });

        } else if ("cuidador".equals(tipoUsuarioLogeado)) {
            btnAgregarAbuelo.setVisibility(View.VISIBLE);
            btnEditarAbuelo.setVisibility(View.VISIBLE);
            btnVerHistorial.setVisibility(View.VISIBLE);
            btnVerSignosVitales.setVisibility(View.VISIBLE);

            btnAgregarAbuelo.setOnClickListener(v -> {
                Intent intent = new Intent(MonitorActivity.this, AgregarAbueloActivity.class);
                intent.putExtra("ID_USUARIO_LOGEADO", idUsuarioLogeado);
                intent.putExtra("TIPO_USUARIO_LOGEADO", tipoUsuarioLogeado);
                startActivity(intent);
            });
            btnEditarAbuelo.setOnClickListener(v -> startActivity(new Intent(this, EditarAbueloActivity.class)
                    .putExtra("ID_USUARIO_LOGEADO", idUsuarioLogeado)
                    .putExtra("TIPO_USUARIO_LOGEADO", tipoUsuarioLogeado)));
            btnVerHistorial.setOnClickListener(v -> {
                if (abueloSeleccionado != null) {
                    Intent intent = new Intent(MonitorActivity.this, HistoryActivity.class);
                    intent.putExtra("ID_USUARIO_LOGEADO", idUsuarioLogeado);
                    intent.putExtra("TIPO_USUARIO_LOGEADO", tipoUsuarioLogeado);
                    intent.putExtra("RUT_ABUELO", abueloSeleccionado.getRut());
                    startActivity(intent);
                } else {
                    Toast.makeText(MonitorActivity.this, "Selecciona un abuelo para ver el historial.", Toast.LENGTH_SHORT).show();
                }
            });
            btnVerSignosVitales.setOnClickListener(v -> {
                startActivity(new Intent(MonitorActivity.this, VitalSignsMonitorActivity.class));
            });

        } else { // Otros roles
            btnAgregarAbuelo.setVisibility(View.GONE);
            btnEditarAbuelo.setVisibility(View.GONE);
            btnVerHistorial.setVisibility(View.GONE);
            btnVerSignosVitales.setVisibility(View.GONE);
        }
    }

    private void cargarAbuelosAsignados() {
        if ("familiar".equals(tipoUsuarioLogeado)) {
            familiarController.obtenerAbuelosDelFamiliar(idUsuarioLogeado, new FirebaseDataCallback<List<Abuelo>>() {
                @Override
                public void onDataReceived(List<Abuelo> abuelos) {
                    actualizarSpinner(abuelos);
                }

                @Override
                public void onFailure(String errorMessage) {
                    Toast.makeText(MonitorActivity.this, "Error al cargar abuelos (familiar): " + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        } else if ("cuidador".equals(tipoUsuarioLogeado)) {
            cuidadorController.obtenerAbuelosDelCuidador(idUsuarioLogeado, new FirebaseDataCallback<List<Abuelo>>() {
                @Override
                public void onDataReceived(List<Abuelo> abuelos) {
                    actualizarSpinner(abuelos);
                }

                @Override
                public void onFailure(String errorMessage) {
                    Toast.makeText(MonitorActivity.this, "Error al cargar abuelos (cuidador): " + errorMessage, Toast.LENGTH_LONG).show();
                }
            });
        }
    }

    private void actualizarSpinner(List<Abuelo> abuelos) {
        spinnerAdapter.clear();
        if (abuelos != null && !abuelos.isEmpty()) {
            spinnerAdapter.addAll(abuelos);
            spinnerAbuelos.setSelection(0);
        } else {
            Toast.makeText(MonitorActivity.this, "No tienes abuelos asignados.", Toast.LENGTH_LONG).show();
            limpiarVista();
        }
    }

    private void iniciarMonitoreo(String rutAbuelo) {
        arduinoController.startSimulation(rutAbuelo);
        abueloController.escucharCambiosAbuelo(rutAbuelo, new FirebaseDataCallback<Abuelo>() {
            @Override
            public void onDataReceived(Abuelo abuelo) {
                if (abuelo != null) {
                    actualizarUI(abuelo);
                } else {
                    Toast.makeText(MonitorActivity.this, "Datos del abuelo no disponibles.", Toast.LENGTH_SHORT).show();
                    limpiarVista();
                }
            }
            @Override
            public void onFailure(String errorMessage) {
                Toast.makeText(MonitorActivity.this, "Error en monitoreo de abuelo: " + errorMessage, Toast.LENGTH_SHORT).show();
                limpiarVista();
            }
        });
    }

    private void actualizarUI(Abuelo abuelo) {
        tvNombreAbuelo.setText(abuelo.getNombre() + " " + abuelo.getApellido());
        tvEdadAbuelo.setText("Edad: " + (abuelo.getEdad() != null ? abuelo.getEdad() : "--"));
        tvEnfermedadesAbuelo.setText("Enfermedades: " + (abuelo.getEnfermedades() != null && !abuelo.getEnfermedades().isEmpty() ? abuelo.getEnfermedades() : "--"));

        Glide.with(this)
                .load(abuelo.getFotoUrl())
                .placeholder(R.drawable.abuelo1)
                .error(R.drawable.abuelo1)
                .into(ivFotoAbuelo);

        tvSensorTemperatura.setText(String.format(Locale.getDefault(), "%.1f °C", abuelo.getTemperatura() != null ? abuelo.getTemperatura() : 0.0));
        tvSensorOxigeno.setText(String.format(Locale.getDefault(), "%.1f %%", abuelo.getOxigeno() != null ? abuelo.getOxigeno() : 0.0));
        tvSensorRuido.setText(String.format(Locale.getDefault(), "%.1f dB", abuelo.getRuido() != null ? abuelo.getRuido() : 0.0));
        tvSensorCaidas.setText("Caídas: " + (abuelo.getCaidas() != null && abuelo.getCaidas() ? "¡Caída detectada!" : "Normal"));
    }

    private void limpiarVista() {
        tvNombreAbuelo.setText("Selecciona un abuelo");
        tvEdadAbuelo.setText("Edad: --");
        tvEnfermedadesAbuelo.setText("Enfermedades: --");
        ivFotoAbuelo.setImageResource(R.drawable.abuelo1);
        tvSensorTemperatura.setText("Temperatura: --");
        tvSensorOxigeno.setText("Oxígeno: --");
        tvSensorRuido.setText("Ruido: --");
        tvSensorCaidas.setText("Caídas: --");
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        abueloController.detenerEscuchaDeCambios();
        // ✅ Detener escucha de simulaciones
        detenerEscuchaSimulaciones();
        if (abueloSeleccionado != null) {
            arduinoController.stopSimulation(abueloSeleccionado.getRut());
        }
    }
}