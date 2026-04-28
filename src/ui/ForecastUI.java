package smartspend.ui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import smartspend.model.User;
import smartspend.service.ForecastingService;

import java.sql.SQLException;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ForecastUI {

    private static final Logger logger = Logger.getLogger(ForecastUI.class.getName());

    private final User currentUser;
    private final ForecastingService forecastingService;

    public ForecastUI(User currentUser) {
        this.currentUser = currentUser;
        this.forecastingService = new ForecastingService(new TransactionDAO());
    }

    public void show(Stage stage) {
        stage.setTitle("SmartSpend - Expense Forecasting");

        Label titleLabel = new Label("Expense Forecasting");
        titleLabel.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        TextArea forecastArea = new TextArea();
        forecastArea.setEditable(false);
        forecastArea.setPrefHeight(300);

        Button generateForecastBtn = new Button("Generate Forecast");
        Button backButton = new Button("Back to Dashboard");

        HBox buttonBox = new HBox(10);
        buttonBox.getChildren().addAll(generateForecastBtn, backButton);

        // Layout
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.getChildren().addAll(
            titleLabel,
            new Label("This feature predicts your next month's expenses based on your transaction history."),
            forecastArea,
            buttonBox
        );

        // Event handlers
        generateForecastBtn.setOnAction(e -> generateForecast(forecastArea));

        backButton.setOnAction(e -> {
            DashboardUI dashboard = new DashboardUI(currentUser);
            dashboard.show(stage);
        });

        Scene scene = new Scene(layout, 600, 500);
        stage.setScene(scene);
        stage.show();
    }

    private void generateForecast(TextArea forecastArea) {
        try {
            double predictedExpense = forecastingService.predictNextMonthExpense(currentUser.getId());

            StringBuilder forecast = new StringBuilder();
            forecast.append("Expense Forecast for Next Month\n");
            forecast.append("================================\n\n");
            forecast.append("Predicted Monthly Expense: ₹").append(String.format("%.2f", predictedExpense)).append("\n\n");

            forecast.append("Forecasting Method:\n");
            forecast.append("- Uses moving average of last 3 months\n");
            forecast.append("- Combines with linear trend analysis\n");
            forecast.append("- Weights: 40% moving average, 60% trend\n\n");

            forecast.append("Recommendation:\n");
            if (predictedExpense > 0) {
                forecast.append("Based on your spending pattern, plan your budget accordingly.\n");
                forecast.append("Consider setting aside ₹").append(String.format("%.2f", predictedExpense))
                       .append(" for next month's expenses.\n");
            } else {
                forecast.append("No expense history available for forecasting.\n");
                forecast.append("Start adding transactions to get accurate predictions.\n");
            }

            forecastArea.setText(forecast.toString());

        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error generating forecast", e);
            showError("Failed to generate forecast: " + e.getMessage());
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}