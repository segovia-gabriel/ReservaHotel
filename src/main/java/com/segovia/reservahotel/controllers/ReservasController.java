package com.segovia.reservahotel.controllers;

import com.segovia.reservahotel.dao.*;
import com.segovia.reservahotel.models.*;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Optional;

public class ReservasController {

    @FXML
    private TextField txtBuscar;
    @FXML
    private TableView<ReservaInfo> tablaReservas;
    @FXML
    private TableColumn<ReservaInfo, Integer> colIdReserva;
    @FXML
    private TableColumn<ReservaInfo, String> colCliente;
    @FXML
    private TableColumn<ReservaInfo, LocalDate> colFechaInicio;
    @FXML
    private TableColumn<ReservaInfo, LocalDate> colFechaFin;
    @FXML
    private TableColumn<ReservaInfo, String> colEstado;
    @FXML
    private TableColumn<ReservaInfo, String> colEstadia;
    @FXML
    private TableColumn<ReservaInfo, Double> colAbono;
    @FXML
    private TableColumn<ReservaInfo, Double> colPrecioTotal;

    @FXML
    private ComboBox<Cliente> cbCliente;
    @FXML
    private DatePicker dpInicio;
    @FXML
    private DatePicker dpFin;
    @FXML
    private TextField txtAbono;
    @FXML
    private ComboBox<String> cbTipoHabitacion;
    @FXML
    private ComboBox<Habitacion> cbHabitacion;
    @FXML
    private ListView<Habitacion> listHabitacionesSeleccionadas;

    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final HabitacionDAO habitacionDAO = new HabitacionDAO();
    private final ReservaDAO reservaDAO = new ReservaDAO();

    private ObservableList<ReservaInfo> listaReservas;
    private Usuario usuarioLogueado;

    public void setUsuarioLogueado(Usuario usuario) {
        this.usuarioLogueado = usuario;
    }

    @FXML
    public void initialize() {
        colIdReserva.setCellValueFactory(new PropertyValueFactory<>("idReserva"));
        colCliente.setCellValueFactory(new PropertyValueFactory<>("clienteNombreCompleto"));
        colFechaInicio.setCellValueFactory(new PropertyValueFactory<>("fechaInicio"));
        colFechaFin.setCellValueFactory(new PropertyValueFactory<>("fechaFin"));
        colEstado.setCellValueFactory(new PropertyValueFactory<>("estado"));
        colEstadia.setCellValueFactory(new PropertyValueFactory<>("estadia"));   // llama a getEstadia()
        colAbono.setCellValueFactory(new PropertyValueFactory<>("abono"));
        colPrecioTotal.setCellValueFactory(new PropertyValueFactory<>("precioTotal"));

        cargarTablaReservas();
        // Cada vez que se escribe una letra se vuelve a filtrar la tabla
        txtBuscar.textProperty().addListener((obs, viejo, nuevo) -> filtrarTabla(nuevo));
        cbCliente.setItems(FXCollections.observableArrayList(clienteDAO.listar()));

        cbTipoHabitacion.setItems(FXCollections.observableArrayList("Todos los tipos", "Estandar", "Lujo"));
        cbTipoHabitacion.setValue("Todos los tipos");
        // al cambiar el tipo solo se recarga la lista, sin borrar las habitaciones ya elegidas
        cbTipoHabitacion.valueProperty().addListener((obs, viejo, nuevo) -> cargarHabitacionesDisponibles());

        dpInicio.valueProperty().addListener((obs, oldVal, newVal) -> actualizarHabitacionesDisponibles());
        dpFin.valueProperty().addListener((obs, oldVal, newVal) -> actualizarHabitacionesDisponibles());
    }

    private String validarCampos() {
        StringBuilder errores = new StringBuilder();

        if (cbCliente.getValue() == null) {
            errores.append("Debe seleccionar un cliente.\n");
        }
        if (dpInicio.getValue() == null) {
            errores.append("Debe seleccionar una fecha de inicio.\n");
        }
        if (dpFin.getValue() == null) {
            errores.append("Debe seleccionar una fecha de fin.\n");
        }
        if (dpInicio.getValue() != null && dpFin.getValue() != null && dpFin.getValue().isBefore(dpInicio.getValue())) {
            errores.append("La fecha de fin no puede ser anterior a la fecha de inicio.\n");
        }
        // Una reserva es a futuro: la llegada puede ser hoy, pero nunca un día que ya pasó
        if (dpInicio.getValue() != null && dpInicio.getValue().isBefore(LocalDate.now())) {
            errores.append("La fecha de inicio no puede ser anterior a hoy.\n");
        }
        if (listHabitacionesSeleccionadas.getItems().isEmpty()) {
            errores.append("Debe añadir al menos una habitación a la reserva.\n");
        }

        try {
            double abono = txtAbono.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtAbono.getText());
            if (abono < 0) {
                errores.append("El abono no puede ser un número negativo.\n");
            }
        } catch (NumberFormatException e) {
            errores.append("El abono debe ser un número válido.\n");
        }

        return errores.toString();
    }

    @FXML
    private void onGuardarReserva() {
        if (usuarioLogueado == null) {
            mostrarAlerta(Alert.AlertType.ERROR, "Error Crítico", "No se ha podido identificar al usuario.");
            return;
        }

        String errores = validarCampos();
        if (!errores.isEmpty()) {
            mostrarAlerta(Alert.AlertType.WARNING, "Datos Inválidos", errores);
            return;
        }

        Cliente c = cbCliente.getValue();
        LocalDate fi = dpInicio.getValue();
        LocalDate ff = dpFin.getValue();
        double abono = txtAbono.getText().trim().isEmpty() ? 0 : Double.parseDouble(txtAbono.getText());

        long noches = ChronoUnit.DAYS.between(fi, ff);
        if (noches <= 0) {
            mostrarAlerta(Alert.AlertType.WARNING, "Fechas Inválidas", "La reserva debe ser de al menos una noche.");
            return;
        }

        // Se vuelve a controlar la disponibilidad antes de guardar
        List<Habitacion> libres = habitacionDAO.listarHabitacionesDisponibles(fi, ff, null);
        for (Habitacion h : listHabitacionesSeleccionadas.getItems()) {
            if (!libres.contains(h)) {
                listHabitacionesSeleccionadas.getItems().remove(h);
                cargarHabitacionesDisponibles();
                mostrarAlerta(Alert.AlertType.WARNING, "Habitación no disponible",
                        "La habitación " + h.getIdHabitacion() + " ya fue reservada para esas fechas. Se quitó de la lista: elija otra.");
                return;
            }
        }

        double precioTotal = 0;
        for (Habitacion h : listHabitacionesSeleccionadas.getItems()) {
            double precioBase = h.getPrecio();
            double recargo = "Lujo".equalsIgnoreCase(h.getCaracteristicas()) ? 1.25 : 1.0;
            precioTotal += (precioBase * noches * recargo);
        }
        // Redondeo a centavos
        precioTotal = Math.round(precioTotal * 100) / 100.0;

        // El abono no puede ser mayor al total de la reserva
        if (abono > precioTotal) {
            mostrarAlerta(Alert.AlertType.WARNING, "Abono Inválido",
                    "El abono no puede ser mayor al precio total (" + String.format("%.2f", precioTotal) + ").");
            return;
        }

        // Con cualquier abono la reserva queda confirmada; sin abono, pendiente
        String estado = (abono > 0) ? "Confirmada" : "Pendiente";

        Reserva r = new Reserva();
        r.setIdUsuario(usuarioLogueado.getIdUsuario());
        r.setIdCliente(c.getIdCliente());
        r.setFechaInicio(fi);
        r.setFechaFin(ff);
        r.setAbono(abono);
        r.setPrecioTotal(precioTotal);
        r.setEstado(estado);

        // Reserva y habitaciones en una sola transacción
        int idReservaGenerada = reservaDAO.insertar(r, listHabitacionesSeleccionadas.getItems());
        if (idReservaGenerada > 0) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Reserva Guardada", "La reserva ha sido guardada con éxito. Precio Total: " + String.format("$%.2f", precioTotal));
            cargarTablaReservas();
            onLimpiarFormulario();
        } else {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo guardar la reserva.");
        }
    }
    
    private void actualizarHabitacionesDisponibles() {       // al cambiar las fechas
        LocalDate inicio = dpInicio.getValue();
        LocalDate fin = dpFin.getValue();

        if (inicio != null && fin != null && !fin.isBefore(inicio)) {
            listHabitacionesSeleccionadas.getItems().clear();   // con otras fechas, la selección anterior ya no vale
        }
        cargarHabitacionesDisponibles();
    }

    private void cargarHabitacionesDisponibles() {
        LocalDate inicio = dpInicio.getValue();
        LocalDate fin = dpFin.getValue();

        if (inicio != null && fin != null && !fin.isBefore(inicio)) {
            String tipo = cbTipoHabitacion.getValue();
            if (tipo == null || tipo.startsWith("Todos")) {
                tipo = null;                                   // null = sin filtro
            }
            cbHabitacion.setItems(FXCollections.observableArrayList(habitacionDAO.listarHabitacionesDisponibles(inicio, fin, tipo)));
        } else {
            cbHabitacion.getItems().clear();
        }
    }

    private void cargarTablaReservas() {
        habitacionDAO.actualizarEstadosHabitacion();
        listaReservas = FXCollections.observableArrayList(reservaDAO.listarReservasInfo());
        tablaReservas.setItems(listaReservas);
        filtrarTabla(txtBuscar.getText());   // mantiene el filtro activo al recargar
    }

    private void filtrarTabla(String texto) {
        String buscado = texto == null ? "" : texto.trim().toLowerCase();
        if (buscado.isEmpty()) {
            tablaReservas.setItems(listaReservas);   // sin texto: se ve todo
            return;
        }
        ObservableList<ReservaInfo> filtradas = FXCollections.observableArrayList();
        for (ReservaInfo r : listaReservas) {
            // clienteNombreCompleto es "nombre apellido", así que sirve para ambos
            if (r.getClienteNombreCompleto().toLowerCase().contains(buscado)) {
                filtradas.add(r);
            }
        }
        tablaReservas.setItems(filtradas);
    }

    @FXML
    private void onAgregarHabitacion() {
        Habitacion h = cbHabitacion.getValue();
        if (h != null && !listHabitacionesSeleccionadas.getItems().contains(h)) {
            listHabitacionesSeleccionadas.getItems().add(h);
        }
    }

    @FXML
    private void onBorrarReserva() {
        ReservaInfo selectedReserva = tablaReservas.getSelectionModel().getSelectedItem();
        if (selectedReserva == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Ninguna Reserva Seleccionada", "Por favor, seleccione una reserva de la tabla para borrar.");
            return;
        }

        Optional<ButtonType> result = mostrarAlertaConfirmacion("Borrar Reserva",
                "¿Está seguro de que desea borrar permanentemente la reserva #" + selectedReserva.getIdReserva() + "?\n\nEsta acción no se puede deshacer.");

        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (reservaDAO.borrar(selectedReserva.getIdReserva())) {
                mostrarAlerta(Alert.AlertType.INFORMATION, "Reserva Borrada", "La reserva ha sido eliminada con éxito.");
                cargarTablaReservas();   // ya recalcula el estado de las habitaciones
            } else {
                mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo borrar la reserva.");
            }
        }
    }

    @FXML
    private void onConfirmarPago() {
        ReservaInfo selectedReserva = tablaReservas.getSelectionModel().getSelectedItem();
        if (selectedReserva == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Ninguna Reserva Seleccionada", "Por favor, seleccione una reserva de la tabla.");
            return;
        }

        if ("Confirmada".equalsIgnoreCase(selectedReserva.getEstado())) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Reserva Ya Confirmada", "Esta reserva ya está confirmada.");
            return;
        }

        // Se muestra cuánto falta y se pide el monto del abono
        // Redondeo a centavos
        double saldo = Math.round((selectedReserva.getPrecioTotal() - selectedReserva.getAbono()) * 100) / 100.0;
        TextInputDialog dialogo = new TextInputDialog();
        dialogo.setTitle("Confirmar Pago");
        dialogo.setHeaderText("Saldo pendiente: $" + String.format("%.2f", saldo));
        dialogo.setContentText("Monto del abono ($):");
        Optional<String> respuesta = dialogo.showAndWait();
        if (respuesta.isEmpty()) {
            return;   // el usuario canceló
        }

        double monto;
        try {
            // reemplazo la coma por punto para aceptar "1500,50" o "1500.50"
            monto = Double.parseDouble(respuesta.get().trim().replace(',', '.'));
        } catch (NumberFormatException e) {
            mostrarAlerta(Alert.AlertType.WARNING, "Monto Inválido", "Ingrese un número válido.");
            return;
        }
        if (monto <= 0) {
            mostrarAlerta(Alert.AlertType.WARNING, "Monto Inválido", "El abono debe ser mayor a cero.");
            return;
        }
        if (monto > saldo) {
            mostrarAlerta(Alert.AlertType.WARNING, "Monto Inválido", "El abono no puede superar el saldo pendiente ($" + String.format("%.2f", saldo) + ").");
            return;
        }

        if (reservaDAO.confirmarPago(selectedReserva.getIdReserva(), monto)) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Pago Confirmado", "Se registró el abono y la reserva quedó confirmada.");
            cargarTablaReservas();
        } else {
            mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo confirmar el pago de la reserva.");
        }
    }

    @FXML
    private void onRegistrarLlegada() {
        ReservaInfo sel = tablaReservas.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Ninguna Reserva Seleccionada", "Por favor, seleccione una reserva de la tabla.");
            return;
        }
        // Se revisa cada regla por separado para poder explicar el motivo
        if (!"Confirmada".equals(sel.getEstado())) {
            mostrarAlerta(Alert.AlertType.WARNING, "No se puede registrar la llegada", "La reserva tiene que estar confirmada (pagada).");
            return;
        }
        if (sel.getLlegadaReal() != null) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Llegada ya registrada", "Ya se registró la llegada de esta reserva.");
            return;
        }
        LocalDate hoy = LocalDate.now();
        if (hoy.isBefore(sel.getFechaInicio()) || hoy.isAfter(sel.getFechaFin())) {
            mostrarAlerta(Alert.AlertType.WARNING, "Fuera de fechas", "Hoy está fuera de las fechas de la reserva (" + sel.getFechaInicio() + " al " + sel.getFechaFin() + ").");
            return;
        }

        Optional<ButtonType> result = mostrarAlertaConfirmacion("Registrar Llegada", "¿Confirma que " + sel.getClienteNombreCompleto() + " llegó al hotel?");
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (reservaDAO.registrarLlegada(sel.getIdReserva())) {
                mostrarAlerta(Alert.AlertType.INFORMATION, "Llegada Registrada", "La habitación pasó a Ocupada.");
                cargarTablaReservas();
            } else {
                mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo registrar la llegada.");
            }
        }
    }

    @FXML
    private void onRegistrarSalida() {
        ReservaInfo sel = tablaReservas.getSelectionModel().getSelectedItem();
        if (sel == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Ninguna Reserva Seleccionada", "Por favor, seleccione una reserva de la tabla.");
            return;
        }
        if (sel.getLlegadaReal() == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "No se puede registrar la salida", "Primero hay que registrar la llegada del cliente.");
            return;
        }
        if (sel.getSalidaReal() != null) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Salida ya registrada", "Ya se registró la salida de esta reserva.");
            return;
        }

        Optional<ButtonType> result = mostrarAlertaConfirmacion("Registrar Salida", "¿Confirma que " + sel.getClienteNombreCompleto() + " se retiró del hotel?");
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (reservaDAO.registrarSalida(sel.getIdReserva())) {
                mostrarAlerta(Alert.AlertType.INFORMATION, "Salida Registrada",
                        "Se registró la salida. Las habitaciones quedan libres, salvo las que tengan otra reserva próxima (figuran como Reservadas).");
                cargarTablaReservas();
            } else {
                mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo registrar la salida.");
            }
        }
    }

    @FXML
    private void onAnularReserva() {
        ReservaInfo selectedReserva = tablaReservas.getSelectionModel().getSelectedItem();
        if (selectedReserva == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Ninguna Reserva Seleccionada", "Por favor, seleccione una reserva de la tabla.");
            return;
        }

        if ("Anulada".equalsIgnoreCase(selectedReserva.getEstado())) {
            mostrarAlerta(Alert.AlertType.INFORMATION, "Reserva Ya Anulada", "Esta reserva ya está anulada.");
            return;
        }
        // La consigna solo permite anular reservas pendientes
        if (!"Pendiente".equalsIgnoreCase(selectedReserva.getEstado())) {
            mostrarAlerta(Alert.AlertType.WARNING, "No se puede anular", "Solo se pueden anular reservas pendientes (sin pago). Esta reserva está " + selectedReserva.getEstado().toLowerCase() + ".");
            return;
        }

        Optional<ButtonType> result = mostrarAlertaConfirmacion("Anular Reserva", "¿Está seguro de que desea anular esta reserva?");
        if (result.isPresent() && result.get() == ButtonType.OK) {
            if (reservaDAO.anularReserva(selectedReserva.getIdReserva())) {
                mostrarAlerta(Alert.AlertType.INFORMATION, "Reserva Anulada", "La reserva ha sido anulada.");
                cargarTablaReservas();   // ya recalcula el estado de las habitaciones
            } else {
                mostrarAlerta(Alert.AlertType.ERROR, "Error", "No se pudo anular la reserva.");
            }
        }
    }

    @FXML
    private void onLimpiarFormulario() {
        cbCliente.setValue(null);
        dpInicio.setValue(null);
        dpFin.setValue(null);
        txtAbono.clear();
        listHabitacionesSeleccionadas.getItems().clear();
        tablaReservas.getSelectionModel().clearSelection();
        cbHabitacion.getItems().clear();
    }

    private void mostrarAlerta(Alert.AlertType type, String title, String message) {
        Alert alert = new Alert(type);
        alert.setTitle(title);
        if (type == Alert.AlertType.ERROR || type == Alert.AlertType.WARNING) {
            alert.setHeaderText("Por favor, corrija los siguientes errores:");
        } else {
            alert.setHeaderText(null); // No mostrar encabezado para información o éxito
        }
        alert.setContentText(message);
        alert.showAndWait();
    }

    private Optional<ButtonType> mostrarAlertaConfirmacion(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        return alert.showAndWait();
    }
}
