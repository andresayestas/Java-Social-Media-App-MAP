module socialnetwork {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;

    opens ui to javafx.fxml, javafx.graphics;
    opens domain to javafx.base;

    exports ui;
    exports domain;
    exports service;
    exports repository;
    exports util.paging;
    exports validators;
    exports util.observer;
}