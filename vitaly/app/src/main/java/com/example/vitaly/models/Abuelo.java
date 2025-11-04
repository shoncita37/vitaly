package com.example.vitaly.models;

import com.google.firebase.database.IgnoreExtraProperties;
import java.util.HashMap;
import java.util.Map;

@IgnoreExtraProperties
public class Abuelo {
    private String rut;
    private String nombre;
    private String apellido;
    private Integer edad; // CAMBIADO DE 'int' a 'Integer'
    private String enfermedades;
    private String fotoUrl;

    private Double temperatura;
    private Double oxigeno;
    private Double ruido;
    private Boolean caidas;

    private Map<String, Boolean> familiaresAsignados;
    private Map<String, Boolean> cuidadoresAsignados;

    // ✅ NUEVOS CAMPOS para el estado de ánimo
    private String estadoAnimoActual; // Para mostrar el último estado rápidamente
    // Historial de estado de ánimo: clave externa es timestamp, valor es un mapa con detalles
    private Map<String, Map<String, Object>> historialEstadoAnimo;

    public Abuelo() {
        this.familiaresAsignados = new HashMap<>();
        this.cuidadoresAsignados = new HashMap<>();
        // ✅ Inicializar los nuevos mapas
        this.historialEstadoAnimo = new HashMap<>();
    }

    // CONSTRUCTOR ACTUALIZADO para usar 'Integer'
    public Abuelo(String rut, String nombre, String apellido, Integer edad, String enfermedades, String fotoUrl) {
        this.rut = rut;
        this.nombre = nombre;
        this.apellido = apellido;
        this.edad = edad;
        this.enfermedades = enfermedades;
        this.fotoUrl = fotoUrl;
        this.familiaresAsignados = new HashMap<>();
        this.cuidadoresAsignados = new HashMap<>();
        // ✅ Inicializar los nuevos mapas
        this.historialEstadoAnimo = new HashMap<>();
    }

    // --- Getters y Setters ---
    public String getRut() { return rut; }
    public void setRut(String rut) { this.rut = rut; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }

    public Integer getEdad() { return edad; }
    public void setEdad(Integer edad) { this.edad = edad; }

    public String getEnfermedades() { return enfermedades; }
    public void setEnfermedades(String enfermedades) { this.enfermedades = enfermedades; }
    public String getFotoUrl() { return fotoUrl; }
    public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }
    public Double getTemperatura() { return temperatura; }
    public void setTemperatura(Double temperatura) { this.temperatura = temperatura; }
    public Double getOxigeno() { return oxigeno; }
    public void setOxigeno(Double oxigeno) { this.oxigeno = oxigeno; }
    public Double getRuido() { return ruido; }
    public void setRuido(Double ruido) { this.ruido = ruido; }
    public Boolean getCaidas() { return caidas; }
    public void setCaidas(Boolean caidas) { this.caidas = caidas; }
    public Map<String, Boolean> getFamiliaresAsignados() { return familiaresAsignados; }
    public void setFamiliaresAsignados(Map<String, Boolean> familiaresAsignados) { this.familiaresAsignados = familiaresAsignados; }
    public Map<String, Boolean> getCuidadoresAsignados() { return cuidadoresAsignados; }
    public void setCuidadoresAsignados(Map<String, Boolean> cuidadoresAsignados) { this.cuidadoresAsignados = cuidadoresAsignados; }

    // ✅ Getters y Setters para estadoAnimoActual
    public String getEstadoAnimoActual() {
        return estadoAnimoActual;
    }
    public void setEstadoAnimoActual(String estadoAnimoActual) {
        this.estadoAnimoActual = estadoAnimoActual;
    }

    // ✅ Getter y Setter para historialEstadoAnimo
    public Map<String, Map<String, Object>> getHistorialEstadoAnimo() {
        return historialEstadoAnimo;
    }
    public void setHistorialEstadoAnimo(Map<String, Map<String, Object>> historialEstadoAnimo) {
        this.historialEstadoAnimo = historialEstadoAnimo;
    }
}