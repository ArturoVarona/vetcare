
package com.vetcare.ui;

import java.io.File;
import java.time.LocalDate;
import java.util.logging.Level;
import java.util.logging.Logger;

import com.vetcare.exception.BusinessRule;
import com.vetcare.report.ReportExporter;
import com.vetcare.report.ReportExporterFactory;
import com.vetcare.report.ReportFormat;
import com.vetcare.service.ReportData;
import com.vetcare.service.ReportService;
import com.vetcare.util.Dates;

import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.stage.FileChooser;

public class ReportsController {

    private static final Logger LOGGER =
            Logger.getLogger(ReportsController.class.getName());

    private static final double COLUMN_WIDTH = 170;

    private enum ReportType {

        APPOINTMENTS_BY_PERIOD(
                "Citas por período", "citas-por-periodo", true),

        PETS_BY_OWNER(
                "Mascotas por dueño", "mascotas-por-dueno", false),

        REVENUE_BY_SERVICE(
                "Ingresos por servicio", "ingresos-por-servicio", true);

        private final String label;
        private final String fileName;
        private final boolean usesPeriod;

        ReportType(String label, String fileName, boolean usesPeriod) {
            this.label = label;
            this.fileName = fileName;
            this.usesPeriod = usesPeriod;
        }
    }

    @FXML private ComboBox<ReportType> cmbReport;
    @FXML private DatePicker dpFrom;
    @FXML private DatePicker dpTo;
    @FXML private ComboBox<ReportFormat> cmbFormat;
    @FXML private Button btnExport;
    @FXML private Label lblSummary;
    @FXML private TableView<String[]> reportTable;

    private final ReportService reportService;

    private ReportData currentReport;
    private ReportType currentType;

    public ReportsController(ReportService reportService) {
        this.reportService = reportService;
    }

    @FXML
    private void initialize() {

        cmbReport.setConverter(Converters.of(type -> type.label));
        cmbReport.getItems().setAll(ReportType.values());
        cmbReport.setValue(ReportType.APPOINTMENTS_BY_PERIOD);

        cmbReport.valueProperty().addListener(
                (obs, oldType, type) -> updatePeriodAvailability(type));

        cmbFormat.setConverter(Converters.of(ReportFormat::name));
        cmbFormat.getItems().setAll(ReportFormat.values());
        cmbFormat.setValue(ReportFormat.CSV);

        LocalDate firstOfMonth = Dates.today().withDayOfMonth(1);

        dpFrom.setValue(firstOfMonth);
        dpTo.setValue(firstOfMonth.plusMonths(1).minusDays(1));

        Tables.setUp(
                reportTable,
                "Genera un reporte para ver los resultados");

        btnExport.setDisable(true);

        updatePeriodAvailability(cmbReport.getValue());
    }

    @FXML
    private void onGenerate() {

        Alerts.run(() -> {

            ReportType type = cmbReport.getValue();

            if (type == null) {
                throw new BusinessRule(
                        "Elija el reporte que quiere generar");
            }

            ReportData data = switch (type) {

                case APPOINTMENTS_BY_PERIOD ->
                    reportService.appointmentsByPeriod(
                            dpFrom.getValue(), dpTo.getValue());

                case PETS_BY_OWNER ->
                    reportService.petsByOwner();

                case REVENUE_BY_SERVICE ->
                    reportService.revenueByService(
                            dpFrom.getValue(), dpTo.getValue());
            };

            show(data, type);
        });
    }

    @FXML
    private void onExport() {

        Alerts.run(() -> {

            if (currentReport == null) {
                throw new BusinessRule(
                        "Primero genere el reporte");
            }

            ReportFormat format = cmbFormat.getValue();

            FileChooser chooser = new FileChooser();

            chooser.setTitle("Guardar reporte");

            chooser.setInitialFileName(
                    currentType.fileName + "."
                            + format.name().toLowerCase());

            File target = chooser.showSaveDialog(
                    reportTable.getScene().getWindow());

            if (target == null) {
                return;
            }

            try {
                ReportExporter exporter =
                        ReportExporterFactory.create(format);

                exporter.export(
                        currentReport.toExportRows(),
                        target.toPath());

                Alerts.info(
                        "Reporte exportado en:\n"
                                + target.getAbsolutePath());

            } catch (Exception e) {

                LOGGER.log(Level.WARNING,
                        "No se pudo exportar el reporte: {0}",
                        e.getClass().getSimpleName());

                Alerts.error(
                        "No se pudo guardar el archivo. "
                                + "Revise la ruta o pruebe con otro formato.");
            }
        });
    }

    private void show(ReportData data, ReportType type) {

        reportTable.getColumns().clear();

        for (int i = 0; i < data.headers().size(); i++) {

            final int columnIndex = i;

            TableColumn<String[], String> column =
                    new TableColumn<>(data.headers().get(i));

            column.setPrefWidth(COLUMN_WIDTH);

            column.setCellValueFactory(cell ->
                    new ReadOnlyStringWrapper(
                            columnIndex < cell.getValue().length
                                    ? cell.getValue()[columnIndex]
                                    : ""));

            reportTable.getColumns().add(column);
        }

        reportTable.setItems(
                FXCollections.observableArrayList(data.rows()));

        currentReport = data;
        currentType = type;

        btnExport.setDisable(false);

        lblSummary.setText(
                data.title() + ": " + data.rows().size() + " filas");
    }

    private void updatePeriodAvailability(ReportType type) {

        boolean usesPeriod = type != null && type.usesPeriod;

        dpFrom.setDisable(!usesPeriod);
        dpTo.setDisable(!usesPeriod);
    }
}
