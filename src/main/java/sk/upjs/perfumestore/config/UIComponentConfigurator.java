package sk.upjs.perfumestore.config;

import javafx.scene.control.*;
import javafx.scene.text.Text;
import javafx.util.StringConverter;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.user.DeliveryAddress;
import sk.upjs.perfumestore.user.UserAccount;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;
import java.util.function.Function;

public class UIComponentConfigurator {
    public static <T> void setupCombox(ComboBox<T> comboBox, Function<T, String> nameProvider) {
        comboBox.setCellFactory(cb -> new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);

                setText(empty || item == null ? null : nameProvider.apply(item));
            }
        });

        comboBox.setButtonCell(new ListCell<>() {
            @Override
            protected void updateItem(T item, boolean empty) {
                super.updateItem(item, empty);

                setText(item == null ? comboBox.getPromptText() : nameProvider.apply(item));
            }
        });
    }

    public static void setupComboBoxConvert(ComboBox<DeliveryAddress> comboBox) {
        comboBox.setConverter(new StringConverter<>() {
            @Override
            public String toString(DeliveryAddress address) {
                if (address == null) return "";
                return address.street() + ", " + address.city() + " (" + address.country() + ")";
            }

            @Override
            public DeliveryAddress fromString(String s) {
                return null;
            }
        });
    }

    public static <T> void setupMoneyColumn(TableColumn<T, BigDecimal> column) {
        column.setCellFactory(cl -> new TableCell<>() {
            @Override
            protected void updateItem(BigDecimal value, boolean empty) {
                super.updateItem(value, empty);

                setText(empty || value == null ? null : String.format("%.2f €", value));
            }
        });
    }

    public static <T> void setupVolumeColumn(TableColumn<T, Integer> column) {
        column.setCellFactory(cl -> new TableCell<>() {
            @Override
            protected void updateItem(Integer value, boolean empty) {
                super.updateItem(value, empty);

                setText(empty || value == null ? null : value + " ML");
            }
        });
    }

    public static <T> void setupDateColumn(TableColumn<T, Timestamp> column) {
        column.setCellFactory(cl -> new TableCell<>() {

            DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

            @Override
            protected void updateItem(Timestamp date, boolean empty) {
                super.updateItem(date, empty);

                setText(empty || date == null ? null : date.toLocalDateTime().format(formatter));
            }
        });
    }

    public static <T> void setupOffsetDateColumn(TableColumn<T, OffsetDateTime> column) {
        column.setCellFactory(cl -> new TableCell<>() {
            private final DateTimeFormatter formatter =
                    DateTimeFormatter.ofPattern("dd.MM.yyyy HH:mm");

            @Override
            protected void updateItem(OffsetDateTime date, boolean empty) {
                super.updateItem(date, empty);

                setText(empty || date == null
                        ? null
                        : date.atZoneSameInstant(ZoneId.systemDefault()).format(formatter));
            }
        });
    }

    public static <T> void setupStatusColumn(TableColumn<T, String> column) {
        column.setCellFactory(cl -> new TableCell<>() {

            private final Text status = new Text();

            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);

                if(empty || value == null) {
                    setGraphic(null);
                } else {
                    status.getStyleClass().removeAll("active-status", "inactive-status");

                    if (value.equals("true")) {
                        status.setText("ACTIVE");
                        status.getStyleClass().add("active-status");
                    } else if (value.equals("false")) {
                        status.setText("INACTIVE");
                        status.getStyleClass().add("inactive-status");
                    }

                    setGraphic(status);
                }
            }
        });
    }

    public static <T> void setupStatusStockColumn(TableColumn<T, String> column) {
        column.setCellFactory(cl -> new TableCell<>() {
            private final Text status = new Text();

            @Override
            protected void updateItem(String value, boolean empty) {
                super.updateItem(value, empty);

                if (empty) {
                    setGraphic(null);
                } else {
                    status.getStyleClass().removeAll("active-status", "inactive-status", "out-off-stock");

                    switch (value) {
                        case "Inactive" -> status.getStyleClass().add("inactive-status");
                        case "Out off stock" -> status.getStyleClass().add("out-off-stock");
                        case "In stock" -> status.getStyleClass().add("active-status");
                    }

                    status.setText(value);

                    setGraphic(status);
                }
            }
        });
    }

    public static Alert createAlert(Alert.AlertType type) {
        Alert alert = new Alert(type);
        DialogPane dialogPane = alert.getDialogPane();
        dialogPane.getStylesheets().add(UIComponentConfigurator.class
                .getResource("/sk/upjs/perfumestore/css/style.css")
                .toExternalForm());

        dialogPane.getStyleClass().add("app-alert");

        return alert;
    }
}
