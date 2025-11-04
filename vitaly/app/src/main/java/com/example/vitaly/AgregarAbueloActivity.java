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

public class AgregarAbueloActivity extends AppCompatActivity {

    private EditText etRutAbuelo, etNombreAbuelo, etApellidoAbuelo, etEdad, etEnfermedades;
    private ImageView ivFotoAbuelo;
    private Button btnSeleccionarFoto, btnAgregarAbuelo, btnRegresarMonitor;
    private ProgressBar progressBar;

    private Uri fotoUri;
    private AbueloController abueloController;
    private String idUsuarioLogeado;

    private static final int IMAGE_PICKER_REQUEST_CODE = 101;

    // Constante para el extra del Intent
    public static final String EXTRA_NEW_ABUELO_RUT = "new_abuelo_rut";


    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_agregar_abuelo);

        initUI();
        abueloController = new AbueloController();
        idUsuarioLogeado = getIntent().getStringExtra("ID_USUARIO_LOGEADO");

        if (TextUtils.isEmpty(idUsuarioLogeado)) {
            Toast.makeText(this, "Error de autenticación: Familiar no identificado.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        btnSeleccionarFoto.setOnClickListener(v -> ImagePicker.with(this)
                .crop()
                .compress(1024)
                .maxResultSize(1080, 1080)
                .start(IMAGE_PICKER_REQUEST_CODE));

        btnAgregarAbuelo.setOnClickListener(v -> agregarAbuelo());
        btnRegresarMonitor.setOnClickListener(v -> regresarAMonitor());
    }

    private void initUI() {
        etRutAbuelo = findViewById(R.id.etRutAbuelo);
        etNombreAbuelo = findViewById(R.id.etNombreAbuelo);
        etApellidoAbuelo = findViewById(R.id.etApellidoAbuelo);
        etEdad = findViewById(R.id.etEdad);
        etEnfermedades = findViewById(R.id.etEnfermedades);
        ivFotoAbuelo = findViewById(R.id.ivFotoAbuelo);
        btnSeleccionarFoto = findViewById(R.id.btnSeleccionarFoto);
        btnAgregarAbuelo = findViewById(R.id.btnRegistrarAbuelo);
        progressBar = findViewById(R.id.progressBar);
        progressBar.setVisibility(View.GONE);

        btnRegresarMonitor = findViewById(R.id.btnRegresarMonitor);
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

    private void agregarAbuelo() {
        final String rut = etRutAbuelo.getText().toString().trim();
        final String nombre = etNombreAbuelo.getText().toString().trim();
        final String apellido = etApellidoAbuelo.getText().toString().trim();
        final String edadStr = etEdad.getText().toString().trim();
        final String enfermedades = etEnfermedades.getText().toString().trim();

        if (TextUtils.isEmpty(rut) || TextUtils.isEmpty(nombre) || TextUtils.isEmpty(apellido) ||
                TextUtils.isEmpty(edadStr) || TextUtils.isEmpty(enfermedades)) {
            Toast.makeText(this, "Por favor, complete todos los campos.", Toast.LENGTH_SHORT).show();
            return;
        }

        final Integer edad;
        try {
            if (!edadStr.isEmpty()) {
                int parsedEdad = Integer.parseInt(edadStr);
                if (parsedEdad <= 0 || parsedEdad > 120) {
                    etEdad.setError("La edad debe ser un número válido entre 1 y 120.");
                    return;
                }
                edad = parsedEdad;
            } else {
                edad = null;
            }
        } catch (NumberFormatException e) {
            etEdad.setError("Formato de edad inválido.");
            return;
        }

        progressBar.setVisibility(View.VISIBLE);
        btnAgregarAbuelo.setEnabled(false);

        if (fotoUri != null) {
            String fileName = "abuelos_fotos/" + rut + ".jpg";
            StorageReference photoRef = FirebaseStorage.getInstance().getReference(fileName);

            photoRef.putFile(fotoUri)
                    .addOnSuccessListener(taskSnapshot -> photoRef.getDownloadUrl().addOnSuccessListener(downloadUri -> {
                        Abuelo abuelo = new Abuelo(rut, nombre, apellido, edad, enfermedades, downloadUri.toString());
                        guardarAbueloEnDB(abuelo, idUsuarioLogeado);
                    }).addOnFailureListener(e -> {
                        Toast.makeText(AgregarAbueloActivity.this, "Error al obtener URL de foto: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        progressBar.setVisibility(View.GONE);
                        btnAgregarAbuelo.setEnabled(true);
                    }))
                    .addOnFailureListener(e -> {
                        Toast.makeText(AgregarAbueloActivity.this, "Error al subir foto: " + e.getMessage(), Toast.LENGTH_LONG).show();
                        progressBar.setVisibility(View.GONE);
                        btnAgregarAbuelo.setEnabled(true);
                    });
        } else {
            Abuelo abuelo = new Abuelo(rut, nombre, apellido, edad, enfermedades, "android.resource://com.example.vitaly/drawable/default_abuelo");
            guardarAbueloEnDB(abuelo, idUsuarioLogeado);
        }
    }

    private void guardarAbueloEnDB(Abuelo abuelo, String uidFamiliarLogeado) {
        abueloController.agregarActualizarAbuelo(abuelo, new FirebaseCallback() {
            @Override
            public void onSuccess() {
                abueloController.asignarFamiliarAAbuelo(abuelo.getRut(), uidFamiliarLogeado, new FirebaseCallback() {
                    @Override
                    public void onSuccess() {
                        Toast.makeText(AgregarAbueloActivity.this, "Abuelo registrado y asociado al familiar.", Toast.LENGTH_LONG).show();
                        progressBar.setVisibility(View.GONE);
                        btnAgregarAbuelo.setEnabled(true);

                        // ✅ AGREGADO: Pasa el RUT del nuevo abuelo de vuelta a MonitorActivity
                        Intent resultIntent = new Intent();
                        resultIntent.putExtra(EXTRA_NEW_ABUELO_RUT, abuelo.getRut());
                        setResult(RESULT_OK, resultIntent); // Establece el resultado para la actividad llamante
                        finish();
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        Toast.makeText(AgregarAbueloActivity.this, "Error al asociar familiar al abuelo: " + errorMessage, Toast.LENGTH_LONG).show();
                        progressBar.setVisibility(View.GONE);
                        btnAgregarAbuelo.setEnabled(true);
                    }
                });
            }

            @Override
            public void onFailure(String errorMessage) {
                Toast.makeText(AgregarAbueloActivity.this, "Error al registrar abuelo: " + errorMessage, Toast.LENGTH_LONG).show();
                progressBar.setVisibility(View.GONE);
                btnAgregarAbuelo.setEnabled(true);
            }
        });
    }

    private void regresarAMonitor() {
        // ✅ IMPORTANTE: Si regresas con el botón "Regresar" sin agregar un abuelo,
        // establece RESULT_CANCELED para que MonitorActivity sepa que no se agregó nada.
        setResult(RESULT_CANCELED);
        finish();
    }
}