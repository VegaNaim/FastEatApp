package com.fasteatapp.viewmodel;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.fasteatapp.model.Orden;
import com.fasteatapp.repository.OrdenRepository;

import java.util.List;

public class OrdenViewModel extends ViewModel {

    private final OrdenRepository ordenRepository;

    public OrdenViewModel() {
        ordenRepository = new OrdenRepository();
    }

    public LiveData<List<Orden>> getOrdenesActivas() {
        return ordenRepository.getOrdenesActivasLiveData();
    }

    public void enviarOrden(Orden orden, OrdenRepository.OperacionCallback callback) {
        ordenRepository.crearOrden(orden, callback);
    }

    // Sobrecarga compatible
    public void cambiarEstatus(String ordenId, String nuevoEstatus) {
        ordenRepository.actualizarEstatusOrden(ordenId, nuevoEstatus);
    }

    // Inicia el temporizador de preparación usando los platillos de la orden
    public void cambiarEstatus(Orden orden, String nuevoEstatus) {
        ordenRepository.actualizarEstatusOrden(orden, nuevoEstatus);
    }
}