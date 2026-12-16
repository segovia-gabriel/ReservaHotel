package com.segovia.reservahotel.models;

import java.time.LocalDate;
import java.time.LocalDateTime;

public class ReservaInfo {
    private int idReserva;
    private String clienteNombreCompleto;
    private LocalDate fechaInicio;
    private LocalDate fechaFin;
    private String estado;
    private double abono;
    private double precioTotal;
    private LocalDateTime llegadaReal;   // null = todavía no llegó
    private LocalDateTime salidaReal;    // null = todavía no se fue

    public ReservaInfo(int idReserva, String clienteNombreCompleto, LocalDate fechaInicio, LocalDate fechaFin, String estado, double abono, double precioTotal, LocalDateTime llegadaReal, LocalDateTime salidaReal) {
        this.idReserva = idReserva;
        this.clienteNombreCompleto = clienteNombreCompleto;
        this.fechaInicio = fechaInicio;
        this.fechaFin = fechaFin;
        this.estado = estado;
        this.abono = abono;
        this.precioTotal = precioTotal;
        this.llegadaReal = llegadaReal;
        this.salidaReal = salidaReal;
    }

    // Getters
    public int getIdReserva() { return idReserva; }
    public String getClienteNombreCompleto() { return clienteNombreCompleto; }
    public LocalDate getFechaInicio() { return fechaInicio; }
    public LocalDate getFechaFin() { return fechaFin; }
    public String getEstado() { return estado; }
    public double getAbono() { return abono; }
    public double getPrecioTotal() { return precioTotal; }
    public LocalDateTime getLlegadaReal() { return llegadaReal; }
    public LocalDateTime getSalidaReal() { return salidaReal; }

    // Se calcula con los datos de arriba, no se guarda en la base
    public String getEstadia() {
        if (salidaReal != null) return "Finalizada";
        if (llegadaReal != null) return "En el hotel";
        if (!"Confirmada".equals(estado)) return "-";          // pendiente o anulada: no hay estadía
        if (fechaFin.isBefore(LocalDate.now())) return "No se presentó";
        return "Esperando llegada";
    }
}
