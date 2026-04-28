package smartspend;

import javafx.application.Application;
import javafx.stage.Stage;
import smartspend.ui.LoginUI;

public class SmartSpendApp extends Application {

    @Override
    public void start(Stage primaryStage) {
        LoginUI loginUI = new LoginUI();
        loginUI.show(primaryStage);
    }

    public static void main(String[] args) {
        launch(args);
    }
}