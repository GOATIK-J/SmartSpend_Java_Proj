package smartspend.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import smartspend.dao.BudgetDAO;
import smartspend.dao.TransactionDAO;
import smartspend.model.User;
import smartspend.service.ForecastingService;
import smartspend.service.ReportService;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.logging.Level;
import java.util.logging.Logger;

public class DashboardUI {

    private static final Logger logger = Logger.getLogger(DashboardUI.class.getName());

    private final User currentUser;
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final BudgetDAO budgetDAO = new BudgetDAO();
    private final ForecastingService forecastingService = new ForecastingService(transactionDAO);
    private final ReportService reportService = new ReportService(transactionDAO, budgetDAO);

    // UI components for updating
    private Label totalIncomeLabel;
    private Label totalExpensesLabel;
    private Label remainingBudgetLabel;
    private Label forecastLabel;
    private TextArea monthlySummaryArea;

    public DashboardUI(User currentUser) {
        this.currentUser = currentUser;
    }

    public void show(Stage stage) {
        stage.setTitle("SmartSpend - Dashboard");

        // Sidebar navigation
        VBox sidebar = createSidebar(stage);

        // Main content
        VBox mainContent = createMainContent();

        // Layout
        BorderPane root = new BorderPane();
        root.setLeft(sidebar);
        root.setCenter(mainContent);

        Scene scene = new Scene(root, 1000, 700);
        stage.setScene(scene);
        stage.show();

        // Load initial data
        refreshDashboard();
    }

    private VBox createSidebar(Stage stage) {
        VBox sidebar = new VBox(10);
        sidebar.setPadding(new Insets(20));
        sidebar.setStyle("-fx-background-color: #2C3E50;");
        sidebar.setPrefWidth(200);

        Label titleLabel = new Label("SmartSpend");
        titleLabel.setStyle("-fx-text-fill: white; -fx-font-size: 18px; -fx-font-weight: bold;");

        Button dashboardBtn = createSidebarButton("Dashboard");
        Button transactionsBtn = createSidebarButton("Transactions");
        Button budgetsBtn = createSidebarButton("Budgets");
        Button categoriesBtn = createSidebarButton("Categories");
        Button reportsBtn = createSidebarButton("Reports");
        Button forecastBtn = createSidebarButton("Forecast");
        Button logoutBtn = createSidebarButton("Logout");

        // Event handlers
        dashboardBtn.setOnAction(e -> refreshDashboard());
        transactionsBtn.setOnAction(e -> {
            TransactionUI transactionUI = new TransactionUI(currentUser);
            transactionUI.show(stage);
        });
        budgetsBtn.setOnAction(e -> {
            BudgetUI budgetUI = new BudgetUI(currentUser);
            budgetUI.show(stage);
        });
        categoriesBtn.setOnAction(e -> {
            CategoryUI categoryUI = new CategoryUI(currentUser);
            categoryUI.show(stage);
        });
        reportsBtn.setOnAction(e -> {
            ReportUI reportUI = new ReportUI(currentUser);
            reportUI.show(stage);
        });
        forecastBtn.setOnAction(e -> {
            ForecastUI forecastUI = new ForecastUI(currentUser);
            forecastUI.show(stage);
        });
        logoutBtn.setOnAction(e -> {
            LoginUI loginUI = new LoginUI();
            loginUI.show(stage);
        });

        sidebar.getChildren().addAll(
            titleLabel,
            new Separator(),
            dashboardBtn,
            transactionsBtn,
            budgetsBtn,
            categoriesBtn,
            reportsBtn,
            forecastBtn,
            new Separator(),
            logoutBtn
        );

        return sidebar;
    }

    private Button createSidebarButton(String text) {
        Button button = new Button(text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.setStyle("-fx-background-color: transparent; -fx-text-fill: white; -fx-font-size: 14px;");
        return button;
    }

    private VBox createMainContent() {
        VBox content = new VBox(20);
        content.setPadding(new Insets(30));

        Label welcomeLabel = new Label("Welcome, " + currentUser.getUsername() + "!");
        welcomeLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        // Summary cards
        HBox summaryCards = new HBox(20);
        summaryCards.setAlignment(Pos.CENTER);

        VBox incomeCard = createSummaryCard("Total Income", "₹0.00", "#4CAF50");
        VBox expenseCard = createSummaryCard("Total Expenses", "₹0.00", "#F44336");
        VBox budgetCard = createSummaryCard("Remaining Budget", "₹0.00", "#2196F3");
        VBox forecastCard = createSummaryCard("Next Month Forecast", "₹0.00", "#FF9800");

        totalIncomeLabel = (Label) incomeCard.getChildren().get(1);
        totalExpensesLabel = (Label) expenseCard.getChildren().get(1);
        remainingBudgetLabel = (Label) budgetCard.getChildren().get(1);
        forecastLabel = (Label) forecastCard.getChildren().get(1);

        summaryCards.getChildren().addAll(incomeCard, expenseCard, budgetCard, forecastCard);

        // Monthly summary
        Label summaryTitle = new Label("Monthly Summary");
        summaryTitle.setStyle("-fx-font-size: 18px; -fx-font-weight: bold;");

        monthlySummaryArea = new TextArea();
        monthlySummaryArea.setEditable(false);
        monthlySummaryArea.setPrefHeight(200);

        Button refreshBtn = new Button("Refresh Dashboard");
        refreshBtn.setOnAction(e -> refreshDashboard());

        content.getChildren().addAll(
            welcomeLabel,
            summaryCards,
            summaryTitle,
            monthlySummaryArea,
            refreshBtn
        );

        return content;
    }

    private VBox createSummaryCard(String title, String value, String color) {
        VBox card = new VBox(10);
        card.setPadding(new Insets(20));
        card.setStyle("-fx-background-color: " + color + "; -fx-background-radius: 10; -fx-text-fill: white;");
        card.setAlignment(Pos.CENTER);
        card.setPrefWidth(200);
        card.setPrefHeight(100);

        Label titleLabel = new Label(title);
        titleLabel.setStyle("-fx-font-size: 14px; -fx-text-fill: white;");

        Label valueLabel = new Label(value);
        valueLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold; -fx-text-fill: white;");

        card.getChildren().addAll(titleLabel, valueLabel);
        return card;
    }

    private void refreshDashboard() {
        try {
            // Update summary values
            double totalIncome = reportService.getTotalIncome(currentUser.getId());
            double totalExpenses = reportService.getTotalExpenses(currentUser.getId());
            double remainingBudget = reportService.getRemainingBudget(currentUser.getId());
            double forecast = forecastingService.predictNextMonthExpense(currentUser.getId());

            totalIncomeLabel.setText("₹" + String.format("%.2f", totalIncome));
            totalExpensesLabel.setText("₹" + String.format("%.2f", totalExpenses));
            remainingBudgetLabel.setText("₹" + String.format("%.2f", remainingBudget));
            forecastLabel.setText("₹" + String.format("%.2f", forecast));

            // Update monthly summary
            LocalDate now = LocalDate.now();
            String summary = reportService.generateMonthlySummary(currentUser.getId(),
                                                                now.getYear(), now.getMonthValue());
            monthlySummaryArea.setText(summary);

        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error refreshing dashboard", e);
            showError("Failed to load dashboard data: " + e.getMessage());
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