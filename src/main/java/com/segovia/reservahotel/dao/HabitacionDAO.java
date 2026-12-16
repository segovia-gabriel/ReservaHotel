package com.segovia.reservahotel.dao;

import com.segovia.reservahotel.models.Habitacion;
import com.segovia.reservahotel.util.DBConnection;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

public class HabitacionDAO {

    public int contar() {
        String sql = "SELECT COUNT(*) FROM habitacion";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {
            if (rs.next()) {
                return rs.getInt(1);
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }

    public boolean insertar(Habitacion h) {
        String sql = "INSERT INTO habitacion (capacidad, tipoDeCama, caracteristicas, precio, estado) VALUES (?,?,?,?,?)";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, h.getCapacidad());
            ps.setString(2, h.getTipoDeCama());
            ps.setString(3, h.getCaracteristicas());
            ps.setDouble(4, h.getPrecio());
            ps.setString(5, h.getEstado());
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Habitacion> listar() {
        List<Habitacion> lista = new ArrayList<>();
        String sql = "SELECT * FROM habitacion";
        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                lista.add(mapearHabitacion(rs));
            }

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public boolean actualizar(Habitacion h) {
        String sql = "UPDATE habitacion SET capacidad=?, tipoDeCama=?, caracteristicas=?, precio=? WHERE idHabitacion=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, h.getCapacidad());
            ps.setString(2, h.getTipoDeCama());
            ps.setString(3, h.getCaracteristicas());
            ps.setDouble(4, h.getPrecio());
            ps.setInt(5, h.getIdHabitacion());
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean eliminar(int idHabitacion) {
        String sql = "DELETE FROM habitacion WHERE idHabitacion=?";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setInt(1, idHabitacion);
            return ps.executeUpdate() > 0;

        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public List<Habitacion> listarHabitacionesDisponibles(LocalDate fechaInicio, LocalDate fechaFin, String tipo) {
        List<Habitacion> lista = new ArrayList<>();
        // "? IS NULL OR ..." deja pasar todas las habitaciones cuando no se eligió un tipo
        String sql = "SELECT * FROM habitacion h WHERE (? IS NULL OR h.caracteristicas = ?) " +
                     "AND h.idHabitacion NOT IN (" +
                     "  SELECT rh.idHabitacion FROM reserva_habitacion rh " +
                     "  JOIN reserva r ON rh.idReserva = r.idReserva " +
                     "  WHERE r.estado != 'Anulada' AND (" +
                     "      r.fechaInicio <= ? AND r.fechaFin >= ?" +
                     "  )" +
                     ")";

        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {

            ps.setString(1, tipo);
            ps.setString(2, tipo);
            ps.setDate(3, Date.valueOf(fechaFin));
            ps.setDate(4, Date.valueOf(fechaInicio));

            ResultSet rs = ps.executeQuery();
            while (rs.next()) {
                lista.add(mapearHabitacion(rs));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    // Arma una Habitacion con la fila actual del ResultSet
    private Habitacion mapearHabitacion(ResultSet rs) throws SQLException {
        return new Habitacion(
                rs.getInt("idHabitacion"),
                rs.getInt("capacidad"),
                rs.getString("tipoDeCama"),
                rs.getString("caracteristicas"),
                rs.getDouble("precio"),
                rs.getString("estado")
        );
    }

    public void actualizarEstadosHabitacion() {
        String sqlSetLibres = "UPDATE habitacion SET estado = 'Libre'";

        // Reservada: reserva no anulada, que no terminó y sin salida registrada
        String sqlSetReservadas = "UPDATE habitacion h " +
                "JOIN reserva_habitacion rh ON h.idHabitacion = rh.idHabitacion " +
                "JOIN reserva r ON rh.idReserva = r.idReserva " +
                "SET h.estado = 'Reservada' " +
                "WHERE r.estado != 'Anulada' AND r.fechaFin >= CURDATE() AND r.salidaReal IS NULL";

        // Ocupada: reserva confirmada, el cliente llegó y todavía no se fue
        String sqlSetOcupadas = "UPDATE habitacion h " +
                "JOIN reserva_habitacion rh ON h.idHabitacion = rh.idHabitacion " +
                "JOIN reserva r ON rh.idReserva = r.idReserva " +
                "SET h.estado = 'Ocupada' " +
                "WHERE r.estado = 'Confirmada' AND r.llegadaReal IS NOT NULL AND r.salidaReal IS NULL";

        try (Connection con = DBConnection.getConnection();
             Statement stmt = con.createStatement()) {

            if (con == null) return;

            stmt.executeUpdate(sqlSetLibres);
            stmt.executeUpdate(sqlSetReservadas);
            stmt.executeUpdate(sqlSetOcupadas); // va al final: pisa a "Reservada" si corresponde

        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
}
