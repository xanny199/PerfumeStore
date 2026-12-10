package sk.upjs.perfumestore.config;

import javafx.scene.control.*;
import javafx.scene.text.Text;
import sk.upjs.perfumestore.exception.LocalizedException;
import javafx.util.StringConverter;
import sk.upjs.perfumestore.product.Product;
import sk.upjs.perfumestore.user.DeliveryAddress;
import sk.upjs.perfumestore.user.UserAccount;

import java.math.BigDecimal;
import java.sql.Timestamp;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.text.MessageFormat;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.ResourceBundle;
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

    // Shows a translated enum value in a table cell, e.g. PENDING -> resources "status.PENDING"
    public static <T, E extends Enum<E>> void setupEnumColumn(TableColumn<T, E> column, ResourceBundle resources, String keyPrefix) {
        column.setCellFactory(cl -> new TableCell<>() {
            @Override
            protected void updateItem(E value, boolean empty) {
                super.updateItem(value, empty);

                setText(empty || value == null ? null : resources.getString(keyPrefix + value.name()));
            }
        });
    }

    public static <T> void setupStatusColumn(TableColumn<T, String> column, ResourceBundle resources) {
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
                        status.setText(resources.getString("employee.active"));
                        status.getStyleClass().add("active-status");
                    } else if (value.equals("false")) {
                        status.setText(resources.getString("employee.inactive"));
                        status.getStyleClass().add("inactive-status");
                    }

                    setGraphic(status);
                }
            }
        });
    }

    // value is a translation key: "stock.inactive", "stock.outOfStock" or "stock.inStock"
    public static <T> void setupStatusStockColumn(TableColumn<T, String> column, ResourceBundle resources) {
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
                        case "stock.inactive" -> status.getStyleClass().add("inactive-status");
                        case "stock.outOfStock" -> status.getStyleClass().add("out-off-stock");
                        case "stock.inStock" -> status.getStyleClass().add("active-status");
                    }

                    status.setText(resources.getString(value));

                    setGraphic(status);
                }
            }
        });
    }

    // Turns an exception from a service into a text in the current language
    public static String errorText(Exception e, ResourceBundle resources) {
        if (e instanceof LocalizedException localized) {
            Object[] args = Arrays.stream(localized.getArgs())
                    .map(arg -> arg instanceof Number ? arg.toString() : arg)
                    .toArray();
            return MessageFormat.format(resources.getString(localized.getKey()), args);
        }

        String message = e.getMessage();
        if (message != null && resources.containsKey(message)) {
            return resources.getString(message);
        }
        return message;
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
