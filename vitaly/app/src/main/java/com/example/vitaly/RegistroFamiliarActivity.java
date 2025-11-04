package com.example.vitaly;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.util.Patterns;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.vitaly.Controller.AbueloController;
import com.example.vitaly.Controller.FamiliarController;
import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.Controller.FirebaseDataCallback;
import com.example.vitaly.models.Abuelo;
import com.example.vitaly.models.Familiar;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
// import com.google.firebase.messaging.FirebaseMessaging; // ✅ ELIMINADA: Importar FirebaseMessaging si no se usa


public class RegistroFamiliarActivity extends AppCompatActivity {

    private static final int IMAGE_PICKER_REQUEST_CODE = 102;

    private EditText etRut, etNombre, etApellido, etTelefono, etCorreo, etContrasena, etParentesco;
    private EditText etRutAbueloAsociar;
    private ImageView ivFotoPerfil;
    private Button btnSeleccionarFoto, btnRegistrarFamiliar;
    private ProgressBar progressBar;

    private Uri fotoUri;
    private FirebaseAuth mAuth;
    private FamiliarController familiarController;
    private AbueloController abueloController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro_familiar);

        initUI();
        mAuth = FirebaseAuth.getInstance();
        familiarController = new FamiliarController();
        abueloController = new AbueloController();

        btnSeleccionarFoto.setOnClickListener(v -> ImagePicker.with(this)
                .crop()
                .compress(1024)
                .maxResultSize(1080, 1080)
                .start(IMAGE_PICKER_REQUEST_CODE));

        btnRegistrarFamiliar.setOnClickListener(v -> registrarFamiliar());
    }

    private void initUI() {
        etRut = findViewById(R.id.etRutFamiliar);
        etNombre = findViewById(R.id.etNombreFamiliar);
        etApellido = findViewById(R.id.etApellidoFamiliar);
        etTelefono = findViewById(R.id.etTelefonoFamiliar);
        etCorreo = findViewById(R.id.etCorreoFamiliar);
        etContrasena = findViewById(R.id.etContrasenaFamiliar);
        etParentesco = findViewById(R.id.etParentescoFamiliar);
        etRutAbueloAsociar = findViewById(R.id.etRutAbueloAsociar);
        ivFotoPerfil = findViewById(R.id.ivFotoFamiliar);
        btnSeleccionarFoto = findViewById(R.id.btnSeleccionarFotoFamiliar);
        btnRegistrarFamiliar = findViewById(R.id.btnRegistrarFamiliar);
        progressBar = findViewById(R.id.progressBarRegistroFamiliar);
        progressBar.setVisibility(View.GONE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMAGE_PICKER_REQUEST_CODE && resultCode == RESULT_OK) {
            if (data != null) {
                fotoUri = data.getData();
                Glide.with(this).load(fotoUri).into(ivFotoPerfil);
            }
        } else if (resultCode == ImagePicker.RESULT_ERROR) {
            Toast.makeText(this, ImagePicker.Companion.getError(data), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Selección de imagen cancelada.", Toast.LENGTH_SHORT).show();
        }
    }

    private void registrarFamiliar() {
        final String rut = etRut.getText().toString().trim();
        final String nombre = etNombre.getText().toString().trim();
        final String apellido = etApellido.getText().toString().trim();
        final String telefono = etTelefono.getText().toString().trim();
        final String correo = etCorreo.getText().toString().trim();
        final String contrasena = etContrasena.getText().toString().trim();
        final String parentesco = etParentesco.getText().toString().trim();
        final String rutAbuelo = etRutAbueloAsociar.getText().toString().trim();

        if (TextUtils.isEmpty(rut) || TextUtils.isEmpty(nombre) || TextUtils.isEmpty(apellido) ||
                TextUtils.isEmpty(telefono) || TextUtils.isEmpty(correo) || TextUtils.isEmpty(contrasena) ||
                TextUtils.isEmpty(parentesco) || TextUtils.isEmpty(rutAbuelo)) {
            Toast.makeText(this, "Por favor, complete todos los campos, incluyendo el RUT del abuelo.", Toast.LENGTH_SHORT).show();
            return;
        }
        if (!Patterns.EMAIL_ADDRESS.matcher(correo).matches()) {
            etCorreo.setError("Formato de correo inválido.");
            return;
        }
        if (contrasena.length() < 6) {
            etContrasena.setError("La contraseña debe tener al menos 6 caracteres.");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnRegistrarFamiliar.setEnabled(false);

        // Paso 1: Verificar que el Abuelo exista
        abueloController.obtenerAbuelo(rutAbuelo, new FirebaseDataCallback<Abuelo>() {
            @Override
            public void onDataReceived(Abuelo abueloExistente) {
                if (abueloExistente != null) {
                    // Paso 2: Abuelo existe, crear cuenta de autenticación en Firebase Auth
                    mAuth.createUserWithEmailAndPassword(correo, contrasena)
                            .addOnCompleteListener(RegistroFamiliarActivity.this, task -> {
                                if (task.isSuccessful()) {
                                    FirebaseUser firebaseUser = mAuth.getCurrentUser();
                                    // String uidAuth = firebaseUser.getUid(); // UID de autenticación (no guardamos en modelo Familiar)

                                    // ✅ ELIMINADA: Obtener FCM Token
                                    // FirebaseMessaging.getInstance().getToken()
                                    //        .addOnCompleteListener(fcmTask -> {
                                    //            String fcmToken = fcmTask.isSuccessful() ? fcmTask.getResult() : null;

                                    // ✅ MODIFICACIÓN: Crear Familiar SIN el fcmToken
                                    Familiar familiar = new Familiar(rut, nombre, apellido, telefono, correo, parentesco, fotoUri != null ? fotoUri.toString() : null); // ✅ fotoUrl a null si no hay URI

                                    // Paso 3: Registrar perfil del Familiar en Realtime Database (con RUT como clave)
                                    familiarController.registrarFamiliarConFoto(familiar, fotoUri, new FirebaseCallback() {
                                        @Override
                                        public void onSuccess() {
                                            // Paso 4: Asociar el RUT del familiar al RUT del abuelo en el nodo del abuelo
                                            abueloController.asignarFamiliarAAbuelo(rutAbuelo, rut, new FirebaseCallback() {
                                                @Override
                                                public void onSuccess() {
                                                    Toast.makeText(RegistroFamiliarActivity.this, "Familiar registrado y asociado al abuelo.", Toast.LENGTH_LONG).show();
                                                    progressBar.setVisibility(View.GONE);
                                                    btnRegistrarFamiliar.setEnabled(true);
                                                    finish();
                                                }

                                                @Override
                                                public void onFailure(String errorMessage) {
                                                    familiarController.eliminarFamiliarCompleto(rut, null);
                                                    if(firebaseUser != null) firebaseUser.delete(); // Asegurar que firebaseUser no sea null
                                                    Toast.makeText(RegistroFamiliarActivity.this, "Error al asociar familiar al abuelo: " + errorMessage, Toast.LENGTH_LONG).show();
                                                    progressBar.setVisibility(View.GONE);
                                                    btnRegistrarFamiliar.setEnabled(true);
                                                }
                                            });
                                        }

                                        @Override
                                        public void onFailure(String errorMessage) {
                                            if(firebaseUser != null) firebaseUser.delete(); // Asegurar que firebaseUser no sea null
                                            Toast.makeText(RegistroFamiliarActivity.this, "Error al guardar datos del familiar: " + errorMessage, Toast.LENGTH_LONG).show();
                                            progressBar.setVisibility(View.GONE);
                                            btnRegistrarFamiliar.setEnabled(true);
                                        }
                                    });
                                    // }); // ✅ ELIMINADA: Fin de addOnCompleteListener para FCM token
                                } else {
                                    String errorMessage = "Fallo al crear cuenta de familiar: ";
                                    if (task.getException() != null) {
                                        errorMessage += task.getException().getMessage();
                                    }
                                    Toast.makeText(RegistroFamiliarActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                                    progressBar.setVisibility(View.GONE);
                                    btnRegistrarFamiliar.setEnabled(true);
                                }
                            });
                } else {
                    Toast.makeText(RegistroFamiliarActivity.this, "El RUT del abuelo no existe. Regístrelo primero.", Toast.LENGTH_LONG).show();
                    progressBar.setVisibility(View.GONE);
                    btnRegistrarFamiliar.setEnabled(true);
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                Toast.makeText(RegistroFamiliarActivity.this, "Error al verificar existencia del abuelo: " + errorMessage, Toast.LENGTH_LONG).show();
                progressBar.setVisibility(View.GONE);
                btnRegistrarFamiliar.setEnabled(true);
            }
        });
    }
}