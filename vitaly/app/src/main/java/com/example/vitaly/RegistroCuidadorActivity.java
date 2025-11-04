package com.example.vitaly;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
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
import com.example.vitaly.Controller.CuidadorController;
import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.Controller.FirebaseDataCallback;
import com.example.vitaly.models.Abuelo;
import com.example.vitaly.models.Cuidador;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;

public class RegistroCuidadorActivity extends AppCompatActivity {

    private static final int IMAGE_PICKER_REQUEST_CODE = 103;

    private EditText etRut, etNombre, etApellido, etCorreo, etContrasena, etTelefono, etDireccion;
    private EditText etRutAbueloAsociar;
    private ImageView ivFotoPerfil;
    private Button btnSeleccionarFoto, btnRegistrarCuidador;
    private ProgressBar progressBar;

    private Uri fotoUri;
    private FirebaseAuth mAuth;
    private CuidadorController cuidadorController;
    private AbueloController abueloController;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro_cuidador);

        initUI();
        mAuth = FirebaseAuth.getInstance();
        cuidadorController = new CuidadorController();
        abueloController = new AbueloController();

        btnSeleccionarFoto.setOnClickListener(v -> ImagePicker.with(this)
                .crop()
                .compress(1024)
                .maxResultSize(1080, 1080)
                .start(IMAGE_PICKER_REQUEST_CODE));

        btnRegistrarCuidador.setOnClickListener(v -> registrarCuidador());
    }

    private void initUI() {
        etRut = findViewById(R.id.etRutCuidador);
        etNombre = findViewById(R.id.etNombreCuidador);
        etApellido = findViewById(R.id.etApellidoCuidador);
        etCorreo = findViewById(R.id.etCorreoCuidador);
        etContrasena = findViewById(R.id.etContrasenaCuidador);
        etTelefono = findViewById(R.id.etTelefonoCuidador);
        etDireccion = findViewById(R.id.etDireccionCuidador);
        etRutAbueloAsociar = findViewById(R.id.etRutAbueloAsociar);
        ivFotoPerfil = findViewById(R.id.ivFotoCuidador);
        btnSeleccionarFoto = findViewById(R.id.btnSeleccionarFotoCuidador);
        btnRegistrarCuidador = findViewById(R.id.btnRegistrarCuidador);
        progressBar = findViewById(R.id.progressBarRegistroCuidador);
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

    private void registrarCuidador() {
        final String rut = etRut.getText().toString().trim(); // final para la lambda
        final String nombre = etNombre.getText().toString().trim();
        final String apellido = etApellido.getText().toString().trim();
        final String correo = etCorreo.getText().toString().trim();
        final String contrasena = etContrasena.getText().toString().trim();
        final String telefono = etTelefono.getText().toString().trim();
        final String direccion = etDireccion.getText().toString().trim();
        final String rutAbuelo = etRutAbueloAsociar.getText().toString().trim();

        if (TextUtils.isEmpty(rut) || TextUtils.isEmpty(nombre) || TextUtils.isEmpty(apellido) ||
                TextUtils.isEmpty(correo) || TextUtils.isEmpty(contrasena) ||
                TextUtils.isEmpty(telefono) || TextUtils.isEmpty(direccion) ||
                TextUtils.isEmpty(rutAbuelo)) {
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
        btnRegistrarCuidador.setEnabled(false);

        // Paso 1: Verificar que el Abuelo exista
        abueloController.obtenerAbuelo(rutAbuelo, new FirebaseDataCallback<Abuelo>() {
            @Override
            public void onDataReceived(Abuelo abueloExistente) {
                if (abueloExistente != null) {
                    // Paso 2: Abuelo existe, crear cuenta de autenticación
                    mAuth.createUserWithEmailAndPassword(correo, contrasena)
                            .addOnCompleteListener(RegistroCuidadorActivity.this, task -> {
                                if (task.isSuccessful()) {
                                    FirebaseUser firebaseUser = mAuth.getCurrentUser();
                                    String uidAuth = firebaseUser.getUid(); // UID de autenticación (se usará para la DB si es necesario)

                                    // ✅ Crear Cuidador SIN el UID en el constructor
                                    Cuidador cuidador = new Cuidador(rut, nombre, apellido, correo, telefono, direccion, "");
                                    // Si necesitas el UID en la DB para búsquedas en LoginActivity, tendrás que guardarlo como un campo adicional
                                    // cuidador.setUidAuth(uidAuth); // Si hubieras mantenido el campo 'uidAuth' en Cuidador.java

                                    // Paso 3: Registrar perfil del Cuidador en Realtime Database (con RUT como clave)
                                    cuidadorController.registrarCuidadorConFoto(cuidador, fotoUri, new FirebaseCallback() {
                                        @Override
                                        public void onSuccess() {
                                            // Paso 4: Asociar el RUT del cuidador al RUT del abuelo en el nodo del abuelo
                                            abueloController.asignarCuidadorAAbuelo(rutAbuelo, rut, new FirebaseCallback() { // Usamos el RUT del cuidador
                                                @Override
                                                public void onSuccess() {
                                                    Toast.makeText(RegistroCuidadorActivity.this, "Cuidador registrado y asociado al abuelo.", Toast.LENGTH_LONG).show();
                                                    progressBar.setVisibility(View.GONE);
                                                    btnRegistrarCuidador.setEnabled(true);
                                                    finish();
                                                }

                                                @Override
                                                public void onFailure(String errorMessage) {
                                                    // Si falla la asignación al abuelo, eliminar perfil de DB y Auth
                                                    cuidadorController.eliminarCuidadorCompleto(rut, null); // null para callback simple
                                                    firebaseUser.delete(); // Eliminar cuenta de Auth
                                                    Toast.makeText(RegistroCuidadorActivity.this, "Error al asociar cuidador al abuelo: " + errorMessage, Toast.LENGTH_LONG).show();
                                                    progressBar.setVisibility(View.GONE);
                                                    btnRegistrarCuidador.setEnabled(true);
                                                }
                                            });
                                        }

                                        @Override
                                        public void onFailure(String errorMessage) {
                                            firebaseUser.delete(); // Eliminar cuenta Auth si falla guardar perfil en DB
                                            Toast.makeText(RegistroCuidadorActivity.this, "Error al guardar datos del cuidador: " + errorMessage, Toast.LENGTH_LONG).show();
                                            progressBar.setVisibility(View.GONE);
                                            btnRegistrarCuidador.setEnabled(true);
                                        }
                                    });

                                } else {
                                    String errorMessage = "Fallo al crear cuenta de cuidador: ";
                                    if (task.getException() != null) {
                                        errorMessage += task.getException().getMessage();
                                    }
                                    Toast.makeText(RegistroCuidadorActivity.this, errorMessage, Toast.LENGTH_LONG).show();
                                    progressBar.setVisibility(View.GONE);
                                    btnRegistrarCuidador.setEnabled(true);
                                }
                            });
                } else {
                    Toast.makeText(RegistroCuidadorActivity.this, "El RUT del abuelo no existe. Regístrelo primero.", Toast.LENGTH_LONG).show();
                    progressBar.setVisibility(View.GONE);
                    btnRegistrarCuidador.setEnabled(true);
                }
            }

            @Override
            public void onFailure(String errorMessage) {
                Toast.makeText(RegistroCuidadorActivity.this, "Error al verificar existencia del abuelo: " + errorMessage, Toast.LENGTH_LONG).show();
                progressBar.setVisibility(View.GONE);
                btnRegistrarCuidador.setEnabled(true);
            }
        });
    }
}