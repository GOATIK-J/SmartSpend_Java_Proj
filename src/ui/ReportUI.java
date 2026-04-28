package smartspend.ui;

import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.FileChooser;
import javafx.stage.Stage;
import smartspend.model.User;
import smartspend.service.ReportService;

import java.io.File;
import java.io.IOException;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.logging.Level;
import java.util.logging.Logger;

public class ReportUI {

    private static final Logger logger = Logger.getLogger(ReportUI.class.getName());

    private final User currentUser;
    private final ReportService reportService;

    public ReportUI(User currentUser) {
        this.currentUser = currentUser;
        this.reportService = new ReportService(new TransactionDAO(), new BudgetDAO());
    }

    public void show(Stage stage) {
        stage.setTitle("SmartSpend - Reports");

        // Month/Year selection
        ComboBox<Integer> yearComboBox = new ComboBox<>();
        int currentYear = LocalDate.now().getYear();
        for (int i = currentYear - 5; i <= currentYear + 1; i++) {
            yearComboBox.getItems().add(i);
        }
        yearComboBox.setValue(currentYear);

        ComboBox<String> monthComboBox = new ComboBox<>();
        monthComboBox.getItems().addAll(
            "January", "February", "March", "April", "May", "June",
            "July", "August", "September", "October", "November", "December"
        );
        monthComboBox.setValue(java.time.Month.from(java.time.LocalDate.now()).name());

        Button generateReportBtn = new Button("Generate Monthly Report");
        Button exportCsvBtn = new Button("Export to CSV");
        Button backButton = new Button("Back to Dashboard");

        TextArea reportArea = new TextArea();
        reportArea.setEditable(false);
        reportArea.setPrefHeight(400);

        HBox selectionBox = new HBox(10);
        selectionBox.getChildren().addAll(
            new Label("Year:"), yearComboBox,
            new Label("Month:"), monthComboBox,
            generateReportBtn, exportCsvBtn
        );

        // Layout
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.getChildren().addAll(
            new Label("Reports"),
            selectionBox,
            reportArea,
            backButton
        );

        // Event handlers
        generateReportBtn.setOnAction(e -> {
            int year = yearComboBox.getValue();
            int month = monthComboBox.getItems().indexOf(monthComboBox.getValue()) + 1;
            generateMonthlyReport(year, month, reportArea);
        });

        exportCsvBtn.setOnAction(e -> {
            int year = yearComboBox.getValue();
            int month = monthComboBox.getItems().indexOf(monthComboBox.getValue()) + 1;
            exportToCSV(year, month, stage);
        });

        backButton.setOnAction(e -> {
            DashboardUI dashboard = new DashboardUI(currentUser);
            dashboard.show(stage);
        });

        Scene scene = new Scene(layout, 800, 600);
        stage.setScene(scene);
        stage.show();
    }

    private void generateMonthlyReport(int year, int month, TextArea reportArea) {
        try {
            String report = reportService.generateMonthlySummary(currentUser.getId(), year, month);
            reportArea.setText(report);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error generating report", e);
            showError("Failed to generate report: " + e.getMessage());
        }
    }

    private void exportToCSV(int year, int month, Stage stage) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Save Report");
        fileChooser.setInitialFileName("monthly_report_" + year + "_" + String.format("%02d", month) + ".csv");
        fileChooser.getExtensionFilters().add(
            new FileChooser.ExtensionFilter("CSV Files", "*.csv")
        );

        File file = fileChooser.showSaveDialog(stage);
        if (file != null) {
            try {
                reportService.exportMonthlyReportToCSV(currentUser.getId(), year, month, file.getAbsolutePath());
                showInfo("Report exported successfully to " + file.getName());
            } catch (SQLException | IOException e) {
                logger.log(Level.SEVERE, "Error exporting report", e);
                showError("Failed to export report: " + e.getMessage());
            }
        }
    }

    private void showError(String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle("Error");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    private void showInfo(String message) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle("Success");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }
}