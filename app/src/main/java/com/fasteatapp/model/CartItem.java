package com.fasteatapp.model;

import java.io.Serializable;

public class CartItem implements Serializable {
    private String menuItemId;
    private String nombre;
    private double precioUnitario;
    private int cantidad;
    private int tiempoPreparacion = 10;

    // Constructor vacío requerido por Cloud Firestore
    public CartItem() {
    }

    // Constructor compatible (asigna 10 min por defecto)
    public CartItem(String menuItemId, String nombre, double precioUnitario, int cantidad) {
        this(menuItemId, nombre, precioUnitario, cantidad, 10);
    }

    public CartItem(String menuItemId, String nombre, double precioUnitario, int cantidad, int tiempoPreparacion) {
        this.menuItemId = menuItemId;
        this.nombre = nombre;
        this.precioUnitario = precioUnitario;
        this.cantidad = cantidad;
        this.tiempoPreparacion = tiempoPreparacion > 0 ? tiempoPreparacion : 10;
    }

    public double getSubtotal() {
        return precioUnitario * cantidad;
    }

    public String getMenuItemId() { return menuItemId; }
    public void setMenuItemId(String menuItemId) { this.menuItemId = menuItemId; }

    public String getNombre() { return nombre; }
    public void setNombre(String nombre) { this.nombre = nombre; }

    public double getPrecioUnitario() { return precioUnitario; }
    public void setPrecioUnitario(double precioUnitario) { this.precioUnitario = precioUnitario; }

    public int getCantidad() { return cantidad; }
    public void setCantidad(int cantidad) { this.cantidad = cantidad; }

    public int getTiempoPreparacion() { return tiempoPreparacion > 0 ? tiempoPreparacion : 10; }
    public void setTiempoPreparacion(int tiempoPreparacion) { this.tiempoPreparacion = tiempoPreparacion > 0 ? tiempoPreparacion : 10; }
}