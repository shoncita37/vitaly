package com.example.vitaly.Controller;

import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.DatabaseReference;
import android.os.Handler;
import android.util.Log;

import java.text.DecimalFormat; // Aunque no se usa directamente en esta lógica, está bien si la mantienes
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.Random;

public class ArduinoController {

    private final FirebaseDatabase database;
    private final Handler handler;
    // Map para almacenar los Runnable de simulación por cada abuelo, permitiendo detenerlos individualmente.
    private final Map<String, Runnable> abueloSimulaciones = new HashMap<>();
    private final Random random = new Random();

    // Estado interno para la simulación de cada abuelo (por RUT)
    private final Map<String, Double> temperaturaActual = new HashMap<>();
    private final Map<String, Double> oxigenoActual = new HashMap<>();
    private final Map<String, Double> ruidoActual = new HashMap<>();

    private static final String TAG = "ArduinoController";

    public ArduinoController() {
        database = FirebaseDatabase.getInstance();
        handler = new Handler();
    }

    /**
     * Inicia la simulación de signos vitales para un abuelo específico.
     * Si ya hay una simulación en curso para ese abuelo, no hace nada.
     * @param rutAbuelo El RUT del abuelo para el que se iniciará la simulación.
     */
    public void startSimulation(String rutAbuelo) {
        if (!abueloSimulaciones.containsKey(rutAbuelo)) {
            Log.d(TAG, "Iniciando simulación para el abuelo: " + rutAbuelo);

            // Inicializa valores por defecto para la simulación si no existen para este abuelo
            temperaturaActual.putIfAbsent(rutAbuelo, 24.0 + (random.nextDouble() - 0.5) * 4); // temp entre 22 y 26
            oxigenoActual.putIfAbsent(rutAbuelo, 97.0 + random.nextDouble() * 2);             // O2 entre 97 y 99
            ruidoActual.putIfAbsent(rutAbuelo, 35.0 + random.nextDouble() * 10);              // Ruido entre 35 y 45 dB

            Runnable runnable = new Runnable() {
                @Override
                public void run() {
                    // --- Generación de valores simulados ---
                    // Se obtienen los valores actuales para este abuelo y se actualizan
                    double temp = clamp(temperaturaActual.get(rutAbuelo) + (random.nextDouble() - 0.5) * 0.5, 18.0, 35.0);
                    temperaturaActual.put(rutAbuelo, temp);

                    double oxigeno = clamp(oxigenoActual.get(rutAbuelo) + (random.nextDouble() - 0.5) * 0.8, 90.0, 100.0);
                    oxigenoActual.put(rutAbuelo, oxigeno);

                    double ruido = clamp(ruidoActual.get(rutAbuelo) + (random.nextDouble() - 0.5) * 8, 30.0, 90.0);
                    ruidoActual.put(rutAbuelo, ruido);

                    boolean caida = random.nextDouble() < 0.005; // 0.5% de probabilidad de caída

                    // Accede a la referencia del abuelo específico en Firebase
                    DatabaseReference abueloRef = database.getReference("abuelos").child(rutAbuelo);

                    // Prepara un mapa para enviar todos los valores a la vez usando updateChildren
                    Map<String, Object> sensorData = new HashMap<>();
                    // Formatea los números a una cifra decimal y maneja el separador decimal
                    sensorData.put("temperatura", Double.parseDouble(String.format(Locale.US, "%.1f", temp)));
                    sensorData.put("oxigeno", Double.parseDouble(String.format(Locale.US, "%.1f", oxigeno)));
                    sensorData.put("ruido", Double.parseDouble(String.format(Locale.US, "%.1f", ruido)));
                    sensorData.put("caidas", caida);

                    // Actualiza los campos de los sensores en una sola operación atómica
                    abueloRef.updateChildren(sensorData)
                            .addOnSuccessListener(aVoid -> Log.d(TAG, "Sensores de " + rutAbuelo + " actualizados."))
                            .addOnFailureListener(e -> Log.e(TAG, "Error al actualizar sensores para " + rutAbuelo + ": " + e.getMessage()));

                    handler.postDelayed(this, 2000); // Actualiza cada 2 segundos
                }
            };

            abueloSimulaciones.put(rutAbuelo, runnable);
            handler.post(runnable);
        } else {
            Log.d(TAG, "Simulación para el abuelo " + rutAbuelo + " ya está en curso.");
        }
    }

    /**
     * Detiene la simulación de signos vitales para un abuelo específico.
     * @param rutAbuelo El RUT del abuelo cuya simulación se detendrá.
     */
    public void stopSimulation(String rutAbuelo) {
        if (abueloSimulaciones.containsKey(rutAbuelo)) {
            Runnable runnable = abueloSimulaciones.get(rutAbuelo);
            handler.removeCallbacks(runnable); // Detiene el Handler

            abueloSimulaciones.remove(rutAbuelo); // Elimina la simulación del mapa
            temperaturaActual.remove(rutAbuelo);  // Limpia los datos de estado para este abuelo
            oxigenoActual.remove(rutAbuelo);
            ruidoActual.remove(rutAbuelo);

            Log.d(TAG, "Simulación detenida para el abuelo: " + rutAbuelo);
        }
    }

    /**
     * Detiene todas las simulaciones de signos vitales que estén activas.
     * Se llama cuando la actividad de monitoreo principal se destruye o se cierra sesión.
     */
    public void stopAllSimulations() {
        Log.d(TAG, "Deteniendo todas las simulaciones activas.");
        for (Runnable runnable : abueloSimulaciones.values()) {
            handler.removeCallbacks(runnable); // Detiene cada Runnable asociado
        }
        abueloSimulaciones.clear(); // Limpia el mapa de simulaciones
        temperaturaActual.clear();   // Limpia todos los estados de simulación
        oxigenoActual.clear();
        ruidoActual.clear();
    }

    /**
     * Limita un valor entre un mínimo y un máximo.
     */
    private double clamp(double val, double min, double max) {
        return Math.max(min, Math.min(max, val));
    }
}