package com.vetcare.ui;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import com.vetcare.domain.AppointmentServiceItem;
import com.vetcare.domain.VeterinaryService;
import com.vetcare.service.ServiceCatalog;

import javafx.geometry.Insets;
import javafx.scene.control.*;
import javafx.scene.layout.GridPane;
import javafx.scene.layout.VBox;

public final class ServiceSelectionDialog {

    private static final BigDecimal MAX_PRICE =
            new BigDecimal("99999999.99");

    private ServiceSelectionDialog() {
    }

    public static Optional<List<AppointmentServiceItem>> show(
            ServiceCatalog catalog) {

        return show(catalog, List.of(), false);
    }

    public static Optional<List<AppointmentServiceItem>> show(
            ServiceCatalog catalog,
            List<AppointmentServiceItem> previous,
            boolean estimate) {

        List<VeterinaryService> services = catalog.findActive();

        var saved = new java.util.HashMap<
                Long, AppointmentServiceItem>();

        for (var item : previous) {
            saved.put(item.serviceId(), item);
        }

        if (previous.stream().anyMatch(item ->
                services.stream().noneMatch(service ->
                    service.getId() == item.serviceId()))) {

            Alerts.error(
                "Un servicio del presupuesto ya no esta activo. "
                + "Revise los servicios antes de continuar.");
        }

        if (services.isEmpty()) {
            Alerts.error("No hay servicios activos disponibles");
            return Optional.empty();
        }

        Dialog<List<AppointmentServiceItem>> dialog = new Dialog<>();

        dialog.setTitle(estimate
                ? "VetCare - Presupuesto"
                : "VetCare - Servicios y cobro");
        dialog.setHeaderText(
                "Seleccione los servicios e indique sus precios");

        ButtonType charge = new ButtonType(
                estimate ? "Guardar presupuesto" : "Confirmar cobro",
                ButtonBar.ButtonData.OK_DONE);

        dialog.getDialogPane().getButtonTypes()
                .addAll(charge, ButtonType.CANCEL);

        GridPane grid = new GridPane();

        grid.setHgap(15);
        grid.setVgap(10);
        grid.setPadding(new Insets(10));

        grid.add(new Label("Servicio"), 0, 0);
        grid.add(new Label("Precio unitario B/."), 1, 0);
        grid.add(new Label("Cantidad"), 2, 0);
        grid.add(new Label("Subtotal"), 3, 0);

        List<TextField> prices = new ArrayList<>();
        List<Spinner<Integer>> quantities = new ArrayList<>();
        List<Label> subtotals = new ArrayList<>();

        Label total = new Label("Total: B/. 0.00");
        Label warning = new Label();

        warning.setStyle("-fx-text-fill: #b91c1c;");

        total.setStyle(
                "-fx-font-size: 22px; "
                + "-fx-font-weight: bold; "
                + "-fx-text-fill: #1c6b5b;");

        var chargeButton = dialog.getDialogPane()
                .lookupButton(charge);

        chargeButton.setDisable(true);

        Runnable recalculate = () -> {

            BigDecimal amount = BigDecimal.ZERO;
            boolean hasItems = false;
            boolean valid = true;

            for (int i = 0; i < quantities.size(); i++) {

                int quantity = quantities.get(i).getValue();

                if (quantity == 0) {
                    subtotals.get(i).setText("B/. 0.00");
                    continue;
                }

                hasItems = true;

                try {

                    BigDecimal price = readPrice(
                            prices.get(i).getText());

                    BigDecimal subtotal = price.multiply(
                            BigDecimal.valueOf(quantity));

                    subtotals.get(i).setText(
                            "B/. " + subtotal.toPlainString());

                    amount = amount.add(subtotal);

                } catch (IllegalArgumentException e) {

                    valid = false;

                    subtotals.get(i).setText("Precio invalido");
                }
            }

            if (amount.compareTo(MAX_PRICE) > 0) {
                valid = false;
            }

            total.setText(valid
                    ? "Total: B/. " + amount.setScale(2).toPlainString()
                    : "Total: pendiente de corregir");

            warning.setText(valid
                    ? ""
                    : "Verifique los precios y el importe total.");

            chargeButton.setDisable(!hasItems || !valid);
        };

        for (int i = 0; i < services.size(); i++) {

            VeterinaryService service = services.get(i);

            var oldItem = saved.get(service.getId());

            TextField price = new TextField(
                    oldItem == null
                    ? service.getPrice().toPlainString()
                    : oldItem.unitPrice().toPlainString());

            price.setPrefWidth(120);
            price.setPromptText("0.00");

            Spinner<Integer> quantity =
                    new Spinner<>(0, 100, oldItem == null ? 0 : oldItem.quantity());

            quantity.setEditable(false);
            quantity.setPrefWidth(90);

            Label subtotal = new Label("B/. 0.00");

            prices.add(price);
            quantities.add(quantity);
            subtotals.add(subtotal);

            grid.add(new Label(service.getName()), 0, i + 1);
            grid.add(price, 1, i + 1);
            grid.add(quantity, 2, i + 1);
            grid.add(subtotal, 3, i + 1);

            price.textProperty().addListener(
                    (obs, oldValue, newValue) ->
                            recalculate.run());

            quantity.valueProperty().addListener(
                    (obs, oldValue, newValue) ->
                            recalculate.run());
        }

        ScrollPane scroll = new ScrollPane(grid);

        scroll.setFitToWidth(true);
        scroll.setPrefViewportHeight(400);

        Label instructions = new Label(
                "Puede modificar el precio de cada servicio "
                + "para esta atencion.");

        instructions.setWrapText(true);

        VBox content = new VBox(
                15, instructions, scroll, warning, total);

        content.setPadding(new Insets(12));

        dialog.getDialogPane().setContent(content);
        dialog.getDialogPane().setPrefWidth(780);

        dialog.setResultConverter(button -> {

            if (button != charge) {
                return null;
            }

            List<AppointmentServiceItem> items =
                    new ArrayList<>();

            for (int i = 0; i < services.size(); i++) {

                int quantity = quantities.get(i).getValue();

                if (quantity > 0) {

                    VeterinaryService service = services.get(i);

                    items.add(new AppointmentServiceItem(
                            service.getId(),
                            service.getName(),
                            quantity,
                            readPrice(prices.get(i).getText())));
                }
            }

            return List.copyOf(items);
        });

        recalculate.run();

        return dialog.showAndWait();
    }

    private static BigDecimal readPrice(String value) {

        String clean = value.trim().replace(',', '.');

        if (!clean.matches("[0-9]+(\\.[0-9]{1,2})?")) {
            throw new IllegalArgumentException("Precio invalido");
        }

        BigDecimal price = new BigDecimal(clean);

        if (price.signum() < 0
                || price.compareTo(MAX_PRICE) > 0) {

            throw new IllegalArgumentException("Precio invalido");
        }

        return price.setScale(2);
    }
}