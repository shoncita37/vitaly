package com.example.vitaly;

import android.content.Intent;
import android.os.Bundle;
import android.widget.Button;
import androidx.appcompat.app.AppCompatActivity;

public class MainActivity extends AppCompatActivity {

    // Declaración de los tres botones
    private Button btnIniciarSesion, btnRegistrar, btnSoyAbuelo;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        initializeUI();
        setupButtonListeners();
    }

    private void initializeUI() {
        // Conexión de cada botón con su ID del archivo XML
        btnIniciarSesion = findViewById(R.id.btnIniciarSesion);
        btnRegistrar = findViewById(R.id.btnRegistrar);
        btnSoyAbuelo = findViewById(R.id.btnSoyAbuelo);
    }

    private void setupButtonListeners() {
        // Acción para el botón de Iniciar Sesión (Familiar/Cuidador)
        btnIniciarSesion.setOnClickListener(v -> navigateToActivity(LoginActivity.class));

        // Acción para el botón de Registrarse
        btnRegistrar.setOnClickListener(v -> navigateToActivity(RegistroSeleccionActivity.class));

        // Acción para el botón "Soy Abuelo"
        btnSoyAbuelo.setOnClickListener(v -> navigateToActivity(LoginAbueloActivity.class));
    }

    /**
     * Método de ayuda para navegar a otra actividad.
     * @param activityClass La clase de la Activity a la que se quiere navegar.
     */
    private void navigateToActivity(Class<?> activityClass) {
        Intent intent = new Intent(MainActivity.this, activityClass);
        startActivity(intent);
    }
}