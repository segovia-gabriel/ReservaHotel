package com.segovia.reservahotel.dao;

import com.segovia.reservahotel.models.Habitacion;
import com.segovia.reservahotel.models.HistorialOcupacion;
import com.segovia.reservahotel.models.Reserva;
import com.segovia.reservahotel.models.ReservaHabitacion;
import com.segovia.reservahotel.models.ReservaInfo;
import com.segovia.reservahotel.util.DBConnection;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReservaDAO {

    public int contarActivas() {
        String sql = "SELECT COUNT(*) FROM reserva WHERE estado = 'Confirmada' OR estado = 'Pendiente'";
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

    // Guarda la reserva y sus habitaciones en una sola transacción
    public int insertar(Reserva r, List<Habitacion> habitaciones) {
        String sql = "INSERT INTO reserva (idUsuario, idCliente, fechaInicio, fechaFin, estado, abono, precioTotal) VALUES (?,?,?,?,?,?,?)";
        ReservaHabitacionDAO reservaHabitacionDAO = new ReservaHabitacionDAO();
        Connection con = null;
        try {
            con = DBConnection.getConnection();
            if (con == null) return -1;
            con.setAutoCommit(false);

            int idReserva;
            try (PreparedStatement ps = con.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
                ps.setInt(1, r.getIdUsuario());
                ps.setInt(2, r.getIdCliente());
                ps.setDate(3, Date.valueOf(r.getFechaInicio()));
                ps.setDate(4, Date.valueOf(r.getFechaFin()));
                ps.setString(5, r.getEstado());
                ps.setDouble(6, r.getAbono());
                ps.setDouble(7, r.getPrecioTotal());
                ps.executeUpdate();

                ResultSet rs = ps.getGeneratedKeys();
                if (!rs.next()) {
                    con.rollback();
                    return -1;
                }
                idReserva = rs.getInt(1);
            }

            for (Habitacion h : habitaciones) {
                if (!reservaHabitacionDAO.insertar(con, new ReservaHabitacion(idReserva, h.getIdHabitacion()))) {
                    con.rollback();   // si falla una habitación se deshace todo
                    return -1;
                }
            }
            con.commit();
            return idReserva;

        } catch (SQLException e) {
            e.printStackTrace();
            if (con != null) {
                try {
                    con.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            return -1;
        } finally {
            if (con != null) {
                try {
                    con.setAutoCommit(true);
                    con.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public boolean borrar(int idReserva) {
        String sqlDeleteHabitaciones = "DELETE FROM reserva_habitacion WHERE idReserva = ?";
        String sqlDeleteReserva = "DELETE FROM reserva WHERE idReserva = ?";
        Connection con = null;
        try {
            con = DBConnection.getConnection();
            if (con == null) return false;

            con.setAutoCommit(false);

            try (PreparedStatement psHab = con.prepareStatement(sqlDeleteHabitaciones)) {
                psHab.setInt(1, idReserva);
                psHab.executeUpdate();
            }

            try (PreparedStatement psRes = con.prepareStatement(sqlDeleteReserva)) {
                psRes.setInt(1, idReserva);
                int filasAfectadas = psRes.executeUpdate();
                if (filasAfectadas > 0) {
                    con.commit();
                    return true;
                }
            }

            con.rollback();
            return false;

        } catch (SQLException e) {
            e.printStackTrace();
            if (con != null) {
                try {
                    con.rollback();
                } catch (SQLException ex) {
                    ex.printStackTrace();
                }
            }
            return false;
        } finally {
            if (con != null) {
                try {
                    con.setAutoCommit(true);
                    con.close();
                } catch (SQLException e) {
                    e.printStackTrace();
                }
            }
        }
    }

    public List<HistorialOcupacion> historialPorCliente(int idCliente) {
        List<HistorialOcupacion> lista = new ArrayList<>();
        // Solo clientes habituales y solo estadías con llegada registrada (ocuparon de verdad)
        String sql = "SELECT h.idHabitacion, h.tipoDeCama, h.capacidad, h.caracteristicas, " +
                     "CONCAT(c.nombre, ' ', c.apellido) AS cliente, r.llegadaReal, r.salidaReal " +
                     "FROM reserva r " +
                     "JOIN clientes c ON r.idCliente = c.idCliente " +
                     "JOIN reserva_habitacion rh ON r.idReserva = rh.idReserva " +
                     "JOIN habitacion h ON rh.idHabitacion = h.idHabitacion " +
                     "WHERE c.idCliente = ? AND c.tipo = 'Habitual' AND r.llegadaReal IS NOT NULL " +
                     "ORDER BY r.llegadaReal DESC, h.idHabitacion";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idCliente);
            try (ResultSet rs = ps.executeQuery()) {
                while (rs.next()) {
                    Timestamp salida = rs.getTimestamp("salidaReal");   // puede ser null
                    lista.add(new HistorialOcupacion(
                            rs.getInt("idHabitacion"),
                            rs.getString("tipoDeCama"),
                            rs.getInt("capacidad"),
                            rs.getString("caracteristicas"),
                            rs.getString("cliente"),
                            rs.getTimestamp("llegadaReal").toLocalDateTime(),
                            salida == null ? null : salida.toLocalDateTime()));
                }
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public List<ReservaInfo> listarReservasInfo() {
        List<ReservaInfo> lista = new ArrayList<>();
        String sql = "SELECT r.idReserva, CONCAT(c.nombre, ' ', c.apellido) AS cliente, " +
                     "r.fechaInicio, r.fechaFin, r.estado, r.abono, r.precioTotal, " +
                     "r.llegadaReal, r.salidaReal " +
                     "FROM reserva r " +
                     "JOIN clientes c ON r.idCliente = c.idCliente " +
                     "ORDER BY r.fechaInicio DESC";

        try (Connection con = DBConnection.getConnection();
             Statement st = con.createStatement();
             ResultSet rs = st.executeQuery(sql)) {

            while (rs.next()) {
                Timestamp llegada = rs.getTimestamp("llegadaReal");   // puede ser null
                Timestamp salida = rs.getTimestamp("salidaReal");
                lista.add(new ReservaInfo(
                        rs.getInt("idReserva"),
                        rs.getString("cliente"),
                        rs.getDate("fechaInicio").toLocalDate(),
                        rs.getDate("fechaFin").toLocalDate(),
                        rs.getString("estado"),
                        rs.getDouble("abono"),
                        rs.getDouble("precioTotal"),
                        llegada == null ? null : llegada.toLocalDateTime(),
                        salida == null ? null : salida.toLocalDateTime()
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return lista;
    }

    public boolean confirmarPago(int idReserva, double monto) {
        // Solo reservas pendientes y sin que el abono supere el total
        String sql = "UPDATE reserva SET abono = abono + ?, estado = 'Confirmada' " +
                     "WHERE idReserva = ? AND estado = 'Pendiente' AND ROUND(abono + ?, 2) <= precioTotal";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setDouble(1, monto);
            ps.setInt(2, idReserva);
            ps.setDouble(3, monto);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public boolean anularReserva(int idReserva) {
        // Solo se pueden anular reservas pendientes (sin pago)
        String sql = "UPDATE reserva SET estado = 'Anulada' WHERE idReserva = ? AND estado = 'Pendiente'";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReserva);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // El cliente llegó: solo si la reserva está pagada, no tiene llegada
    // registrada y hoy está dentro de sus fechas
    public boolean registrarLlegada(int idReserva) {
        String sql = "UPDATE reserva SET llegadaReal = NOW() " +
                     "WHERE idReserva = ? AND estado = 'Confirmada' AND llegadaReal IS NULL " +
                     "AND CURDATE() BETWEEN fechaInicio AND fechaFin";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReserva);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    // El cliente se fue: solo si llegó antes y todavía no se registró la salida
    public boolean registrarSalida(int idReserva) {
        String sql = "UPDATE reserva SET salidaReal = NOW() " +
                     "WHERE idReserva = ? AND llegadaReal IS NOT NULL AND salidaReal IS NULL";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, idReserva);
            return ps.executeUpdate() > 0;
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return false;
    }

    public int anularReservasPendientesAntiguas(int diasAntiguedad) {
        String sql = "UPDATE reserva SET estado = 'Anulada' " +
                     "WHERE estado = 'Pendiente' AND fechaCreacion < NOW() - INTERVAL ? DAY";
        try (Connection con = DBConnection.getConnection();
             PreparedStatement ps = con.prepareStatement(sql)) {
            ps.setInt(1, diasAntiguedad);
            return ps.executeUpdate();
        } catch (SQLException e) {
            e.printStackTrace();
        }
        return 0;
    }
}
