// En com.example.vitaly.models/Alerta.java
package com.example.vitaly.models;

public class Alerta {
    private String id;
    private String rutAbuelo; // O el ID del abuelo al que pertenece la alerta
    private String tipoAlerta; // Ej: "Caída", "Medicación Olvidada", "Salida de Zona"
    private long fechaHora;    // Timestamp de la alerta
    private String mensaje;    // Descripción breve de la alerta
    private boolean leida;     // Para saber si el familiar/cuidador ya la vio

    public Alerta() {
        // Constructor vacío requerido por Firebase Realtime Database
    }

    public Alerta(String id, String rutAbuelo, String tipoAlerta, long fechaHora, String mensaje, boolean leida) {
        this.id = id;
        this.rutAbuelo = rutAbuelo;
        this.tipoAlerta = tipoAlerta;
        this.fechaHora = fechaHora;
        this.mensaje = mensaje;
        this.leida = leida;
    }

    // --- Getters y Setters ---
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = id;
    }

    public String getRutAbuelo() {
        return rutAbuelo;
    }

    public void setRutAbuelo(String rutAbuelo) {
        this.rutAbuelo = rutAbuelo;
    }

    public String getTipoAlerta() {
        return tipoAlerta;
    }

    public void setTipoAlerta(String tipoAlerta) {
        this.tipoAlerta = tipoAlerta;
    }

    public long getFechaHora() {
        return fechaHora;
    }

    public void setFechaHora(long fechaHora) {
        this.fechaHora = fechaHora;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public boolean isLeida() {
        return leida;
    }

    public void setLeida(boolean leida) {
        this.leida = leida;
    }
}