// com.example.vitaly/RegistroAbueloActivity.java
package com.example.vitaly;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.text.TextUtils;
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
import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.models.Abuelo;
import com.github.dhaval2404.imagepicker.ImagePicker;
import com.google.firebase.storage.FirebaseStorage;
import com.google.firebase.storage.StorageReference;

public class RegistroAbueloActivity extends AppCompatActivity {

    private EditText etRut, etNombre, etApellido, etEdad, etEnfermedades;
    private ImageView ivFotoAbuelo;
    private Button btnSeleccionarFoto, btnRegistrarAbuelo;
    private ProgressBar progressBar;

    private Uri fotoUri;
    private AbueloController abueloController;

    private static final int IMAGE_PICKER_REQUEST_CODE = 101;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_registro_abuelo); // ✅ Este layout ya lo tenemos

        initUI();
        abueloController = new AbueloController();

        btnSeleccionarFoto.setOnClickListener(v -> ImagePicker.with(this)
                .crop()
                .compress(1024)
                .maxResultSize(1080, 1080)
                .start(IMAGE_PICKER_REQUEST_CODE));

        btnRegistrarAbuelo.setOnClickListener(v -> registrarAbuelo());
    }

    private void initUI() {
        etRut = findViewById(R.id.etRutAbuelo);
        etNombre = findViewById(R.id.etNombreAbuelo);
        etApellido = findViewById(R.id.etApellidoAbuelo);
        etEdad = findViewById(R.id.etEdadAbuelo);
        etEnfermedades = findViewById(R.id.etEnfermedadesAbuelo);
        ivFotoAbuelo = findViewById(R.id.ivFotoAbuelo);
        btnSeleccionarFoto = findViewById(R.id.btnSeleccionarFotoAbuelo);
        btnRegistrarAbuelo = findViewById(R.id.btnRegistrarAbuelo);
        progressBar = findViewById(R.id.progressBarRegistroAbuelo);
        progressBar.setVisibility(View.GONE);
    }

    @Override
    protected void onActivityResult(int requestCode, int resultCode, @Nullable Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode == IMAGE_PICKER_REQUEST_CODE && resultCode == RESULT_OK) {
            if (data != null) {
                fotoUri = data.getData();
                Glide.with(this).load(fotoUri).into(ivFotoAbuelo);
            }
        } else if (resultCode == ImagePicker.RESULT_ERROR) {
            Toast.makeText(this, ImagePicker.Companion.getError(data), Toast.LENGTH_SHORT).show();
        } else {
            Toast.makeText(this, "Selección de imagen cancelada.", Toast.LENGTH_SHORT).show();
        }
    }

    private void registrarAbuelo() {
        String rut = etRut.getText().toString().trim();
        String nombre = etNombre.getText().toString().trim();
        String apellido = etApellido.getText().toString().trim();
        String edadStr = etEdad.getText().toString().trim();
        String enfermedades = etEnfermedades.getText().toString().trim();

        if (TextUtils.isEmpty(rut) || TextUtils.isEmpty(nombre) || TextUtils.isEmpty(apellido) ||
                TextUtils.isEmpty(edadStr) || TextUtils.isEmpty(enfermedades)) {
            Toast.makeText(this, "Por favor, complete todos los campos.", Toast.LENGTH_SHORT).show();
            return;
        }

        int edad;
        try {
            edad = Integer.parseInt(edadStr);
            if (edad <= 0 || edad > 120) {
                etEdad.setError("La edad debe ser un número válido entre 1 y 120.");
                return;
            }
        } catch (NumberFormatException e) {
            etEdad.setError("Formato de edad inválido.");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnRegistrarAbuelo.setEnabled(false);

        // Subir la imagen si se seleccionó una, o usar default_abuelo
        if (fotoUri != null) {
            String fileName = "abuelos_fotos/" + rut + ".jpg";
            StorageReference photoRef = FirebaseStorage.getInstance().getReference(fileName);

            photoRef.putFile(fotoUri)
                    .addOnSuccessListener(taskSnapshot -> photoRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                        Abuelo abuelo = new Abuelo(rut, nombre, apellido, edad, enfermedades, downloadUri.toString());
                        guardarAbueloEnDB(abuelo);
                    }).addOnFailureListener(e -> {
                        Toast.makeText(RegistroAbueloActivity.this, "Error al obtener URL de foto: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        progressBar.setVisibility(View.GONE);
                        btnRegistrarAbuelo.setEnabled(true);
                    }))
                    .addOnFailureListener(e -> {
                        Toast.makeText(RegistroAbueloActivity.this, "Error al subir foto: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        progressBar.setVisibility(View.GONE);
                        btnRegistrarAbuelo.setEnabled(true);
                    });
        } else {
            Abuelo abuelo = new Abuelo(rut, nombre, apellido, edad, enfermedades, "android.resource://com.example.vitaly/drawable/default_abuelo");
            guardarAbueloEnDB(abuelo);
        }
    }

    private void guardarAbueloEnDB(Abuelo abuelo) {
        abueloController.agregarActualizarAbuelo(abuelo, new FirebaseCallback() {
            @Override
            public void onSuccess() {
                Toast.makeText(RegistroAbueloActivity.this, "Abuelo registrado con éxito.", Toast.LENGTH_LONG).show();
                progressBar.setVisibility(View.GONE);
                btnRegistrarAbuelo.setEnabled(true);
                // Redirigir a la siguiente actividad: Login o una pantalla de éxito
                startActivity(new Intent(RegistroAbueloActivity.this, LoginActivity.class)
                        .addFlags(Intent.FLAG_ACTIVITY_CLEAR_TASK | Intent.FLAG_ACTIVITY_NEW_TASK));
                finish();
            }

            @Override
            public void onFailure(String errorMessage) {
                Toast.makeText(RegistroAbueloActivity.this, "Error al registrar abuelo: " + errorMessage, Toast.LENGTH_LONG).show();
                progressBar.setVisibility(View.GONE);
                btnRegistrarAbuelo.setEnabled(true);
            }
        });
    }
}