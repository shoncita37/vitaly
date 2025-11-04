package com.example.vitaly.models;

import com.google.firebase.database.IgnoreExtraProperties;

@IgnoreExtraProperties
public class Familiar {
    private String rut; // RUT ahora es la clave principal en DB
    private String nombre;
    private String apellido;
    private String telefono;
    private String correo;
    private String parentesco;
    private String fotoUrl;
    // No necesitamos el UID aquí si el RUT es la clave primaria en el nodo /familiares


    public Familiar() {
        this.fotoUrl = "android.resource://com.example.vitaly/drawable/default_familiar";
    }

    // ✅ Constructor actualizado: Ahora NO recibe fcmToken como parámetro
    public Familiar(String rut, String nombre, String apellido, String telefono, String correo, String parentesco, String fotoUrl) {
        this.rut = rut;
        this.nombre = nombre;
        this.apellido = apellido;
        this.telefono = telefono;
        this.correo = correo;
        this.parentesco = parentesco;
        this.fotoUrl = (fotoUrl == null || fotoUrl.isEmpty()) ? "android.resource://com.example.vitaly/drawable/default_familiar" : fotoUrl;
        // this.fcmToken = fcmToken; // Eliminado
    }

    // --- Getters y Setters ---
    public String getRut() { return rut; }
    public void setRut(String rut) { this.rut = rut; }
    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }
    public String getApellido() { return apellido; }
    public void setApellido(String apellido) { this.apellido = apellido; }
    public String getTelefono() { return telefono; }
    public void setTelefono(String telefono) { this.telefono = telefono; }
    public String getCorreo() { return correo; }
    public void setCorreo(String correo) { this.correo = correo; }
    public String getParentesco() { return parentesco; }
    public void setParentesco(String parentesco) { this.parentesco = parentesco; }
    public String getFotoUrl() { return fotoUrl; }
    public void setFotoUrl(String fotoUrl) { this.fotoUrl = fotoUrl; }

    // ✅ ELIMINADO: Getter para fcmToken
    /*
    public String getFcmToken() {
        return fcmToken;
    }
    public void setFcmToken(String fcmToken) { this.fcmToken = fcmToken; }
    */

    @Override
    public String toString() {
        return nombre + " " + apellido + " (" + parentesco + ")";
    }
}