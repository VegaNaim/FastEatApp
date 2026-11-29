package com.fasteatapp.model;

import com.google.firebase.Timestamp;
import java.io.Serializable;
import java.util.List;

public class Orden implements Serializable {
    private String id;
    private String usuario_id;
    private List<CartItem> items;
    private double total;
    private String estatus; // "recibido", "preparando", "listo", "entregado"
    private Timestamp timestamp;
    private String fcm_token;
    private long inicioPreparacionMillis;
    private int tiempoEstimadoMinutos;

    // Constructor vacío requerido por Cloud Firestore
    public Orden() {
    }

    public Orden(String id, String usuario_id, List<CartItem> items, double total, String estatus, Timestamp timestamp, String fcm_token) {
        this.id = id;
        this.usuario_id = usuario_id;
        this.items = items;
        this.total = total;
        this.estatus = estatus;
        this.timestamp = timestamp;
        this.fcm_token = fcm_token;
        this.inicioPreparacionMillis = 0L;
        this.tiempoEstimadoMinutos = 0;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }

    public String getUsuario_id() { return usuario_id; }
    public void setUsuario_id(String usuario_id) { this.usuario_id = usuario_id; }

    public List<CartItem> getItems() { return items; }
    public void setItems(List<CartItem> items) { this.items = items; }

    public double getTotal() { return total; }
    public void setTotal(double total) { this.total = total; }

    public String getEstatus() { return estatus; }
    public void setEstatus(String estatus) { this.estatus = estatus; }

    public Timestamp getTimestamp() { return timestamp; }
    public void setTimestamp(Timestamp timestamp) { this.timestamp = timestamp; }

    public String getFcm_token() { return fcm_token; }
    public void setFcm_token(String fcm_token) { this.fcm_token = fcm_token; }

    public long getInicioPreparacionMillis() { return inicioPreparacionMillis; }
    public void setInicioPreparacionMillis(long inicioPreparacionMillis) { this.inicioPreparacionMillis = inicioPreparacionMillis; }

    public int getTiempoEstimadoMinutos() { return tiempoEstimadoMinutos; }
    public void setTiempoEstimadoMinutos(int tiempoEstimadoMinutos) { this.tiempoEstimadoMinutos = tiempoEstimadoMinutos; }
}