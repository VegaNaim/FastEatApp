package com.fasteatapp.viewmodel;

import android.content.Context;
import android.net.Uri;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.fasteatapp.model.CartItem;
import com.fasteatapp.model.MenuItem;
import com.fasteatapp.repository.MenuRepository;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

public class MenuViewModel extends ViewModel {

    private final MenuRepository menuRepository;
    private static final MutableLiveData<List<CartItem>> carritoLiveData = new MutableLiveData<>(new ArrayList<>());

    public MenuViewModel() {
        menuRepository = new MenuRepository();
    }

    public LiveData<List<MenuItem>> getMenu() {
        return menuRepository.getMenuLiveData();
    }

    // Sobrecarga compatible (10 min por defecto)
    public void registrarNuevoPlatillo(Context context, Uri imagenUri, String nombre, String descripcion, double precio, String categoria, MenuRepository.SubidaPlatilloCallback callback) {
        menuRepository.subirPlatilloConFoto(context, imagenUri, nombre, descripcion, precio, categoria, 10, callback);
    }

    public void registrarNuevoPlatillo(Context context, Uri imagenUri, String nombre, String descripcion, double precio, String categoria, int tiempoPreparacion, MenuRepository.SubidaPlatilloCallback callback) {
        menuRepository.subirPlatilloConFoto(context, imagenUri, nombre, descripcion, precio, categoria, tiempoPreparacion, callback);
    }

    // Sobrecarga compatible (10 min por defecto)
    public void actualizarPlatilloExistente(Context context, String idPlatillo, Uri nuevaImagenUri, String urlImagenActual,
                                            String nombre, String descripcion, double precio, String categoria, boolean disponible,
                                            MenuRepository.SubidaPlatilloCallback callback) {
        menuRepository.actualizarPlatillo(context, idPlatillo, nuevaImagenUri, urlImagenActual, nombre, descripcion, precio, categoria, 10, disponible, callback);
    }

    public void actualizarPlatilloExistente(Context context, String idPlatillo, Uri nuevaImagenUri, String urlImagenActual,
                                            String nombre, String descripcion, double precio, String categoria, int tiempoPreparacion, boolean disponible,
                                            MenuRepository.SubidaPlatilloCallback callback) {
        menuRepository.actualizarPlatillo(context, idPlatillo, nuevaImagenUri, urlImagenActual, nombre, descripcion, precio, categoria, tiempoPreparacion, disponible, callback);
    }

    public void eliminarPlatilloDeFirebase(String idPlatillo, MenuRepository.SubidaPlatilloCallback callback) {
        menuRepository.eliminarPlatillo(idPlatillo, callback);
    }

    public LiveData<List<CartItem>> getCarrito() {
        return carritoLiveData;
    }

    public void agregarAlCarrito(MenuItem producto) {
        List<CartItem> actual = carritoLiveData.getValue();
        if (actual == null) actual = new ArrayList<>();

        boolean encontrado = false;
        for (CartItem item : actual) {
            if (item.getMenuItemId().equals(producto.getId())) {
                item.setCantidad(item.getCantidad() + 1);
                encontrado = true;
                break;
            }
        }
        if (!encontrado) {
            actual.add(new CartItem(
                    producto.getId(),
                    producto.getNombre(),
                    producto.getPrecio(),
                    1,
                    producto.getTiempoPreparacion()
            ));
        }
        carritoLiveData.setValue(actual);
    }

    public void restarUnaUnidad(String menuItemId) {
        List<CartItem> actual = carritoLiveData.getValue();
        if (actual == null) return;

        Iterator<CartItem> it = actual.iterator();
        while (it.hasNext()) {
            CartItem item = it.next();
            if (item.getMenuItemId().equals(menuItemId)) {
                if (item.getCantidad() > 1) {
                    item.setCantidad(item.getCantidad() - 1);
                } else {
                    it.remove();
                }
                break;
            }
        }
        carritoLiveData.setValue(actual);
    }

    public void eliminarDelCarrito(String menuItemId) {
        List<CartItem> actual = carritoLiveData.getValue();
        if (actual == null) return;

        Iterator<CartItem> it = actual.iterator();
        while (it.hasNext()) {
            CartItem item = it.next();
            if (item.getMenuItemId().equals(menuItemId)) {
                it.remove();
                break;
            }
        }
        carritoLiveData.setValue(actual);
    }

    public void vaciarCarrito() {
        carritoLiveData.setValue(new ArrayList<>());
    }

    public double calcularTotal() {
        List<CartItem> actual = carritoLiveData.getValue();
        if (actual == null) return 0.0;
        double total = 0.0;
        for (CartItem item : actual) {
            total += item.getSubtotal();
        }
        return total;
    }
}