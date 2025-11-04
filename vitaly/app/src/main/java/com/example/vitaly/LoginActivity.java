package com.example.vitaly;

import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import com.example.vitaly.Controller.AbueloController; // Importar AbueloController
import com.example.vitaly.Controller.CuidadorController;
import com.example.vitaly.Controller.FamiliarController;
import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.Controller.FirebaseDataCallback;
import com.example.vitaly.models.Abuelo; // Importar Abuelo
import com.example.vitaly.models.Familiar;
import com.example.vitaly.models.Cuidador;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;
// import com.google.firebase.messaging.FirebaseMessaging; // ✅ ELIMINADA: Ya no se usa para obtener el token aquí

import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicInteger;

public class LoginActivity extends AppCompatActivity {

    private EditText editTextCorreo, editTextContrasena;
    private Button btnIniciarSesion;
    private TextView tvRegistrarse, tvRecuperarContrasena, tvLoginComoAbuelo;
    private ProgressBar progressBar;

    private FirebaseAuth mAuth;
    private FamiliarController familiarController;
    private CuidadorController cuidadorController;
    private DatabaseReference mDatabase;

    private static final String TAG = "LoginActivity";
    private static final String PREFS_NAME = "user_prefs";
    private static final String PREF_USER_ID = "logged_in_user_id";
    private static final String PREF_USER_TYPE = "logged_in_user_type";
    private static final String PREF_USER_NAME = "logged_in_user_name";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_login);

        initUI();

        mAuth = FirebaseAuth.getInstance();
        familiarController = new FamiliarController();
        cuidadorController = new CuidadorController();
        mDatabase = FirebaseDatabase.getInstance().getReference();

        btnIniciarSesion.setOnClickListener(v -> iniciarSesion());

        if (tvRegistrarse != null) {
            tvRegistrarse.setOnClickListener(v -> navigateToActivity(RegistroSeleccionActivity.class));
        }
        if (tvRecuperarContrasena != null) {
            tvRecuperarContrasena.setOnClickListener(v -> navigateToActivity(RecuperarContrasenaActivity.class));
        }
        if (tvLoginComoAbuelo != null) {
            tvLoginComoAbuelo.setOnClickListener(v -> navigateToActivity(LoginAbueloActivity.class));
        }
    }

    private void initUI(){
        editTextCorreo = findViewById(R.id.editTextLoginCorreo);
        editTextContrasena = findViewById(R.id.editTextLoginContrasena);
        btnIniciarSesion = findViewById(R.id.btnIniciarSesion);
        tvRegistrarse = findViewById(R.id.tvRegistrarse);
        tvRecuperarContrasena = findViewById(R.id.tvRecuperarContrasena);
        tvLoginComoAbuelo = findViewById(R.id.tvLoginComoAbuelo);
        progressBar = findViewById(R.id.progressBar);
    }

    private void iniciarSesion() {
        final String correo = editTextCorreo.getText().toString().trim();
        String contrasena = editTextContrasena.getText().toString().trim();

        if (TextUtils.isEmpty(correo)) {
            Toast.makeText(this, "Ingresa tu correo electrónico.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            Toast.makeText(this, "Ingresa un correo electrónico válido.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (TextUtils.isEmpty(contrasena)) {
            Toast.makeText(this, "Ingresa tu contraseña.", Toast.LENGTH_SHORT).show();
            return;
        }

        setLoading(true);

        mAuth.signInWithEmailAndPassword(correo, contrasena)
                .addOnCompleteListener(this, task -> {
                    if (task.isSuccessful()) {
                        FirebaseUser user = mAuth.getCurrentUser();
                        if (user != null) {
                            determinarRolYRedirigir(correo);
                        } else {
                            Toast.makeText(LoginActivity.this, "Error: Usuario nulo después del inicio de sesión.", Toast.LENGTH_SHORT).show();
                            setLoading(false);
                        }
                    } else {
                        Log.w(TAG, "signInWithEmail:failure", task.getException());
                        Toast.makeText(LoginActivity.this, "Autenticación fallida: " + task.getException().getMessage(),
                                Toast.LENGTH_LONG).show();
                        setLoading(false);
                    }
                });
    }

    private void determinarRolYRedirigir(final String correoUsuario) {
        final AtomicBoolean roleFound = new AtomicBoolean(false);
        final AtomicInteger searchesFinished = new AtomicInteger(0);
        final int TOTAL_SEARCHES = 4; // Abuelo, Administrador, Familiar, Cuidador

        // --- Búsqueda de Abuelo ---
        mDatabase.child("abuelos").orderByChild("correo").equalTo(correoUsuario)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists() && roleFound.compareAndSet(false, true)) {
                            for (DataSnapshot abueloSnapshot : snapshot.getChildren()) {
                                Abuelo abuelo = abueloSnapshot.getValue(Abuelo.class);
                                if (abuelo != null && abuelo.getRut() != null && abuelo.getNombre() != null) {
                                    // Para abuelos, vamos a MonitorAbueloActivity
                                    guardarPrefsYRedirigir(abuelo.getRut(), "abuelo", abuelo.getNombre()); // No hay FCM token aquí.
                                    return;
                                }
                            }
                        }
                        checkIfAllSearchesFinished(searchesFinished, TOTAL_SEARCHES, roleFound);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e(TAG, "Error al buscar abuelo: " + error.getMessage());
                        checkIfAllSearchesFinished(searchesFinished, TOTAL_SEARCHES, roleFound);
                    }
                });

        // --- Búsqueda de Administrador ---
        mDatabase.child("administradores").orderByChild("correo").equalTo(correoUsuario)
                .addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        if (snapshot.exists() && roleFound.compareAndSet(false, true)) {
                            for (DataSnapshot adminSnapshot : snapshot.getChildren()) {
                                String idAdmin = adminSnapshot.getKey();
                                String nombreAdmin = adminSnapshot.child("nombre").getValue(String.class);
                                if (idAdmin != null && nombreAdmin != null) {
                                    // Administradores no tienen FCM Token, ahora irán a VitalSignsMonitorActivity
                                    guardarPrefsYRedirigir(idAdmin, "administrador", nombreAdmin); // No hay FCM token aquí.
                                    return;
                                }
                            }
                        }
                        checkIfAllSearchesFinished(searchesFinished, TOTAL_SEARCHES, roleFound);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e(TAG, "Error al buscar administrador: " + error.getMessage());
                        checkIfAllSearchesFinished(searchesFinished, TOTAL_SEARCHES, roleFound);
                    }
                });

        // --- Búsqueda de Familiar ---
        familiarController.obtenerFamiliarPorCorreo(correoUsuario, new FirebaseDataCallback<Familiar>() {
            @Override
            public void onDataReceived(Familiar familiar) {
                if (familiar != null && roleFound.compareAndSet(false, true)) {
                    if (!TextUtils.isEmpty(familiar.getRut())) {
                        guardarPrefsYRedirigir(familiar.getRut(), "familiar", familiar.getNombre()); // No hay FCM token aquí.
                    } else {
                        Log.e(TAG, "Familiar encontrado por correo, pero RUT es nulo.");
                        checkIfAllSearchesFinished(searchesFinished, TOTAL_SEARCHES, roleFound);
                    }
                } else {
                    checkIfAllSearchesFinished(searchesFinished, TOTAL_SEARCHES, roleFound);
                }
            }
            @Override
            public void onFailure(String errorMessage) {
                Log.e(TAG, "Error buscando familiar por correo: " + errorMessage);
                checkIfAllSearchesFinished(searchesFinished, TOTAL_SEARCHES, roleFound);
            }
        });

        // --- Búsqueda de Cuidador ---
        cuidadorController.obtenerCuidadorPorCorreo(correoUsuario, new FirebaseDataCallback<Cuidador>() {
            @Override
            public void onDataReceived(Cuidador cuidador) {
                if (cuidador != null && roleFound.compareAndSet(false, true)) {
                    if (!TextUtils.isEmpty(cuidador.getRut())) {
                        guardarPrefsYRedirigir(cuidador.getRut(), "cuidador", cuidador.getNombre()); // No hay FCM token aquí.
                        return;
                    } else {
                        Log.e(TAG, "Cuidador encontrado por correo, pero RUT es nulo.");
                        checkIfAllSearchesFinished(searchesFinished, TOTAL_SEARCHES, roleFound);
                    }
                } else {
                    checkIfAllSearchesFinished(searchesFinished, TOTAL_SEARCHES, roleFound);
                }
            }
            @Override
            public void onFailure(String errorMessage) {
                Log.e(TAG, "Error buscando cuidador por correo: " + errorMessage);
                checkIfAllSearchesFinished(searchesFinished, TOTAL_SEARCHES, roleFound);
            }
        });
    }


    private void guardarPrefsYRedirigir(String idUsuario, String tipoUsuario, String nombreUsuario) {
        SharedPreferences.Editor editor = getSharedPreferences(PREFS_NAME, MODE_PRIVATE).edit();
        editor.putString(PREF_USER_ID, idUsuario);
        editor.putString(PREF_USER_TYPE, tipoUsuario);
        editor.putString(PREF_USER_NAME, nombreUsuario);
        editor.apply();

        // Redirigir según el tipo de usuario
        if ("abuelo".equals(tipoUsuario)) {
            // Abuelos van a MonitorAbuelo
            redirigirAMonitorAbueloActivity(idUsuario, tipoUsuario); // idUsuario es el RUT del abuelo
        } else {
            // Familiar, Cuidador y Administrador van a VitalSignsMonitorActivity
            redirigirAVitalSignsMonitorActivity(idUsuario, tipoUsuario, nombreUsuario);
        }
    }


    private void checkIfAllSearchesFinished(AtomicInteger counter, int total, AtomicBoolean roleFound) {
        if (counter.incrementAndGet() == total && !roleFound.get()) {
            Toast.makeText(LoginActivity.this, "Usuario autenticado pero perfil no encontrado en la base de datos. Por favor, regístrate o contacta a soporte.", Toast.LENGTH_LONG).show();
            mAuth.signOut();
            setLoading(false);
        }
    }

    private void setLoading(boolean isLoading) {
        if (isLoading) {
            progressBar.setVisibility(View.VISIBLE);
            btnIniciarSesion.setEnabled(false);
        } else {
            progressBar.setVisibility(View.GONE);
            btnIniciarSesion.setEnabled(true);
        }
    }

    // ELIMINADA: Ya no se redirige directamente a MonitorActivity desde Login para familiares/cuidadores
    // private void redirigirAMonitorActivity(String idUsuario, String tipoUsuario, String nombreUsuario) {
    //     Intent intent = new Intent(LoginActivity.this, MonitorActivity.class);
    //     intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
    //     intent.putExtra("ID_USUARIO_LOGEADO", idUsuario);
    //     intent.putExtra("TIPO_USUARIO_LOGEADO", tipoUsuario);
    //     intent.putExtra("NOMBRE_USUARIO_LOGEADO", nombreUsuario);
    //     startActivity(intent);
    //     finish();
    // }

    private void redirigirAMonitorAbueloActivity(String rutAbuelo, String tipoUsuario) {
        Intent intent = new Intent(LoginActivity.this, MonitorAbuelo.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        intent.putExtra("RUT_ABUELO", rutAbuelo);
        startActivity(intent);
        finish();
    }

    /**
     * Redirige al usuario a VitalSignsMonitorActivity.
     * Esto se usará para Familiares, Cuidadores y Administradores.
     */
    private void redirigirAVitalSignsMonitorActivity(String idUsuario, String tipoUsuario, String nombreUsuario) {
        Intent intent = new Intent(LoginActivity.this, VitalSignsMonitorActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
        intent.putExtra("ID_USUARIO_LOGEADO", idUsuario);
        intent.putExtra("TIPO_USUARIO_LOGEADO", tipoUsuario);
        intent.putExtra("NOMBRE_USUARIO_LOGEADO", nombreUsuario);
        startActivity(intent);
        finish();
    }


    private void navigateToActivity(Class<?> activityClass) {
        Intent intent = new Intent(LoginActivity.this, activityClass);
        startActivity(intent);
    }
}