module it.urgence {
    requires javafx.controls;
    requires javafx.fxml;
    requires java.sql;
    requires com.fasterxml.jackson.databind;
    requires com.fasterxml.jackson.datatype.jsr310;

    // FXMLLoader deve poter creare i controller tramite riflessione
    opens it.urgence.controller to javafx.fxml;
    // Jackson deve poter leggere e scrivere gli attributi privati del modello
    opens it.urgence.model to com.fasterxml.jackson.databind;

    exports it.urgence;
}