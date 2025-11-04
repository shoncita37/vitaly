package com.example.vitaly;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.pdf.PdfDocument;
import android.os.Bundle;
import android.text.TextUtils;
import android.util.Log;
import android.view.View;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.CheckBox;
import android.widget.LinearLayout; // Importar LinearLayout
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import androidx.core.app.ActivityCompat;
import androidx.core.content.ContextCompat;

import com.example.vitaly.Controller.AbueloController;
import com.example.vitaly.Controller.CuidadorController;
import com.example.vitaly.Controller.FamiliarController;
import com.example.vitaly.Controller.FirebaseDataCallback;
import com.example.vitaly.models.Abuelo;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ValueEventListener;

// Importar clases de MPAndroidChart
import com.github.mikephil.charting.charts.LineChart;
import com.github.mikephil.charting.components.XAxis;
import com.github.mikephil.charting.components.YAxis;
import com.github.mikephil.charting.data.Entry;
import com.github.mikephil.charting.data.LineData;
import com.github.mikephil.charting.data.LineDataSet;
import com.github.mikephil.charting.formatter.IndexAxisValueFormatter;
import com.github.mikephil.charting.interfaces.datasets.ILineDataSet;

import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.ArrayList;
import java.util.Calendar;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

public class HistoryActivity extends AppCompatActivity {

    private Spinner spinnerAbuelos;
    private CheckBox week1, week2, week3, week4;
    private Button btnDownload, btnBack;

    private DatabaseReference dbGlobalAbuelosRef;
    private DatabaseReference dbAlertasHistorialRef;
    private DatabaseReference dbSignosVitalesHistorialRef;

    private FamiliarController familiarController;
    private CuidadorController cuidadorController;

    private String idUsuarioLogeado;
    private String tipoUsuarioLogeado;

    private List<Abuelo> loadedAbuelos = new ArrayList<>();
    private ArrayAdapter<String> spinnerAdapter;
    private String selectedAbueloRut = null;

    private TextView tvSelectedAbueloName;

    // TextViews para las estadísticas numéricas en pantalla
    private TextView tvStatFalls, tvStatSosAlerts, tvStatBadMoods;

    // LineCharts para los gráficos separados
    private LineChart lineChartVitalSigns;
    private LineChart lineChartEventsAndOther;

    // Contenedores para los gráficos (para controlar la visibilidad)
    private LinearLayout layoutChartVitalSigns;
    private LinearLayout layoutChartEventsAndOther;

    // Spinner para seleccionar qué gráfico mostrar
    private Spinner spinnerChartSelection;

    // TextViews para los conteos/promedios numéricos debajo del gráfico de Signos Vitales
    private TextView tvTempWeeklyAvg, tvOxygenWeeklyAvg;
    // TextViews para los conteos/promedios numéricos debajo del gráfico de Eventos y Otros Parámetros
    private TextView tvFallsWeeklyCount, tvSosAlertsWeeklyCount, tvBadMoodsWeeklyCount, tvNoiseWeeklyAvg;


    private static final String TAG = "HistoryActivity";
    private static final int REQUEST_WRITE_STORAGE = 112;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_history);

        initUI();

        idUsuarioLogeado = getIntent().getStringExtra("ID_USUARIO_LOGEADO");
        tipoUsuarioLogeado = getIntent().getStringExtra("TIPO_USUARIO_LOGEADO");
        String initialAbueloRutFromMonitor = getIntent().getStringExtra("RUT_ABUELO");

        if (TextUtils.isEmpty(idUsuarioLogeado) || TextUtils.isEmpty(tipoUsuarioLogeado)) {
            Toast.makeText(this, "Error: Datos de usuario no recibidos correctamente.", Toast.LENGTH_SHORT).show();
            finish();
            return;
        }

        familiarController = new FamiliarController();
        cuidadorController = new CuidadorController();

        dbGlobalAbuelosRef = FirebaseDatabase.getInstance().getReference("abuelos");
        dbAlertasHistorialRef = FirebaseDatabase.getInstance().getReference("alertas/historial");
        dbSignosVitalesHistorialRef = FirebaseDatabase.getInstance().getReference("historialSignosVitales");

        configurarSpinnerAbuelos(); // Renombrado para claridad
        configurarSpinnerChartSelection(); // Nuevo Spinner para gráficos
        btnDownload.setOnClickListener(v -> descargarDatos());
        btnBack.setOnClickListener(v -> regresarAMonitor());

        // Listener para los CheckBox para actualizar las estadísticas y los gráficos en pantalla
        View.OnClickListener checkboxListener = v -> updateOnScreenStatistics();
        week1.setOnClickListener(checkboxListener);
        week2.setOnClickListener(checkboxListener);
        week3.setOnClickListener(checkboxListener);
        week4.setOnClickListener(checkboxListener);


        cargarAbuelosSegunRol(initialAbueloRutFromMonitor);
    }

    private void initUI() {
        spinnerAbuelos = findViewById(R.id.spinnerGrandparents);
        week1 = findViewById(R.id.week1);
        week2 = findViewById(R.id.week2);
        week3 = findViewById(R.id.week3);
        week4 = findViewById(R.id.week4);
        btnDownload = findViewById(R.id.btnDownload);
        btnBack = findViewById(R.id.btnBack);
        tvSelectedAbueloName = findViewById(R.id.tvSelectedAbueloName);

        tvStatFalls = findViewById(R.id.tvStatFalls);
        tvStatSosAlerts = findViewById(R.id.tvStatSosAlerts);
        tvStatBadMoods = findViewById(R.id.tvStatBadMoods);

        lineChartVitalSigns = findViewById(R.id.lineChartVitalSigns);
        lineChartEventsAndOther = findViewById(R.id.lineChartEventsAndOther);

        // Encontrar los LinearLayouts que contienen los gráficos
        layoutChartVitalSigns = findViewById(R.id.layoutChartVitalSigns);
        layoutChartEventsAndOther = findViewById(R.id.layoutChartEventsAndOther);

        spinnerChartSelection = findViewById(R.id.spinnerChartSelection);

        tvTempWeeklyAvg = findViewById(R.id.tvTempWeeklyAvg);
        tvOxygenWeeklyAvg = findViewById(R.id.tvOxygenWeeklyAvg);
        tvFallsWeeklyCount = findViewById(R.id.tvFallsWeeklyCount);
        tvSosAlertsWeeklyCount = findViewById(R.id.tvSosAlertsWeeklyCount);
        tvBadMoodsWeeklyCount = findViewById(R.id.tvBadMoodsWeeklyCount);
        tvNoiseWeeklyAvg = findViewById(R.id.tvNoiseWeeklyAvg);

        // Configuración inicial de ambos LineCharts
        setupInitialChartConfig(lineChartVitalSigns, "Gráfico de Signos Vitales Semanales");
        setupInitialChartConfig(lineChartEventsAndOther, "Gráfico de Eventos y Otros Parámetros Semanales");
    }

    // Configuración básica inicial del LineChart (colores, ejes, etc.)
    private void setupInitialChartConfig(LineChart chart, String title) {
        chart.getDescription().setEnabled(true);
        chart.getDescription().setText(title);
        chart.getDescription().setTextSize(12f);
        chart.getDescription().setTextColor(ContextCompat.getColor(this, R.color.textColorPrimary));

        chart.setTouchEnabled(true);
        chart.setDragEnabled(true);
        chart.setScaleEnabled(true);
        chart.setPinchZoom(true);
        chart.setDrawGridBackground(false);
        chart.setBackgroundColor(ContextCompat.getColor(this, R.color.cardBackground));
        chart.setNoDataText("No hay datos disponibles para el gráfico.");
        chart.setNoDataTextColor(ContextCompat.getColor(this, R.color.textColorSecondary));

        XAxis xAxis = chart.getXAxis();
        xAxis.setPosition(XAxis.XAxisPosition.BOTTOM);
        xAxis.setDrawGridLines(false);
        xAxis.setDrawAxisLine(true);
        xAxis.setTextColor(ContextCompat.getColor(this, R.color.textColorSecondary));
        xAxis.setTextSize(10f);
        xAxis.setGranularity(1f);
        xAxis.setAvoidFirstLastClipping(true);
        xAxis.setLabelRotationAngle(-45);

        YAxis leftAxis = chart.getAxisLeft();
        leftAxis.setDrawGridLines(false);
        leftAxis.setDrawAxisLine(true);
        leftAxis.setTextColor(ContextCompat.getColor(this, R.color.textColorSecondary));
        leftAxis.setTextSize(10f);
        leftAxis.setAxisMinimum(0f); // Empieza el eje Y desde 0

        chart.getAxisRight().setEnabled(false);

        chart.getLegend().setEnabled(true);
        chart.getLegend().setTextColor(ContextCompat.getColor(this, R.color.textColorPrimary));
        chart.getLegend().setTextSize(12f);
    }


    private void configurarSpinnerAbuelos() { // Renombrado
        spinnerAdapter = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, new ArrayList<>()) {
            @NonNull
            @Override
            public View getView(int position, View convertView, @NonNull android.view.ViewGroup parent) {
                TextView textView = (TextView) super.getView(position, convertView, parent);
                textView.setText(getAbueloDisplayName(position));
                return textView;
            }

            @Override
            public View getDropDownView(int position, View convertView, @NonNull android.view.ViewGroup parent) {
                TextView textView = (TextView) super.getDropDownView(position, convertView, parent);
                textView.setText(getAbueloDisplayName(position));
                return textView;
            }

            private String getAbueloDisplayName(int position) {
                if (position >= 0 && position < loadedAbuelos.size()) {
                    Abuelo abuelo = loadedAbuelos.get(position);
                    return abuelo.getNombre() + " " + abuelo.getApellido() + " (" + abuelo.getRut() + ")";
                }
                return "Cargando abuelos...";
            }
        };
        spinnerAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerAbuelos.setAdapter(spinnerAdapter);

        spinnerAbuelos.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                if (position >= 0 && position < loadedAbuelos.size()) {
                    Abuelo selected = loadedAbuelos.get(position);
                    selectedAbueloRut = selected.getRut();
                    tvSelectedAbueloName.setText("Historial de: " + selected.getNombre() + " " + selected.getApellido());
                    updateOnScreenStatistics(); // Actualizar estadísticas y gráficos al seleccionar abuelo
                } else {
                    selectedAbueloRut = null;
                    tvSelectedAbueloName.setText("Historial de: Ningún abuelo seleccionado");
                    resetStatsUI(); // Limpiar estadísticas y gráficos si no hay abuelo
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                selectedAbueloRut = null;
                tvSelectedAbueloName.setText("Historial de: Ningún abuelo seleccionado");
                resetStatsUI(); // Limpiar estadísticas y gráficos si no hay selección
            }
        });

        loadedAbuelos.clear();
        spinnerAdapter.clear();
        spinnerAdapter.notifyDataSetChanged();
    }

    private void configurarSpinnerChartSelection() {
        ArrayAdapter<String> chartSelectionAdapter = new ArrayAdapter<>(this,
                android.R.layout.simple_spinner_item,
                new String[]{"Seleccionar Gráfico", "Signos Vitales", "Eventos y Otros"});
        chartSelectionAdapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerChartSelection.setAdapter(chartSelectionAdapter);

        spinnerChartSelection.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                // Ocultar todos los gráficos primero
                layoutChartVitalSigns.setVisibility(View.GONE);
                layoutChartEventsAndOther.setVisibility(View.GONE);

                if (position == 1) { // "Signos Vitales" seleccionado
                    layoutChartVitalSigns.setVisibility(View.VISIBLE);
                } else if (position == 2) { // "Eventos y Otros" seleccionado
                    layoutChartEventsAndOther.setVisibility(View.VISIBLE);
                }
                // Si "Seleccionar Gráfico" está seleccionado (posición 0), ambos permanecen ocultos
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
                // No hacer nada, se mantienen ocultos o el último seleccionado
            }
        });
    }


    private void cargarAbuelosSegunRol(final String initialAbueloRut) {
        switch (tipoUsuarioLogeado) {
            case "administrador":
                dbGlobalAbuelosRef.addListenerForSingleValueEvent(new ValueEventListener() {
                    @Override
                    public void onDataChange(@NonNull DataSnapshot snapshot) {
                        List<Abuelo> abuelos = new ArrayList<>();
                        for (DataSnapshot abueloSnapshot : snapshot.getChildren()) {
                            Abuelo abuelo = abueloSnapshot.getValue(Abuelo.class);
                            if (abuelo != null) {
                                abuelos.add(abuelo);
                            }
                        }
                        updateSpinnerWithAbuelos(abuelos, initialAbueloRut);
                    }

                    @Override
                    public void onCancelled(@NonNull DatabaseError error) {
                        Log.e(TAG, "Error cargando todos los abuelos para administrador: " + error.getMessage());
                        Toast.makeText(HistoryActivity.this, "Error cargando abuelos.", Toast.LENGTH_SHORT).show();
                        updateSpinnerWithAbuelos(new ArrayList<>(), initialAbueloRut);
                    }
                });
                break;

            case "familiar":
                familiarController.obtenerAbuelosDelFamiliar(idUsuarioLogeado, new FirebaseDataCallback<List<Abuelo>>() {
                    @Override
                    public void onDataReceived(List<Abuelo> abuelos) {
                        updateSpinnerWithAbuelos(abuelos, initialAbueloRut);
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        Log.e(TAG, "Error cargando abuelos para familiar: " + errorMessage);
                        Toast.makeText(HistoryActivity.this, "Error cargando abuelos para familiar.", Toast.LENGTH_SHORT).show();
                        updateSpinnerWithAbuelos(new ArrayList<>(), initialAbueloRut);
                    }
                });
                break;

            case "cuidador":
                cuidadorController.obtenerAbuelosDelCuidador(idUsuarioLogeado, new FirebaseDataCallback<List<Abuelo>>() {
                    @Override
                    public void onDataReceived(List<Abuelo> abuelos) {
                        updateSpinnerWithAbuelos(abuelos, initialAbueloRut);
                    }

                    @Override
                    public void onFailure(String errorMessage) {
                        Log.e(TAG, "Error cargando abuelos para cuidador: " + errorMessage);
                        Toast.makeText(HistoryActivity.this, "Error cargando abuelos para cuidador.", Toast.LENGTH_SHORT).show();
                        updateSpinnerWithAbuelos(new ArrayList<>(), initialAbueloRut);
                    }
                });
                break;

            default:
                Toast.makeText(this, "Tipo de usuario no reconocido para historial.", Toast.LENGTH_SHORT).show();
                updateSpinnerWithAbuelos(new ArrayList<>(), initialAbueloRut);
                break;
        }
    }

    private void updateSpinnerWithAbuelos(List<Abuelo> abuelos, String initialAbueloRut) {
        loadedAbuelos.clear();
        spinnerAdapter.clear();

        if (abuelos != null && !abuelos.isEmpty()) {
            Collections.sort(abuelos, Comparator.comparing(Abuelo::getNombre));
            loadedAbuelos.addAll(abuelos);

            for (Abuelo abuelo : abuelos) {
                spinnerAdapter.add(abuelo.getNombre() + " " + abuelo.getApellido() + " (" + abuelo.getRut() + ")");
            }

            if (initialAbueloRut != null) {
                for (int i = 0; i < loadedAbuelos.size(); i++) {
                    if (loadedAbuelos.get(i).getRut().equals(initialAbueloRut)) {
                        spinnerAbuelos.setSelection(i);
                        selectedAbueloRut = initialAbueloRut;
                        Abuelo selectedInitial = loadedAbuelos.get(i);
                        tvSelectedAbueloName.setText("Historial de: " + selectedInitial.getNombre() + " " + selectedInitial.getApellido());
                        break;
                    }
                }
            } else {
                spinnerAbuelos.setSelection(0);
                selectedAbueloRut = loadedAbuelos.get(0).getRut();
                tvSelectedAbueloName.setText("Historial de: " + loadedAbuelos.get(0).getNombre() + " " + loadedAbuelos.get(0).getApellido());
            }
            updateOnScreenStatistics(); // Actualizar estadísticas y gráficos después de cargar y seleccionar abuelo
        } else {
            Toast.makeText(HistoryActivity.this, "No hay abuelos asignados o registrados para este usuario.", Toast.LENGTH_SHORT).show();
            selectedAbueloRut = null;
            tvSelectedAbueloName.setText("Historial de: Ningún abuelo disponible");
            resetStatsUI(); // Limpiar estadísticas y gráficos
        }
        spinnerAdapter.notifyDataSetChanged();
    }


    private void descargarDatos() {
        if (selectedAbueloRut == null) {
            Toast.makeText(this, "Seleccione un abuelo para descargar el historial.", Toast.LENGTH_SHORT).show();
            return;
        }

        List<String> selectedRanges = getSelectedDateRanges();
        if (selectedRanges.isEmpty()) {
            Toast.makeText(this, "Por favor, seleccione al menos una semana.", Toast.LENGTH_SHORT).show();
            return;
        }

        final List<String> pdfContentLines = new ArrayList<>();
        final Map<String, Integer> eventCountsForPdf = new HashMap<>(); // Para las estadísticas del PDF

        eventCountsForPdf.put("Caídas", 0);
        eventCountsForPdf.put("Alertas SOS", 0);
        eventCountsForPdf.put("Batería Baja", 0);
        eventCountsForPdf.put("Ánimo Malo", 0);

        // Encabezado del PDF
        pdfContentLines.add("--- Historial de Monitoreo Vitaly ---");
        pdfContentLines.add("Generado el: " + new SimpleDateFormat("dd/MM/yyyy HH:mm:ss", Locale.getDefault()).format(System.currentTimeMillis()));
        pdfContentLines.add("");

        final Abuelo[] abueloInfoHolder = new Abuelo[1];
        DatabaseReference abueloGeneralRef = FirebaseDatabase.getInstance().getReference("abuelos").child(selectedAbueloRut);

        abueloGeneralRef.addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot abueloGeneralSnapshot) {
                if (abueloGeneralSnapshot.exists()) {
                    abueloInfoHolder[0] = abueloGeneralSnapshot.getValue(Abuelo.class);
                    if (abueloInfoHolder[0] == null) {
                        Toast.makeText(HistoryActivity.this, "Error: Información del abuelo no válida.", Toast.LENGTH_SHORT).show();
                        return;
                    }

                    // Información General del Abuelo para el PDF
                    pdfContentLines.add("--- Información del Abuelo ---");
                    pdfContentLines.add("Nombre: " + abueloInfoHolder[0].getNombre() + " " + abueloInfoHolder[0].getApellido());
                    pdfContentLines.add("RUT: " + abueloInfoHolder[0].getRut());
                    pdfContentLines.add("Edad: " + (abueloInfoHolder[0].getEdad() != null ? abueloInfoHolder[0].getEdad() : "N/A"));
                    pdfContentLines.add("Enfermedades: " + (abueloInfoHolder[0].getEnfermedades() != null && !abueloInfoHolder[0].getEnfermedades().isEmpty() ? abueloInfoHolder[0].getEnfermedades() : "N/A"));
                    pdfContentLines.add("");

                    pdfContentLines.add("--- Datos de Sensores ---");

                    AtomicInteger pendingQueries = new AtomicInteger(2); // Para historialSignosVitales y alertas para PDF

                    // 1. Obtener datos de historial de signos vitales para PDF
                    dbSignosVitalesHistorialRef.child(selectedAbueloRut).addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot historialSnapshot) {
                            Log.d(TAG, "descargarDatos: Signos Vitales snapshot received. Exists: " + historialSnapshot.exists());
                            if (!historialSnapshot.exists()) {
                                pdfContentLines.add("No hay datos históricos de sensores para el rango seleccionado.");
                                Log.d(TAG, "descargarDatos: Signos Vitales snapshot does not exist.");
                            } else {
                                pdfContentLines.add("Fecha, Hora, Temperatura, Oxígeno, Ruido, Caída, Ánimo");

                                for (DataSnapshot dateSnapshot : historialSnapshot.getChildren()) {
                                    String recordDate = dateSnapshot.getKey();
                                    Log.d(TAG, "Processing date: " + recordDate + " for PDF.");
                                    if (isDateInRange(recordDate, selectedRanges)) {
                                        for (DataSnapshot timeSnapshot : dateSnapshot.getChildren()) {
                                            String recordTime = timeSnapshot.getKey();
                                            Double temp = timeSnapshot.child("temperatura").getValue(Double.class);
                                            Double ox = timeSnapshot.child("oxigeno").getValue(Double.class);
                                            Double ruido = timeSnapshot.child("ruido").getValue(Double.class);
                                            Boolean caida = timeSnapshot.child("caidas").getValue(Boolean.class);
                                            String estadoAnimo = timeSnapshot.child("estadoAnimoActual").getValue(String.class);

                                            pdfContentLines.add(
                                                    safeCSV(recordDate) + ", " +
                                                            safeCSV(recordTime) + ", " +
                                                            (temp != null ? String.format(Locale.getDefault(), "%.1f", temp) : "N/A") + ", " +
                                                            (ox != null ? String.format(Locale.getDefault(), "%.1f", ox) : "N/A") + ", " +
                                                            (ruido != null ? String.format(Locale.getDefault(), "%.1f", ruido) : "N/A") + ", " +
                                                            (caida != null && caida ? "Sí" : "No") + ", " +
                                                            safeCSV(estadoAnimo != null ? estadoAnimo : "N/A")
                                            );
                                            Log.d(TAG, "Added sensor record to PDF: " + recordDate + " " + recordTime);

                                            if (caida != null && caida) {
                                                eventCountsForPdf.put("Caídas", eventCountsForPdf.get("Caídas") + 1);
                                            }
                                            if (estadoAnimo != null && estadoAnimo.equalsIgnoreCase("malo")) {
                                                eventCountsForPdf.put("Animo Malo", eventCountsForPdf.get("Animo Malo") + 1);
                                            }
                                        }
                                    }
                                }
                            }

                            if (pendingQueries.decrementAndGet() == 0) {
                                Log.d(TAG, "descargarDatos: All PDF queries finished.");
                                agregarEstadisticasYGuardarPDF(abueloInfoHolder[0], pdfContentLines, eventCountsForPdf);
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Log.e(TAG, "Error al obtener datos históricos de sensores para PDF: " + error.getMessage());
                            Toast.makeText(HistoryActivity.this, "Error al obtener datos históricos de sensores para PDF.", Toast.LENGTH_SHORT).show();
                            if (pendingQueries.decrementAndGet() == 0) {
                                Log.d(TAG, "descargarDatos: Signos Vitales query cancelled, finishing PDF.");
                                agregarEstadisticasYGuardarPDF(abueloInfoHolder[0], pdfContentLines, eventCountsForPdf);
                            }
                        }
                    });


                    // 2. Obtener datos del historial de alertas para PDF
                    dbAlertasHistorialRef.child(selectedAbueloRut).addListenerForSingleValueEvent(new ValueEventListener() {
                        @Override
                        public void onDataChange(@NonNull DataSnapshot alertasSnapshot) {
                            Log.d(TAG, "descargarDatos: Alertas snapshot received. Exists: " + alertasSnapshot.exists());
                            pdfContentLines.add("");
                            pdfContentLines.add("--- Historial de Alertas ---");
                            if (!alertasSnapshot.exists()) {
                                pdfContentLines.add("No hay alertas para el rango seleccionado.");
                                Log.d(TAG, "descargarDatos: Alertas snapshot does not exist.");
                            } else {
                                pdfContentLines.add("Fecha, Hora, Tipo de Alerta, Mensaje, Responsable");
                                for (DataSnapshot alertaEntry : alertasSnapshot.getChildren()) {
                                    String alertaDate = alertaEntry.child("fecha").getValue(String.class);
                                    Log.d(TAG, "Processing alert date: " + alertaDate + " for PDF.");
                                    if (isDateInRange(alertaDate, selectedRanges)) {
                                        String hora = alertaEntry.child("hora").getValue(String.class);
                                        String tipo = alertaEntry.child("tipoAlerta").getValue(String.class);
                                        String mensaje = alertaEntry.child("mensaje").getValue(String.class);
                                        String idResponsable = alertaEntry.child("idResponsable").getValue(String.class);

                                        pdfContentLines.add(
                                                safeCSV(alertaDate) + ", " +
                                                        safeCSV(hora) + ", " +
                                                        safeCSV(tipo != null ? tipo : "N/A") + ", " +
                                                        safeCSV(mensaje != null ? mensaje : "N/A") + ", " +
                                                        safeCSV("Responsable: " + (idResponsable != null ? idResponsable : "N/A"))
                                        );
                                        Log.d(TAG, "Added alert record to PDF: " + alertaDate + " " + tipo);

                                        if (tipo != null) {
                                            if (tipo.equalsIgnoreCase("SOS")) {
                                                eventCountsForPdf.put("Alertas SOS", eventCountsForPdf.get("Alertas SOS") + 1);
                                            } else if (tipo.equalsIgnoreCase("Batería Baja")) {
                                                eventCountsForPdf.put("Batería Baja", eventCountsForPdf.get("Batería Baja") + 1);
                                            }
                                        }
                                    }
                                }
                            }
                            if (pendingQueries.decrementAndGet() == 0) {
                                Log.d(TAG, "descargarDatos: All PDF queries finished.");
                                agregarEstadisticasYGuardarPDF(abueloInfoHolder[0], pdfContentLines, eventCountsForPdf);
                            }
                        }

                        @Override
                        public void onCancelled(@NonNull DatabaseError error) {
                            Log.e(TAG, "Error al obtener datos de alertas para PDF: " + error.getMessage());
                            Toast.makeText(HistoryActivity.this, "Error al obtener datos de alertas para PDF.", Toast.LENGTH_SHORT).show();
                            if (pendingQueries.decrementAndGet() == 0) {
                                Log.d(TAG, "descargarDatos: Alertas query cancelled, finishing PDF.");
                                agregarEstadisticasYGuardarPDF(abueloInfoHolder[0], pdfContentLines, eventCountsForPdf);
                            }
                        }
                    });

                } else {
                    Log.d(TAG, "descargarDatos: No se encontró información general del abuelo en la DB. Generando datos simulados para PDF.");
                    generarDatosSimuladosYGuardar(selectedAbueloRut, null, pdfContentLines, eventCountsForPdf);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error al obtener información general del abuelo para PDF: " + error.getMessage());
                Toast.makeText(HistoryActivity.this, "Error al obtener información general del abuelo para PDF.", Toast.LENGTH_SHORT).show();
                generarDatosSimuladosYGuardar(selectedAbueloRut, null, pdfContentLines, eventCountsForPdf);
            }
        });
    }

    // Método para actualizar las estadísticas numéricas y los gráficos en pantalla
    private void updateOnScreenStatistics() {
        if (selectedAbueloRut == null) {
            resetStatsUI();
            Log.d(TAG, "updateOnScreenStatistics: No abuelo selected, resetting UI.");
            return;
        }

        List<String> selectedRanges = getSelectedDateRanges();
        if (selectedRanges.isEmpty()) {
            resetStatsUI();
            Log.d(TAG, "updateOnScreenStatistics: No date ranges selected, resetting UI.");
            return;
        }

        // Conteo de eventos TOTALES para mostrar en los TextViews
        final Map<String, Integer> currentTotalEventCounts = new HashMap<>();
        currentTotalEventCounts.put("Caídas", 0);
        currentTotalEventCounts.put("Alertas SOS", 0);
        currentTotalEventCounts.put("Batería Baja", 0);
        currentTotalEventCounts.put("Ánimo Malo", 0);

        // Mapas para almacenar datos DIARIOS para los gráficos de líneas (usamos LinkedHashMap para mantener el orden)
        final Map<String, Integer> dailyFalls = new LinkedHashMap<>();
        final Map<String, Float> dailyAvgTemp = new LinkedHashMap<>();
        final Map<String, Integer> dailyTempCount = new LinkedHashMap<>(); // Para contar lecturas para el promedio
        final Map<String, Float> dailyAvgOxygen = new LinkedHashMap<>();
        final Map<String, Integer> dailyOxygenCount = new LinkedHashMap<>();
        final Map<String, Float> dailyAvgNoise = new LinkedHashMap<>();
        final Map<String, Integer> dailyNoiseCount = new LinkedHashMap<>();
        final Map<String, Integer> dailySosAlerts = new LinkedHashMap<>();
        final Map<String, Integer> dailyBadMoods = new LinkedHashMap<>();

        // Inicializar los mapas diarios con todas las fechas del rango seleccionado a 0
        List<String> allDatesInSelectedRange = getDatesInSelectedRange();
        for (String date : allDatesInSelectedRange) {
            dailyFalls.put(date, 0);
            dailyAvgTemp.put(date, 0f);
            dailyTempCount.put(date, 0);
            dailyAvgOxygen.put(date, 0f);
            dailyOxygenCount.put(date, 0);
            dailyAvgNoise.put(date, 0f);
            dailyNoiseCount.put(date, 0);
            dailySosAlerts.put(date, 0);
            dailyBadMoods.put(date, 0);
        }

        Log.d(TAG, "updateOnScreenStatistics: Starting data fetch for RUT: " + selectedAbueloRut + ", Ranges: " + selectedRanges.toString());


        AtomicInteger pendingOnScreenQueries = new AtomicInteger(2); // Para historialSignosVitales y alertas

        // 1. Obtener datos de historial de signos vitales para estadísticas y gráficos
        dbSignosVitalesHistorialRef.child(selectedAbueloRut).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot historialSnapshot) {
                Log.d(TAG, "updateOnScreenStatistics: Signos Vitales snapshot received. Exists: " + historialSnapshot.exists());
                if (historialSnapshot.exists()) {
                    for (DataSnapshot dateSnapshot : historialSnapshot.getChildren()) {
                        String recordDate = dateSnapshot.getKey();
                        Log.d(TAG, "Processing daily data from Signos Vitales for date: " + recordDate);
                        if (isDateInRange(recordDate, selectedRanges)) {
                            Log.d(TAG, "Date " + recordDate + " is in range for Signos Vitales.");
                            for (DataSnapshot timeSnapshot : dateSnapshot.getChildren()) {
                                Boolean caida = timeSnapshot.child("caidas").getValue(Boolean.class);
                                String estadoAnimo = timeSnapshot.child("estadoAnimoActual").getValue(String.class);
                                Double temp = timeSnapshot.child("temperatura").getValue(Double.class);
                                Double ox = timeSnapshot.child("oxigeno").getValue(Double.class);
                                Double ruido = timeSnapshot.child("ruido").getValue(Double.class);

                                Log.d(TAG, "Retrieved: Temp=" + temp + ", Ox=" + ox + ", Ruido=" + ruido + ", Caida=" + caida + ", Animo=" + estadoAnimo);

                                // Conteo de eventos totales
                                if (caida != null && caida) {
                                    currentTotalEventCounts.put("Caídas", currentTotalEventCounts.get("Caídas") + 1);
                                }
                                if (estadoAnimo != null && estadoAnimo.equalsIgnoreCase("malo")) {
                                    currentTotalEventCounts.put("Ánimo Malo", currentTotalEventCounts.get("Ánimo Malo") + 1);
                                }

                                // Conteo diario para gráficos y promedios
                                if (caida != null && caida) {
                                    dailyFalls.put(recordDate, dailyFalls.get(recordDate) + 1);
                                }
                                if (estadoAnimo != null && estadoAnimo.equalsIgnoreCase("malo")) {
                                    dailyBadMoods.put(recordDate, dailyBadMoods.get(recordDate) + 1);
                                }
                                if (temp != null) {
                                    dailyAvgTemp.put(recordDate, dailyAvgTemp.get(recordDate) + temp.floatValue());
                                    dailyTempCount.put(recordDate, dailyTempCount.get(recordDate) + 1);
                                }
                                if (ox != null) {
                                    dailyAvgOxygen.put(recordDate, dailyAvgOxygen.get(recordDate) + ox.floatValue());
                                    dailyOxygenCount.put(recordDate, dailyOxygenCount.get(recordDate) + 1);
                                }
                                if (ruido != null) {
                                    dailyAvgNoise.put(recordDate, dailyAvgNoise.get(recordDate) + ruido.floatValue());
                                    dailyNoiseCount.put(recordDate, dailyNoiseCount.get(recordDate) + 1);
                                }
                            }
                        }
                    }
                } else {
                    Log.d(TAG, "Signos Vitales snapshot does not exist for RUT: " + selectedAbueloRut);
                }

                // Calcular promedios diarios después de sumar todos los valores
                for (Map.Entry<String, Float> entry : dailyAvgTemp.entrySet()) {
                    String date = entry.getKey();
                    if (dailyTempCount.getOrDefault(date, 0) > 0) {
                        dailyAvgTemp.put(date, entry.getValue() / dailyTempCount.get(date));
                    } else { // Si no hubo lecturas, el promedio es 0
                        dailyAvgTemp.put(date, 0f);
                    }
                    Log.d(TAG, "Daily Avg Temp for " + date + ": " + dailyAvgTemp.get(date));
                }
                for (Map.Entry<String, Float> entry : dailyAvgOxygen.entrySet()) {
                    String date = entry.getKey();
                    if (dailyOxygenCount.getOrDefault(date, 0) > 0) {
                        dailyAvgOxygen.put(date, entry.getValue() / dailyOxygenCount.get(date));
                    } else {
                        dailyAvgOxygen.put(date, 0f);
                    }
                    Log.d(TAG, "Daily Avg Oxygen for " + date + ": " + dailyAvgOxygen.get(date));
                }
                for (Map.Entry<String, Float> entry : dailyAvgNoise.entrySet()) {
                    String date = entry.getKey();
                    if (dailyNoiseCount.getOrDefault(date, 0) > 0) {
                        dailyAvgNoise.put(date, entry.getValue() / dailyNoiseCount.get(date));
                    } else {
                        dailyAvgNoise.put(date, 0f);
                    }
                    Log.d(TAG, "Daily Avg Noise for " + date + ": " + dailyAvgNoise.get(date));
                }

                if (pendingOnScreenQueries.decrementAndGet() == 0) {
                    Log.d(TAG, "Signos Vitales query finished. All queries done. Finalizing chart update.");
                    finalizeChartUpdate(currentTotalEventCounts, dailyAvgTemp, dailyAvgOxygen, dailyAvgNoise, dailyFalls, dailySosAlerts, dailyBadMoods);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error al obtener datos para estadísticas de signos vitales en pantalla: " + error.getMessage());
                if (pendingOnScreenQueries.decrementAndGet() == 0) {
                    Log.d(TAG, "Signos Vitales query cancelled. All queries done. Finalizing chart update.");
                    finalizeChartUpdate(currentTotalEventCounts, dailyAvgTemp, dailyAvgOxygen, dailyAvgNoise, dailyFalls, dailySosAlerts, dailyBadMoods);
                }
            }
        });

        // 2. Obtener datos del historial de alertas para estadísticas y gráfico
        dbAlertasHistorialRef.child(selectedAbueloRut).addListenerForSingleValueEvent(new ValueEventListener() {
            @Override
            public void onDataChange(@NonNull DataSnapshot alertasSnapshot) {
                Log.d(TAG, "updateOnScreenStatistics: Alertas snapshot received. Exists: " + alertasSnapshot.exists());
                if (alertasSnapshot.exists()) {
                    for (DataSnapshot alertaEntry : alertasSnapshot.getChildren()) {
                        String alertaDate = alertaEntry.child("fecha").getValue(String.class);
                        if (isDateInRange(alertaDate, selectedRanges)) {
                            String tipo = alertaEntry.child("tipoAlerta").getValue(String.class);
                            if (tipo != null) {
                                // Conteo de eventos totales
                                if (tipo.equalsIgnoreCase("SOS")) {
                                    currentTotalEventCounts.put("Alertas SOS", currentTotalEventCounts.get("Alertas SOS") + 1);
                                } else if (tipo.equalsIgnoreCase("Batería Baja")) {
                                    currentTotalEventCounts.put("Batería Baja", currentTotalEventCounts.get("Batería Baja") + 1);
                                }

                                // Conteo diario para gráfico
                                if (tipo.equalsIgnoreCase("SOS")) {
                                    dailySosAlerts.put(alertaDate, dailySosAlerts.getOrDefault(alertaDate, 0) + 1);
                                }
                                // No hay un daily map para Batería Baja actualmente si no se grafica
                            }
                        }
                    }
                } else {
                    Log.d(TAG, "Alertas snapshot does not exist for RUT: " + selectedAbueloRut);
                }

                if (pendingOnScreenQueries.decrementAndGet() == 0) {
                    Log.d(TAG, "Alertas query finished. All queries done. Finalizing chart update.");
                    finalizeChartUpdate(currentTotalEventCounts, dailyAvgTemp, dailyAvgOxygen, dailyAvgNoise, dailyFalls, dailySosAlerts, dailyBadMoods);
                }
            }

            @Override
            public void onCancelled(@NonNull DatabaseError error) {
                Log.e(TAG, "Error al obtener datos para estadísticas de alertas en pantalla: " + error.getMessage());
                if (pendingOnScreenQueries.decrementAndGet() == 0) {
                    Log.d(TAG, "Alertas query cancelled. All queries done. Finalizing chart update.");
                    finalizeChartUpdate(currentTotalEventCounts, dailyAvgTemp, dailyAvgOxygen, dailyAvgNoise, dailyFalls, dailySosAlerts, dailyBadMoods);
                }
            }
        });
    }

    // Nuevo método para centralizar la finalización de la actualización de gráficos
    private void finalizeChartUpdate(Map<String, Integer> currentTotalEventCounts,
                                     Map<String, Float> dailyAvgTemp, Map<String, Float> dailyAvgOxygen, Map<String, Float> dailyAvgNoise,
                                     Map<String, Integer> dailyFalls, Map<String, Integer> dailySosAlerts, Map<String, Integer> dailyBadMoods) {

        // Verificar si se obtuvieron datos reales de Firebase (si alguno de los conteos o promedios diarios no está vacío)
        boolean hasRealData = !currentTotalEventCounts.get("Caídas").equals(0) || !currentTotalEventCounts.get("Alertas SOS").equals(0) ||
                !currentTotalEventCounts.get("Ánimo Malo").equals(0) || !currentTotalEventCounts.get("Batería Baja").equals(0) ||
                !dailyAvgTemp.values().stream().allMatch(val -> val == 0f) || // Verifica si todos son 0
                !dailyAvgOxygen.values().stream().allMatch(val -> val == 0f) ||
                !dailyAvgNoise.values().stream().allMatch(val -> val == 0f) ||
                !dailyFalls.values().stream().allMatch(val -> val == 0) ||
                !dailySosAlerts.values().stream().allMatch(val -> val == 0) ||
                !dailyBadMoods.values().stream().allMatch(val -> val == 0);


        if (!hasRealData) {
            // Si no hay datos reales, generar datos simulados para mostrar en los gráficos
            Log.d(TAG, "No real data found for selected range. Generating simulated data for charts.");
            generateSimulatedDailyDataForCharts(dailyFalls, dailySosAlerts, dailyBadMoods, dailyAvgTemp, dailyAvgOxygen, dailyAvgNoise, currentTotalEventCounts);
        }

        // Asegurarse de que el eje Y se ajuste dinámicamente.
        // MPAndroidChart lo hace automáticamente si estableces setAxisMinimum(0f) y dejas el máximo automático.

        displayStatsOnUI(currentTotalEventCounts, dailyAvgTemp, dailyAvgOxygen, dailyAvgNoise);
        setupVitalSignsChart(dailyAvgTemp, dailyAvgOxygen);
        setupEventsAndOtherChart(dailyFalls, dailySosAlerts, dailyBadMoods, dailyAvgNoise);
    }

    // Método para generar datos simulados SOLO para los gráficos en pantalla si no hay datos reales
    private void generateSimulatedDailyDataForCharts(Map<String, Integer> dailyFalls, Map<String, Integer> dailySosAlerts, Map<String, Integer> dailyBadMoods,
                                                     Map<String, Float> dailyAvgTemp, Map<String, Float> dailyAvgOxygen, Map<String, Float> dailyAvgNoise,
                                                     Map<String, Integer> currentTotalEventCounts) {
        Random random = new Random();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        Calendar cal = Calendar.getInstance();

        // Ajustar cal al inicio de la semana más reciente seleccionada para la simulación
        List<String> selectedRanges = getSelectedDateRanges();
        if (!selectedRanges.isEmpty()) {
            try {
                String[] firstRangeParts = selectedRanges.get(0).split("_");
                cal.setTime(sdf.parse(firstRangeParts[0]));
            } catch (ParseException e) {
                Log.e(TAG, "Error parsing date for simulated data start: " + e.getMessage());
                cal = Calendar.getInstance(); // Fallback to current date if parsing fails
                cal.add(Calendar.DAY_OF_YEAR, -7); // Asegurar que simule la última semana
            }
        } else {
            cal.add(Calendar.DAY_OF_YEAR, -7); // Por defecto, simular la última semana si no hay rangos seleccionados
        }

        // Limpiar y rellenar con datos simulados
        dailyFalls.clear(); dailySosAlerts.clear(); dailyBadMoods.clear();
        dailyAvgTemp.clear(); dailyAvgOxygen.clear(); dailyAvgNoise.clear();

        // También resetear los totales para la simulación
        currentTotalEventCounts.put("Caídas", 0); currentTotalEventCounts.put("Alertas SOS", 0);
        currentTotalEventCounts.put("Batería Baja", 0); currentTotalEventCounts.put("Ánimo Malo", 0);

        for (int i = 0; i < 7; i++) { // Generar datos simulados para 7 días
            String date = sdf.format(cal.getTime());

            // Asegurarse de que las entradas para la fecha existan en todos los mapas
            dailyFalls.put(date, 0);
            dailySosAlerts.put(date, 0);
            dailyBadMoods.put(date, 0);
            dailyAvgTemp.put(date, 0f);
            dailyAvgOxygen.put(date, 0f);
            dailyAvgNoise.put(date, 0f);

            // Generar datos aleatorios para la simulación
            int falls = random.nextInt(3); // 0-2 caídas por día
            int sos = random.nextInt(2); // 0-1 alertas SOS por día
            int badMood = random.nextInt(3); // 0-2 ánimos malos por día
            float temp = 36.0f + random.nextFloat() * 2.0f; // 36.0-38.0
            float oxygen = 95.0f + random.nextFloat() * 4.0f; // 95.0-99.0
            float noise = 40.0f + random.nextFloat() * 20.0f; // 40.0-60.0

            dailyFalls.put(date, falls);
            dailySosAlerts.put(date, sos);
            dailyBadMoods.put(date, badMood);
            dailyAvgTemp.put(date, temp);
            dailyAvgOxygen.put(date, oxygen);
            dailyAvgNoise.put(date, noise);

            currentTotalEventCounts.put("Caídas", currentTotalEventCounts.get("Caídas") + falls);
            currentTotalEventCounts.put("Alertas SOS", currentTotalEventCounts.get("Alertas SOS") + sos);
            currentTotalEventCounts.put("Ánimo Malo", currentTotalEventCounts.get("Ánimo Malo") + badMood);
            // Batería Baja no simulada directamente aquí, pero podría añadirse si necesario para el total

            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        Log.d(TAG, "Simulated data generated for charts.");
    }


    // Método para actualizar los TextViews de las estadísticas numéricas y los promedios debajo de los gráficos
    private void displayStatsOnUI(Map<String, Integer> eventCounts, Map<String, Float> avgTemp, Map<String, Float> avgOxygen, Map<String, Float> avgNoise) {
        // Estadísticas numéricas totales
        tvStatFalls.setText("Caídas: " + eventCounts.get("Caídas"));
        tvStatSosAlerts.setText("Alertas SOS: " + eventCounts.get("Alertas SOS"));
        tvStatBadMoods.setText("Ánimo Malo: " + eventCounts.get("Ánimo Malo"));

        // Promedios bajo el gráfico de signos vitales
        float totalTempSum = 0f;
        int tempReadingsCount = 0;
        for(Float temp : avgTemp.values()) {
            // Asegurarse de que solo se promedien los valores si hubo lecturas reales o simuladas > 0
            if (temp != 0f) {
                totalTempSum += temp;
                tempReadingsCount++;
            }
        }
        tvTempWeeklyAvg.setText(String.format(Locale.getDefault(), "%.1f°C", (tempReadingsCount > 0 ? totalTempSum / tempReadingsCount : 0f)));
        Log.d(TAG, "Display UI: Total Temp Avg: " + (tempReadingsCount > 0 ? totalTempSum / tempReadingsCount : 0f));


        float totalOxygenSum = 0f;
        int oxygenReadingsCount = 0;
        for(Float oxygen : avgOxygen.values()) {
            if (oxygen != 0f) {
                totalOxygenSum += oxygen;
                oxygenReadingsCount++;
            }
        }
        tvOxygenWeeklyAvg.setText(String.format(Locale.getDefault(), "%.1f%%", (oxygenReadingsCount > 0 ? totalOxygenSum / oxygenReadingsCount : 0f)));
        Log.d(TAG, "Display UI: Total Oxygen Avg: " + (oxygenReadingsCount > 0 ? totalOxygenSum / oxygenReadingsCount : 0f));


        // Promedios/Conteos bajo el gráfico de Eventos y Otros
        tvFallsWeeklyCount.setText(String.valueOf(eventCounts.get("Caídas")));
        tvSosAlertsWeeklyCount.setText(String.valueOf(eventCounts.get("Alertas SOS")));
        tvBadMoodsWeeklyCount.setText(String.valueOf(eventCounts.get("Ánimo Malo")));

        float totalNoiseSum = 0f;
        int noiseReadingsCount = 0;
        for(Float noise : avgNoise.values()) {
            if (noise != 0f) {
                totalNoiseSum += noise;
                noiseReadingsCount++;
            }
        }
        tvNoiseWeeklyAvg.setText(String.format(Locale.getDefault(), "%.1fdB", (noiseReadingsCount > 0 ? totalNoiseSum / noiseReadingsCount : 0f)));
        Log.d(TAG, "Display UI: Total Noise Avg: " + (noiseReadingsCount > 0 ? totalNoiseSum / noiseReadingsCount : 0f));
    }


    // Método para configurar y poblar el LineChart de Signos Vitales (Temperatura, Oxígeno)
    private void setupVitalSignsChart(Map<String, Float> dailyAvgTemp, Map<String, Float> dailyAvgOxygen) {
        List<ILineDataSet> dataSets = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        List<String> datesInSelectedRange = getDatesInSelectedRange();

        if (datesInSelectedRange.isEmpty()) {
            lineChartVitalSigns.clear();
            lineChartVitalSigns.invalidate();
            Log.d(TAG, "setupVitalSignsChart: No dates in range, clearing chart.");
            return;
        }

        List<Entry> tempEntries = new ArrayList<>();
        List<Entry> oxygenEntries = new ArrayList<>();

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        for (int i = 0; i < datesInSelectedRange.size(); i++) {
            String date = datesInSelectedRange.get(i);
            try {
                labels.add(new SimpleDateFormat("MMM dd", Locale.getDefault()).format(sdf.parse(date)));
            } catch (ParseException e) {
                Log.e(TAG, "Error al parsear fecha para etiqueta de gráfico (Signos Vitales): " + e.getMessage());
                labels.add(date);
            }
            tempEntries.add(new Entry(i, dailyAvgTemp.getOrDefault(date, 0f)));
            oxygenEntries.add(new Entry(i, dailyAvgOxygen.getOrDefault(date, 0f)));
        }
        Log.d(TAG, "setupVitalSignsChart: Temp Entries: " + tempEntries.toString());
        Log.d(TAG, "setupVitalSignsChart: Oxygen Entries: " + oxygenEntries.toString());


        // Configurar los conjuntos de datos (DataSet)
        LineDataSet tempDataSet = new LineDataSet(tempEntries, "Temperatura (°C)");
        tempDataSet.setColor(ContextCompat.getColor(this, R.color.green)); // Asegúrate de que este color exista
        tempDataSet.setCircleColor(ContextCompat.getColor(this, R.color.green));
        tempDataSet.setLineWidth(2f);
        tempDataSet.setCircleRadius(3f);
        tempDataSet.setDrawCircleHole(false);
        tempDataSet.setValueTextSize(8f);
        tempDataSet.setValueTextColor(ContextCompat.getColor(this, R.color.textColorPrimary));

        LineDataSet oxygenDataSet = new LineDataSet(oxygenEntries, "Oxígeno (%)");
        oxygenDataSet.setColor(ContextCompat.getColor(this, R.color.primaryColor)); // Asegúrate de que este color exista
        oxygenDataSet.setCircleColor(ContextCompat.getColor(this, R.color.primaryColor));
        oxygenDataSet.setLineWidth(2f);
        oxygenDataSet.setCircleRadius(3f);
        oxygenDataSet.setDrawCircleHole(false);
        oxygenDataSet.setValueTextSize(8f);
        oxygenDataSet.setValueTextColor(ContextCompat.getColor(this, R.color.textColorPrimary));

        dataSets.add(tempDataSet);
        dataSets.add(oxygenDataSet);

        LineData data = new LineData(dataSets);
        lineChartVitalSigns.setData(data);

        // Configurar el eje X para mostrar las etiquetas de fecha
        XAxis xAxis = lineChartVitalSigns.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setLabelCount(labels.size(), true);
        xAxis.setGranularity(1f);
        xAxis.setLabelRotationAngle(-45);

        lineChartVitalSigns.invalidate(); // Refrescar el gráfico
        Log.d(TAG, "setupVitalSignsChart: Chart invalidated.");
    }

    // Método para configurar y poblar el LineChart de Eventos y Otros Parámetros (Caídas, SOS, Ánimo, Ruido)
    private void setupEventsAndOtherChart(Map<String, Integer> dailyFalls, Map<String, Integer> dailySosAlerts,
                                          Map<String, Integer> dailyBadMoods, Map<String, Float> dailyAvgNoise) {
        List<ILineDataSet> dataSets = new ArrayList<>();
        List<String> labels = new ArrayList<>();

        List<String> datesInSelectedRange = getDatesInSelectedRange();

        if (datesInSelectedRange.isEmpty()) {
            lineChartEventsAndOther.clear();
            lineChartEventsAndOther.invalidate();
            Log.d(TAG, "setupEventsAndOtherChart: No dates in range, clearing chart.");
            return;
        }

        List<Entry> fallEntries = new ArrayList<>();
        List<Entry> sosEntries = new ArrayList<>();
        List<Entry> badMoodEntries = new ArrayList<>();
        List<Entry> noiseEntries = new ArrayList<>();

        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        for (int i = 0; i < datesInSelectedRange.size(); i++) {
            String date = datesInSelectedRange.get(i);
            try {
                labels.add(new SimpleDateFormat("MMM dd", Locale.getDefault()).format(sdf.parse(date)));
            } catch (ParseException e) {
                Log.e(TAG, "Error al parsear fecha para etiqueta de gráfico (Eventos y Otros): " + e.getMessage());
                labels.add(date);
            }

            fallEntries.add(new Entry(i, dailyFalls.getOrDefault(date, 0)));
            sosEntries.add(new Entry(i, dailySosAlerts.getOrDefault(date, 0)));
            badMoodEntries.add(new Entry(i, dailyBadMoods.getOrDefault(date, 0)));
            noiseEntries.add(new Entry(i, dailyAvgNoise.getOrDefault(date, 0f)));
        }
        Log.d(TAG, "setupEventsAndOtherChart: Fall Entries: " + fallEntries.toString());
        Log.d(TAG, "setupEventsAndOtherChart: SOS Entries: " + sosEntries.toString());
        Log.d(TAG, "setupEventsAndOtherChart: Bad Mood Entries: " + badMoodEntries.toString());
        Log.d(TAG, "setupEventsAndOtherChart: Noise Entries: " + noiseEntries.toString());


        // Configurar los conjuntos de datos (DataSet)
        LineDataSet fallDataSet = new LineDataSet(fallEntries, "Caídas");
        fallDataSet.setColor(ContextCompat.getColor(this, R.color.red500));
        fallDataSet.setCircleColor(ContextCompat.getColor(this, R.color.red500));
        fallDataSet.setLineWidth(2f);
        fallDataSet.setCircleRadius(3f);
        fallDataSet.setDrawCircleHole(false);
        fallDataSet.setValueTextSize(8f);
        fallDataSet.setValueTextColor(ContextCompat.getColor(this, R.color.textColorPrimary));

        LineDataSet sosDataSet = new LineDataSet(sosEntries, "Alertas SOS");
        sosDataSet.setColor(ContextCompat.getColor(this, R.color.orange500));
        sosDataSet.setCircleColor(ContextCompat.getColor(this, R.color.orange500));
        sosDataSet.setLineWidth(2f);
        sosDataSet.setCircleRadius(3f);
        sosDataSet.setDrawCircleHole(false);
        sosDataSet.setValueTextSize(8f);
        sosDataSet.setValueTextColor(ContextCompat.getColor(this, R.color.textColorPrimary));

        LineDataSet badMoodDataSet = new LineDataSet(badMoodEntries, "Ánimo Malo");
        badMoodDataSet.setColor(ContextCompat.getColor(this, R.color.blue500));
        badMoodDataSet.setCircleColor(ContextCompat.getColor(this, R.color.blue500));
        badMoodDataSet.setLineWidth(2f);
        badMoodDataSet.setCircleRadius(3f);
        badMoodDataSet.setDrawCircleHole(false);
        badMoodDataSet.setValueTextSize(8f);
        badMoodDataSet.setValueTextColor(ContextCompat.getColor(this, R.color.textColorPrimary));

        LineDataSet noiseDataSet = new LineDataSet(noiseEntries, "Ruido (dB)");
        noiseDataSet.setColor(ContextCompat.getColor(this, R.color.purple_500));
        noiseDataSet.setCircleColor(ContextCompat.getColor(this, R.color.purple_500));
        noiseDataSet.setLineWidth(2f);
        noiseDataSet.setCircleRadius(3f);
        noiseDataSet.setDrawCircleHole(false);
        noiseDataSet.setValueTextSize(8f);
        noiseDataSet.setValueTextColor(ContextCompat.getColor(this, R.color.textColorPrimary));


        dataSets.add(fallDataSet);
        dataSets.add(sosDataSet);
        dataSets.add(badMoodDataSet);
        dataSets.add(noiseDataSet);

        LineData data = new LineData(dataSets);
        lineChartEventsAndOther.setData(data);

        XAxis xAxis = lineChartEventsAndOther.getXAxis();
        xAxis.setValueFormatter(new IndexAxisValueFormatter(labels));
        xAxis.setLabelCount(labels.size(), true);
        xAxis.setGranularity(1f);
        xAxis.setLabelRotationAngle(-45);

        lineChartEventsAndOther.invalidate(); // Refrescar el gráfico
        Log.d(TAG, "setupEventsAndOtherChart: Chart invalidated.");
    }

    // Helper para obtener las fechas en el rango seleccionado, útil para las etiquetas del eje X
    private List<String> getDatesInSelectedRange() {
        List<String> dates = new ArrayList<>();
        List<String> selectedRanges = getSelectedDateRanges();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        if (selectedRanges.isEmpty()) {
            return dates; // Retorna lista vacía si no hay rangos seleccionados
        }

        // Obtener todas las fechas dentro de los rangos seleccionados y ordenarlas
        for (String range : selectedRanges) {
            String[] parts = range.split("_");
            if (parts.length == 2) {
                try {
                    Calendar start = Calendar.getInstance();
                    start.setTime(sdf.parse(parts[0]));
                    Calendar end = Calendar.getInstance();
                    end.setTime(sdf.parse(parts[1]));

                    Calendar tempCal = (Calendar) start.clone();
                    while (tempCal.compareTo(end) <= 0) {
                        if (!dates.contains(sdf.format(tempCal.getTime()))) { // Evitar duplicados si hay rangos superpuestos
                            dates.add(sdf.format(tempCal.getTime()));
                        }
                        tempCal.add(Calendar.DAY_OF_YEAR, 1);
                    }
                } catch (ParseException e) {
                    Log.e(TAG, "Error parsing date range for getDatesInSelectedRange: " + e.getMessage());
                }
            }
        }
        Collections.sort(dates); // Asegurar orden cronológico para el eje X
        Log.d(TAG, "getDatesInSelectedRange: Dates collected: " + dates.toString());
        return dates;
    }


    // Método para resetear/limpiar las estadísticas numéricas y los elementos del gráfico
    private void resetStatsUI() {
        tvStatFalls.setText("Caídas: 0");
        tvStatSosAlerts.setText("Alertas SOS: 0");
        tvStatBadMoods.setText("Ánimo Malo: 0");

        tvTempWeeklyAvg.setText("0.0°C");
        tvOxygenWeeklyAvg.setText("0.0%");
        tvFallsWeeklyCount.setText("0");
        tvSosAlertsWeeklyCount.setText("0");
        tvBadMoodsWeeklyCount.setText("0");
        tvNoiseWeeklyAvg.setText("0.0 dB");

        // Limpiar ambos LineCharts
        if (lineChartVitalSigns != null) {
            lineChartVitalSigns.clear();
            lineChartVitalSigns.invalidate();
        }
        if (lineChartEventsAndOther != null) {
            lineChartEventsAndOther.clear();
            lineChartEventsAndOther.invalidate();
        }
        Log.d(TAG, "resetStatsUI: UI has been reset.");
    }

    // Método para generar datos simulados para PDF si no hay datos reales
    private void generarDatosSimuladosYGuardar(String abueloRut, Abuelo abueloInfo, List<String> pdfContentLines, Map<String, Integer> eventCounts) {
        String nombre = abueloInfo != null ? abueloInfo.getNombre() : "Abuelo Desconocido";
        String apellido = abueloInfo != null ? abueloInfo.getApellido() : "";
        String rut = abueloInfo != null ? abueloInfo.getRut() : abueloRut != null ? abueloRut : "N/A";
        String edad = abueloInfo != null && abueloInfo.getEdad() != null ? String.valueOf(abueloInfo.getEdad()) : "N/A";
        String enfermedades = abueloInfo != null && abueloInfo.getEnfermedades() != null ? abueloInfo.getEnfermedades() : "N/A";

        pdfContentLines.add("--- Información del Abuelo (Simulada) ---");
        pdfContentLines.add("Nombre: " + nombre + " " + apellido);
        pdfContentLines.add("RUT: " + rut);
        pdfContentLines.add("Edad: " + edad);
        pdfContentLines.add("Enfermedades: " + enfermedades);
        pdfContentLines.add("");

        pdfContentLines.add("--- Datos de Sensores (Simulados) ---");
        pdfContentLines.add("Fecha, Hora, Temperatura, Oxígeno, Ruido, Caída, Ánimo");

        Random random = new Random();
        SimpleDateFormat sdfDate = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
        SimpleDateFormat sdfTime = new SimpleDateFormat("HH:mm:ss", Locale.getDefault());

        Calendar cal = Calendar.getInstance();
        List<String> selectedRanges = getSelectedDateRanges(); // Obtener rangos para simulación más precisa
        if (!selectedRanges.isEmpty()) {
            try {
                String[] firstRangeParts = selectedRanges.get(0).split("_");
                cal.setTime(sdfDate.parse(firstRangeParts[0]));
            } catch (ParseException e) {
                Log.e(TAG, "Error parsing date for PDF simulated data start: " + e.getMessage());
                cal.add(Calendar.DAY_OF_YEAR, -7); // Fallback si el parseo falla
            }
        } else {
            cal.add(Calendar.DAY_OF_YEAR, -7); // Por defecto, simular la última semana
        }

        for (int i = 0; i < 7; i++) { // Generar datos simulados para 7 días
            String date = sdfDate.format(cal.getTime());
            String simulatedAnimo = random.nextBoolean() ? "Bueno" : "Malo";

            pdfContentLines.add(date + ", " + sdfTime.format(cal.getTime()) + ", " +
                    String.format(Locale.getDefault(), "%.1f", 36.0 + random.nextFloat() * 2.0) + ", " +
                    String.format(Locale.getDefault(), "%.1f", 95.0 + random.nextFloat() * 4.0) + ", " +
                    String.format(Locale.getDefault(), "%.1f", 40.0 + random.nextFloat() * 20.0) + ", " +
                    (random.nextDouble() < 0.1 ? "Sí" : "No") + ", " +
                    simulatedAnimo
            );

            // Contar eventos simulados para las estadísticas del PDF
            if (random.nextDouble() < 0.1) {
                eventCounts.put("Caídas", eventCounts.get("Caídas") + 1);
            }
            if (random.nextDouble() < 0.05) {
                eventCounts.put("Alertas SOS", eventCounts.get("Alertas SOS") + 1);
            }
            if (random.nextDouble() < 0.03) {
                eventCounts.put("Batería Baja", eventCounts.get("Batería Baja") + 1);
            }
            if (simulatedAnimo.equalsIgnoreCase("Malo")) {
                eventCounts.put("Animo Malo", eventCounts.get("Ánimo Malo") + 1);
            }

            cal.add(Calendar.DAY_OF_YEAR, 1);
        }
        pdfContentLines.add(""); // Línea en blanco

        agregarEstadisticasYGuardarPDF(abueloInfo, pdfContentLines, eventCounts);
    }

    // Método para añadir estadísticas de eventos al PDF y luego guardar
    private void agregarEstadisticasYGuardarPDF(Abuelo abueloInfo, List<String> pdfContentLines, Map<String, Integer> eventCounts) {
        pdfContentLines.add("--- Estadísticas de Eventos en el Período Seleccionado ---");
        for (Map.Entry<String, Integer> entry : eventCounts.entrySet()) {
            pdfContentLines.add(entry.getKey() + ": " + entry.getValue() + " veces");
        }
        pdfContentLines.add("");

        guardarPdfEnArchivo(pdfContentLines);
    }


    private List<String> getSelectedDateRanges() {
        List<String> dateRanges = new ArrayList<>();
        Calendar calendar = Calendar.getInstance();
        SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());

        Calendar today = (Calendar) calendar.clone();
        today.set(Calendar.HOUR_OF_DAY, 0);
        today.set(Calendar.MINUTE, 0);
        today.set(Calendar.SECOND, 0);
        today.set(Calendar.MILLISECOND, 0);

        calendar.setFirstDayOfWeek(Calendar.MONDAY);
        calendar.setTime(today.getTime());
        while (calendar.get(Calendar.DAY_OF_WEEK) != Calendar.MONDAY) {
            calendar.add(Calendar.DAY_OF_YEAR, -1);
        }
        calendar.set(Calendar.HOUR_OF_DAY, 0);
        calendar.set(Calendar.MINUTE, 0);
        calendar.set(Calendar.SECOND, 0);
        calendar.set(Calendar.MILLISECOND, 0);

        Calendar weekCalc = (Calendar) calendar.clone();

        if (week1.isChecked()) {
            Calendar endOfWeek = (Calendar) weekCalc.clone();
            endOfWeek.add(Calendar.DAY_OF_YEAR, 6);
            dateRanges.add(sdf.format(weekCalc.getTime()) + "_" + sdf.format(endOfWeek.getTime()));
        }

        weekCalc.add(Calendar.DAY_OF_YEAR, -7);

        if (week2.isChecked()) {
            Calendar endOfWeek = (Calendar) weekCalc.clone();
            endOfWeek.add(Calendar.DAY_OF_YEAR, 6);
            dateRanges.add(sdf.format(weekCalc.getTime()) + "_" + sdf.format(endOfWeek.getTime()));
        }

        weekCalc.add(Calendar.DAY_OF_YEAR, -7);

        if (week3.isChecked()) {
            Calendar endOfWeek = (Calendar) weekCalc.clone();
            endOfWeek.add(Calendar.DAY_OF_YEAR, 6);
            dateRanges.add(sdf.format(weekCalc.getTime()) + "_" + sdf.format(endOfWeek.getTime()));
        }

        weekCalc.add(Calendar.DAY_OF_YEAR, -7);

        if (week4.isChecked()) {
            Calendar endOfWeek = (Calendar) weekCalc.clone();
            endOfWeek.add(Calendar.DAY_OF_YEAR, 6);
            dateRanges.add(sdf.format(weekCalc.getTime()) + "_" + sdf.format(endOfWeek.getTime()));
        }

        return dateRanges;
    }

    private boolean isDateInRange(String dateStr, List<String> dateRanges) {
        if (dateStr == null || dateStr.isEmpty() || dateRanges.isEmpty()) {
            return false;
        }

        try {
            SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd", Locale.getDefault());
            Calendar targetDate = Calendar.getInstance();
            targetDate.setTime(sdf.parse(dateStr));

            targetDate.set(Calendar.HOUR_OF_DAY, 0);
            targetDate.set(Calendar.MINUTE, 0);
            targetDate.set(Calendar.SECOND, 0);
            targetDate.set(Calendar.MILLISECOND, 0);

            for (String range : dateRanges) {
                String[] parts = range.split("_");
                if (parts.length != 2) {
                    Log.w(TAG, "Formato de rango de fecha inválido: " + range);
                    continue;
                }
                Calendar startDate = Calendar.getInstance();
                startDate.setTime(sdf.parse(parts[0]));
                startDate.set(Calendar.HOUR_OF_DAY, 0);
                startDate.set(Calendar.MINUTE, 0);
                startDate.set(Calendar.SECOND, 0);
                startDate.set(Calendar.MILLISECOND, 0);

                Calendar endDate = (Calendar) startDate.clone();
                endDate.add(Calendar.DAY_OF_YEAR, 6); // Lunes a Domingo

                if (targetDate.compareTo(startDate) >= 0 && targetDate.compareTo(endDate) <= 0) {
                    return true;
                }
            }
        } catch (ParseException e) {
            Log.e(TAG, "Error parseando fecha: " + dateStr, e);
        }
        return false;
    }

    private void guardarPdfEnArchivo(List<String> contentLines) {
        if (contentLines.isEmpty()) {
            Toast.makeText(this, "No hay datos para generar el PDF.", Toast.LENGTH_SHORT).show();
            return;
        }

        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    REQUEST_WRITE_STORAGE);
            return;
        }

        PdfDocument document = new PdfDocument();
        PdfDocument.PageInfo pageInfo = new PdfDocument.PageInfo.Builder(595, 842, 1).create(); // A4 size
        PdfDocument.Page page = document.startPage(pageInfo);
        Canvas canvas = page.getCanvas();
        Paint paint = new Paint();
        paint.setTextSize(10);
        paint.setColor(ContextCompat.getColor(this, android.R.color.black));

        int x = 30;
        int y = 30;
        int lineHeight = 12;

        for (String line : contentLines) {
            String[] words = line.split(" ");
            StringBuilder lineBuilder = new StringBuilder();
            for (String word : words) {
                if (paint.measureText(lineBuilder.toString() + " " + word) < pageInfo.getPageWidth() - 2 * x) {
                    lineBuilder.append(word).append(" ");
                } else {
                    canvas.drawText(lineBuilder.toString().trim(), x, y, paint);
                    y += lineHeight;
                    lineBuilder = new StringBuilder(word).append(" ");
                    if (y > pageInfo.getPageHeight() - 30) {
                        document.finishPage(page);
                        pageInfo = new PdfDocument.PageInfo.Builder(595, 842, document.getPages().size() + 1).create();
                        page = document.startPage(pageInfo);
                        canvas = page.getCanvas();
                        y = 30;
                        canvas.drawText("Continuación...", x, y, paint);
                        y += lineHeight;
                    }
                }
            }
            canvas.drawText(lineBuilder.toString().trim(), x, y, paint);
            y += lineHeight;

            if (y > pageInfo.getPageHeight() - 30) {
                document.finishPage(page);
                pageInfo = new PdfDocument.PageInfo.Builder(595, 842, document.getPages().size() + 1).create();
                page = document.startPage(pageInfo);
                canvas = page.getCanvas();
                y = 30;
            }
        }
        document.finishPage(page);

        String filename = "Historial_" + selectedAbueloRut + "_" + new SimpleDateFormat("yyyyMMdd_HHmmss", Locale.getDefault()).format(System.currentTimeMillis()) + ".pdf";
        File downloadsDir = getExternalFilesDir(null);

        if (downloadsDir == null) {
            Toast.makeText(this, "Error: No se pudo acceder al directorio de almacenamiento.", Toast.LENGTH_LONG).show();
            return;
        }

        File file = new File(downloadsDir, filename);

        try {
            FileOutputStream fos = new FileOutputStream(file);
            document.writeTo(fos);
            document.close();
            fos.close();
            Toast.makeText(this, "PDF descargado en " + file.getAbsolutePath(), Toast.LENGTH_LONG).show();
        } catch (IOException e) {
            Log.e(TAG, "Error al generar o guardar PDF: " + e.getMessage(), e);
            Toast.makeText(this, "Error al descargar PDF: " + e.getMessage(), Toast.LENGTH_LONG).show();
        }
    }


    private String safeCSV(String data) {
        if (data == null) {
            return "";
        }
        return data.replace("\n", " ").replace("\r", "");
    }

    private void regresarAMonitor() {
        Intent intent = new Intent(HistoryActivity.this, MonitorActivity.class);
        intent.putExtra("ID_USUARIO_LOGEADO", idUsuarioLogeado);
        intent.putExtra("TIPO_USUARIO_LOGEADO", tipoUsuarioLogeado);
        startActivity(intent);
        finish();
    }

    private void checkStoragePermission() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.WRITE_EXTERNAL_STORAGE)
                != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this,
                    new String[]{Manifest.permission.WRITE_EXTERNAL_STORAGE},
                    REQUEST_WRITE_STORAGE);
        }
    }

    @Override
    public void onRequestPermissionsResult(int requestCode, @NonNull String[] permissions, @NonNull int[] grantResults) {
        super.onRequestPermissionsResult(requestCode, permissions, grantResults);
        if (requestCode == REQUEST_WRITE_STORAGE) {
            if (grantResults.length > 0 && grantResults[0] == PackageManager.PERMISSION_GRANTED) {
                Toast.makeText(this, "Permiso de almacenamiento concedido. Intentando descarga de nuevo.", Toast.LENGTH_SHORT).show();
                descargarDatos();
            } else {
                Toast.makeText(this, "Permiso de almacenamiento denegado. No se podrán descargar los historiales.", Toast.LENGTH_LONG).show();
            }
        }
    }
}