package com.example.vitaly;

import android.content.Intent;
import android.os.Bundle;
import android.text.TextUtils;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.Spinner;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AlertDialog;
import androidx.appcompat.app.AppCompatActivity;

import com.bumptech.glide.Glide;
import com.example.vitaly.Controller.AbueloController;
import com.example.vitaly.Controller.CuidadorController;
import com.example.vitaly.Controller.FamiliarController;
import com.example.vitaly.Controller.FirebaseCallback;
import com.example.vitaly.Controller.FirebaseDataCallback;
import com.example.vitaly.models.Abuelo;
import com.google.android.material.snackbar.Snackbar;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class EditarAbueloActivity extends AppCompatActivity {

    // Constantes para tipos de usuario
    private static final String TIPO_USUARIO_FAMILIAR = "familiar";
    private static final String TIPO_USUARIO_CUIDADOR = "cuidador";

    private EditText etRutAbuelo, etNombreAbuelo, etApellidoAbuelo, etEdad, etEnfermedades;
    private Button btnGuardarCambios, btnEliminarAbuelo, btnRegresarMonitor; // ✅ Declarar btnRegresarMonitor
    private ImageView ivAbuelo;
    private Spinner spinnerAbuelos;
    private ProgressBar progressBarCarga;

    private AbueloController abueloController;
    private FamiliarController familiarController;
    private CuidadorController cuidadorController;

    private String idUsuarioLogeado;
    private String tipoUsuarioLogeado;
    private Abuelo abueloSeleccionado;

    private ArrayAdapter<String> spinnerAdapter;
    private List<Abuelo> listaDeAbuelos = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_editar_abuelo);

        initUI();
        initControllers();

        idUsuarioLogeado = getIntent().getStringExtra("ID_USUARIO_LOGEADO");
        tipoUsuarioLogeado = getIntent().getStringExtra("TIPO_USUARIO_LOGEADO");

        if (TextUtils.isEmpty(idUsuarioLogeado) || TextUtils.isEmpty(tipoUsuarioLogeado)) {
            Toast.makeText(this, "Error de autenticación. Vuelve a iniciar sesión.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        etRutAbuelo.setEnabled(false);

        configurarSpinner();
        cargarAbuelosAsignados();
        configurarUIporRol();
        configurarListenersBotones();
    }

    private void initControllers() {
        abueloController = new AbueloController();
        familiarController = new FamiliarController();
        cuidadorController = new CuidadorController();
    }

    private void initUI() {
        etRutAbuelo = findViewById(R.id.etRutAbuelo);
        etNombreAbuelo = findViewById(R.id.etNombreAbuelo);
        etApellidoAbuelo = findViewById(R.id.etApellidoAbuelo);
        etEdad = findViewById(R.id.etEdad);
        etEnfermedades = findViewById(R.id.etEnfermedades);
        btnGuardarCambios = findViewById(R.id.btnGuardarCambios);
        ivAbuelo = findViewById(R.id.ivAbuelo);
        spinnerAbuelos = findViewById(R.id.spinnerAbuelos);
        btnEliminarAbuelo = findViewById(R.id.btnEliminarAbuelo);
        progressBarCarga = findViewById(R.id.progressBarCarga);
        progressBarCarga.setVisibility(View.GONE);

        btnRegresarMonitor = findViewById(R.id.btnRegresarMonitor); // ✅ Conectar btnRegresarMonitor
    }

    private void configurarUIporRol() {
        if (TIPO_USUARIO_FAMILIAR.equals(tipoUsuarioLogeado)) {
            btnGuardarCambios.setVisibility(View.VISIBLE);
            btnEliminarAbuelo.setVisibility(View.VISIBLE);
            etNombreAbuelo.setEnabled(true);
            etApellidoAbuelo.setEnabled(true);
            etEdad.setEnabled(true);
            etEnfermedades.setEnabled(true);
        } else if (TIPO_USUARIO_CUIDADOR.equals(tipoUsuarioLogeado)) {
            btnGuardarCambios.setVisibility(View.VISIBLE);
            btnEliminarAbuelo.setVisibility(View.GONE);
            etNombreAbuelo.setEnabled(true);
            etApellidoAbuelo.setEnabled(true);
            etEdad.setEnabled(true);
            etEnfermedades.setEnabled(true);
        } else {
            btnGuardarCambios.setVisibility(View.GONE);
            btnEliminarAbuelo.setVisibility(View.GONE);
            etNombreAbuelo.setEnabled(false);
            etApellidoAbuelo.setEnabled(false);
            etEdad.setEnabled(false);
            etEnfermedades.setEnabled(false);
        }
    }

    private void configurarSpinner() {
        spinnerAdapter = new ArrayAdapter<>(this, android.R.layout.simple_spinner_item, new ArrayList<>());
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAbuelos.setAdapter(spinnerAdapter);

        spinnerAbuelos.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (!listaDeAbuelos.isEmpty() && position >= 0 && position < listaDeAbuelos.size()) {
                    abueloSeleccionado = listaDeAbuelos.get(position);
                    cargarDatosEnVista(abueloSeleccionado);
                } else {
                    limpiarVista();
                    abueloSeleccionado = null;
                }
            }
            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                limpiarVista();
                abueloSeleccionado = null;
            }
        });
    }

    private void configurarListenersBotones() {
        btnGuardarCambios.setOnClickListener(v -> guardarCambios());
        btnEliminarAbuelo.setOnClickListener(v -> mostrarDialogoEliminar());
        btnRegresarMonitor.setOnClickListener(v -> regresarAMonitor()); // ✅ Configurar listener para btnRegresarMonitor
    }

    private void cargarAbuelosAsignados() {
        progressBarCarga.setVisibility(View.VISIBLE);
        if (TIPO_USUARIO_FAMILIAR.equals(tipoUsuarioLogeado)) {
            familiarController.obtenerAbuelosDelFamiliar(idUsuarioLogeado, new FirebaseDataCallback<List<Abuelo>>() {
                @Override
                public void onDataReceived(List<Abuelo> abuelos) {
                    actualizarListaYSpinner(abuelos);
                    progressBarCarga.setVisibility(View.GONE);
                }

                @Override
                public void onFailure(String errorMessage) {
                    Snackbar.make(findViewById(android.R.id.content), "Error al cargar abuelos (familiar): " + errorMessage, Snackbar.LENGTH_LONG).show();
                    progressBarCarga.setVisibility(View.GONE);
                }
            });
        } else if (TIPO_USUARIO_CUIDADOR.equals(tipoUsuarioLogeado)) {
            cuidadorController.obtenerAbuelosDelCuidador(idUsuarioLogeado, new FirebaseDataCallback<List<Abuelo>>() {
                @Override
                public void onDataReceived(List<Abuelo> abuelos) {
                    actualizarListaYSpinner(abuelos);
                    progressBarCarga.setVisibility(View.GONE);
                }

                @Override
                public void onFailure(String errorMessage) {
                    Snackbar.make(findViewById(android.R.id.content), "Error al cargar abuelos (cuidador): " + errorMessage, Snackbar.LENGTH_LONG).show();
                    progressBarCarga.setVisibility(View.GONE);
                }
            });
        } else {
            Toast.makeText(this, "Rol de usuario no reconocido.", Toast.LENGTH_SHORT).show();
            progressBarCarga.setVisibility(View.GONE);
        }
    }

    private void actualizarListaYSpinner(List<Abuelo> abuelos) {
        listaDeAbuelos.clear();
        if (abuelos != null) {
            listaDeAbuelos.addAll(abuelos);
        }
        refrescarSpinner();
    }

    private void refrescarSpinner() {
        spinnerAdapter.clear();
        if (listaDeAbuelos.isEmpty()) {
            spinnerAdapter.add("No hay abuelos asignados.");
            limpiarVista();
            btnGuardarCambios.setEnabled(false);
            btnEliminarAbuelo.setEnabled(false);
            Snackbar.make(findViewById(android.R.id.content), "No tienes abuelos asignados.", Snackbar.LENGTH_SHORT).show();
        } else {
            btnGuardarCambios.setEnabled(true);
            btnEliminarAbuelo.setEnabled(TIPO_USUARIO_FAMILIAR.equals(tipoUsuarioLogeado));
            for (Abuelo abuelo : listaDeAbuelos) {
                spinnerAdapter.add(abuelo.getNombre() + " " + abuelo.getApellido());
            }
        }
        spinnerAdapter.notifyDataSetChanged();
        if (!listaDeAbuelos.isEmpty()) {
            spinnerAbuelos.setSelection(0);
        }
    }

    private void cargarDatosEnVista(Abuelo abuelo) {
        if (abuelo != null) {
            etRutAbuelo.setText(abuelo.getRut());
            etNombreAbuelo.setText(abuelo.getNombre());
            etApellidoAbuelo.setText(abuelo.getApellido());
            etEdad.setText(abuelo.getEdad() != null ? String.valueOf(abuelo.getEdad()) : "");
            etEnfermedades.setText(abuelo.getEnfermedades());

            String imageUrl = abuelo.getFotoUrl();
            if (!TextUtils.isEmpty(imageUrl)) {
                Glide.with(this)
                        .load(imageUrl)
                        .placeholder(R.drawable.abuelo4)
                        .error(R.drawable.abuelo1)
                        .into(ivAbuelo);
            } else {
                ivAbuelo.setImageResource(R.drawable.abuelo4);
            }
        } else {
            limpiarVista();
        }
    }

    private void guardarCambios() {
        if (abueloSeleccionado == null) {
            Snackbar.make(findViewById(android.R.id.content), "No hay abuelo seleccionado para guardar.", Snackbar.LENGTH_SHORT).show();
            return;
        }

        final String nombre = etNombreAbuelo.getText().toString().trim();
        final String apellido = etApellidoAbuelo.getText().toString().trim();
        final String edadStr = etEdad.getText().toString().trim();
        final String enfermedades = etEnfermedades.getText().toString().trim();

        if (TextUtils.isEmpty(nombre)) {
            etNombreAbuelo.setError("El nombre no puede estar vacío.");
            return;
        }
        if (TextUtils.isEmpty(apellido)) {
            etApellidoAbuelo.setError("El apellido no puede estar vacío.");
            return;
        }

        final Integer edad;
        if (!TextUtils.isEmpty(edadStr)) {
            try {
                int parsedEdad = Integer.parseInt(edadStr);
                if (parsedEdad <= 0 || parsedEdad > 120) {
                    etEdad.setError("La edad debe ser un número válido entre 1 y 120.");
                    return;
                }
                edad = parsedEdad;
            } catch (NumberFormatException e) {
                etEdad.setError("Formato de edad inválido.");
                return;
            }
        } else {
            edad = null;
        }

        abueloSeleccionado.setNombre(nombre);
        abueloSeleccionado.setApellido(apellido);
        abueloSeleccionado.setEdad(edad);
        abueloSeleccionado.setEnfermedades(enfermedades);

        abueloController.actualizarDatosBasicos(
                abueloSeleccionado.getRut(),
                nombre, apellido, edad != null ? edad : 0, enfermedades,
                new FirebaseCallback() {
                    @Override
                    public void onSuccess() {
                        Snackbar.make(findViewById(android.R.id.content), "Cambios guardados correctamente.", Snackbar.LENGTH_SHORT).show();
                        cargarAbuelosAsignados();
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        Snackbar.make(findViewById(android.R.id.content), "Error al guardar cambios: " + errorMessage, Snackbar.LENGTH_LONG).show();
                    }
                }
        );
    }

    private void mostrarDialogoEliminar() {
        if (abueloSeleccionado == null) {
            Snackbar.make(findViewById(android.R.id.content), "No hay abuelo seleccionado para eliminar.", Snackbar.LENGTH_SHORT).show();
            return;
        }

        new AlertDialog.Builder(this)
                .setTitle("Eliminar Abuelo")
                .setMessage("¿Estás seguro de que quieres eliminar a " + abueloSeleccionado.getNombre() + " " + abueloSeleccionado.getApellido() + "? Esta acción no se puede deshacer.")
                .setPositiveButton("Eliminar", (dialog, which) -> {
                    abueloController.eliminarAbuelo(abueloSeleccionado.getRut(), new FirebaseCallback() {
                        @Override
                        public void onSuccess() {
                            Snackbar.make(findViewById(android.R.id.content), "Abuelo eliminado correctamente.", Snackbar.LENGTH_SHORT).show();
                            cargarAbuelosAsignados();
                        }

                        @Override
                        public void onFailure(String errorMessage) {
                            Snackbar.make(findViewById(android.R.id.content), "Error al eliminar abuelo: " + errorMessage, Snackbar.LENGTH_LONG).show();
                        }
                    });
                })
                .setNegativeButton("Cancelar", null)
                .show();
    }

    private void limpiarVista() {
        etRutAbuelo.setText("");
        etNombreAbuelo.setText("");
        etApellidoAbuelo.setText("");
        etEdad.setText("");
        etEnfermedades.setText("");
        ivAbuelo.setImageResource(R.drawable.abuelo4);
    }

    // ✅ NUEVO MÉTODO: Para regresar a MonitorActivity
    private void regresarAMonitor() {
        Intent intent = new Intent(EditarAbueloActivity.this, MonitorActivity.class);
        // Opcional: Si MonitorActivity necesita el ID_USUARIO_LOGEADO y TIPO_USUARIO_LOGEADO para inicializarse
        // Pasa estos extras si MonitorActivity los usa al volver (como cuando se inicia desde Login)
        intent.putExtra("ID_USUARIO_LOGEADO", idUsuarioLogeado);
        intent.putExtra("TIPO_USUARIO_LOGEADO", tipoUsuarioLogeado);
        startActivity(intent);
        finish(); // Finaliza EditarAbueloActivity para que no quede en el stack
    }
}