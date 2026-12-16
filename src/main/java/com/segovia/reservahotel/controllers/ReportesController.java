package com.segovia.reservahotel.controllers;

import com.segovia.reservahotel.dao.ClienteDAO;
import com.segovia.reservahotel.dao.ReservaDAO;
import com.segovia.reservahotel.models.Cliente;
import com.segovia.reservahotel.models.HistorialOcupacion;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;

import java.util.List;

public class ReportesController {

    @FXML private ComboBox<Cliente> cbCliente;
    @FXML private TableView<HistorialOcupacion> tablaHistorial;
    @FXML private TableColumn<HistorialOcupacion, Integer> colHabitacion;
    @FXML private TableColumn<HistorialOcupacion, String> colTipoCama;
    @FXML private TableColumn<HistorialOcupacion, Integer> colCapacidad;
    @FXML private TableColumn<HistorialOcupacion, String> colCaracteristicas;
    @FXML private TableColumn<HistorialOcupacion, String> colCliente;
    @FXML private TableColumn<HistorialOcupacion, String> colIngreso;
    @FXML private TableColumn<HistorialOcupacion, String> colEgreso;
    @FXML private Label lblResumen;

    private final ClienteDAO clienteDAO = new ClienteDAO();
    private final ReservaDAO reservaDAO = new ReservaDAO();

    @FXML
    public void initialize() {
        colHabitacion.setCellValueFactory(new PropertyValueFactory<>("idHabitacion"));
        colTipoCama.setCellValueFactory(new PropertyValueFactory<>("tipoDeCama"));
        colCapacidad.setCellValueFactory(new PropertyValueFactory<>("capacidad"));
        colCaracteristicas.setCellValueFactory(new PropertyValueFactory<>("caracteristicas"));
        colCliente.setCellValueFactory(new PropertyValueFactory<>("cliente"));
        colIngreso.setCellValueFactory(new PropertyValueFactory<>("ingresoTexto"));   // getIngresoTexto()
        colEgreso.setCellValueFactory(new PropertyValueFactory<>("egresoTexto"));     // getEgresoTexto()

        // Solo los clientes habituales van al selector
        for (Cliente c : clienteDAO.listar()) {
            if ("Habitual".equalsIgnoreCase(c.getTipo())) {
                cbCliente.getItems().add(c);
            }
        }
    }

    @FXML
    private void onGenerarReporte() {
        Cliente cliente = cbCliente.getValue();
        if (cliente == null) {
            mostrarAlerta(Alert.AlertType.WARNING, "Cliente no seleccionado", "Seleccione un cliente habitual.");
            return;
        }

        List<HistorialOcupacion> historial = reservaDAO.historialPorCliente(cliente.getIdCliente());
        tablaHistorial.setItems(FXCollections.observableArrayList(historial));

        if (historial.isEmpty()) {
            lblResumen.setText("Este cliente todavía no tiene habitaciones ocupadas.");
        } else {
            lblResumen.setText("Total de habitaciones ocupadas: " + historial.size());
        }
    }

    private void mostrarAlerta(Alert.AlertType tipo, String titulo, String mensaje) {
        Alert alert = new Alert(tipo);
        alert.setTitle(titulo);
        alert.setHeaderText(null);
        alert.setContentText(mensaje);
        alert.showAndWait();
    }
}
