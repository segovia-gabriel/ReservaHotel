package com.segovia.reservahotel.dao;

import com.segovia.reservahotel.models.ReservaHabitacion;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;

public class ReservaHabitacionDAO {

    // Usa la conexión de ReservaDAO para formar parte de la misma transacción
    public boolean insertar(Connection con, ReservaHabitacion rh) throws SQLException {
        String sql = "INSERT INTO reserva_habitacion (idReserva, idHabitacion) VALUES (?, ?)";
        try (PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, rh.getIdReserva());
            ps.setInt(2, rh.getIdHabitacion());
            return ps.executeUpdate() > 0;
        }
    }
}
