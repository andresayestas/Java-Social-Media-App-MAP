package ui;

import javafx.application.Application;

/**
 * Helper launcher class that starts the JavaFX application without requiring
 * explicit module-path VM arguments in the IDE.
 */
public class StartApplicationLauncher {

    /**
     * Application entry point delegating startup to JavaFX.
     *
     * @param args command line arguments
     */
    public static void main(String[] args) {
        Application.launch(ui.StartApplication.class, args);
    }
}