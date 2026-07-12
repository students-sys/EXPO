module com.inventory {
    requires javafx.controls;
    requires javafx.fxml;

    opens com.inventory to javafx.fxml;
    opens com.inventory.controller to javafx.fxml;
    opens com.inventory.model to javafx.base;

    exports com.inventory;
    exports com.inventory.model;
    exports com.inventory.controller;
    exports com.inventory.service;
    exports com.inventory.util;
}
