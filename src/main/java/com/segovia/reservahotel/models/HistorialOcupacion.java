package com.segovia.reservahotel.models;

import java.time.LocalDateTime;

// Una fila del reporte: una habitación que ocupó un cliente, en una estadía
public class HistorialOcupacion {
    private int idHabitacion;
    private String tipoDeCama;
    private int capacidad;
    private String caracteristicas;
    private String cliente;
    private LocalDateTime ingreso;
    private LocalDateTime egreso;   // null = todavía está en el hotel

    public HistorialOcupacion(int idHabitacion, String tipoDeCama, int capacidad, String caracteristicas,
                              String cliente, LocalDateTime ingreso, LocalDateTime egreso) {
        this.idHabitacion = idHabitacion;
        this.tipoDeCama = tipoDeCama;
        this.capacidad = capacidad;
        this.caracteristicas = caracteristicas;
        this.cliente = cliente;
        this.ingreso = ingreso;
        this.egreso = egreso;
    }

    public int getIdHabitacion() { return idHabitacion; }
    public String getTipoDeCama() { return tipoDeCama; }
    public int getCapacidad() { return capacidad; }
    public String getCaracteristicas() { return caracteristicas; }
    public String getCliente() { return cliente; }
    public LocalDateTime getIngreso() { return ingreso; }
    public LocalDateTime getEgreso() { return egreso; }

    // Texto para la tabla: fecha y hora sin la "T" que pone Java
    public String getIngresoTexto() {
        return ingreso.toString().replace('T', ' ');
    }

    // Si todavía no se fue, se muestra "En curso"
    public String getEgresoTexto() {
        return egreso == null ? "En curso" : egreso.toString().replace('T', ' ');
    }
}
