package smartspend.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import smartspend.dao.BudgetDAO;
import smartspend.dao.CategoryDAO;
import smartspend.model.Budget;
import smartspend.model.Category;
import smartspend.model.User;

import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class BudgetUI {

    private static final Logger logger = Logger.getLogger(BudgetUI.class.getName());

    private final User currentUser;
    private final BudgetDAO budgetDAO = new BudgetDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    private ObservableList<Budget> budgets;
    private TableView<Budget> budgetTable;
    private ComboBox<Category> categoryComboBox;

    public BudgetUI(User currentUser) {
        this.currentUser = currentUser;
    }

    @SuppressWarnings("unchecked")
    public void show(Stage stage) {
        stage.setTitle("SmartSpend - Budget Management");

        // Create table
        budgetTable = new TableView<>();
        budgets = FXCollections.observableArrayList();

        TableColumn<Budget, String> categoryCol = new TableColumn<>("Category");
        categoryCol.setCellValueFactory(cellData -> {
            try {
                Category category = categoryDAO.findById(cellData.getValue().getCategoryId()).orElse(null);
                return new javafx.beans.property.SimpleStringProperty(
                    category != null ? category.getName() : "Unknown");
            } catch (SQLException e) {
                return new javafx.beans.property.SimpleStringProperty("Error");
            }
        });

        TableColumn<Budget, Double> limitCol = new TableColumn<>("Budget Limit");
        limitCol.setCellValueFactory(new PropertyValueFactory<>("budgetLimit"));

        budgetTable.getColumns().addAll(categoryCol, limitCol);
        budgetTable.setItems(budgets);

        // Form for adding budgets
        categoryComboBox = new ComboBox<>();
        loadCategories();

        TextField limitField = new TextField();
        limitField.setPromptText("Budget Limit");

        Button addButton = new Button("Set Budget");
        Button updateButton = new Button("Update Selected");
        Button deleteButton = new Button("Delete Selected");
        Button backButton = new Button("Back to Dashboard");

        HBox formBox = new HBox(10);
        formBox.getChildren().addAll(
            new Label("Category:"), categoryComboBox,
            new Label("Budget Limit:"), limitField,
            addButton, updateButton
        );

        HBox buttonBox = new HBox(10);
        buttonBox.getChildren().addAll(deleteButton, backButton);

        // Layout
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.getChildren().addAll(
            new Label("Budget Management"),
            budgetTable,
            formBox,
            buttonBox
        );

        // Event handlers
        addButton.setOnAction(e -> addBudget(categoryComboBox.getValue(), limitField.getText()));
        updateButton.setOnAction(e -> updateSelectedBudget(limitField.getText()));
        deleteButton.setOnAction(e -> deleteSelectedBudget());
        backButton.setOnAction(e -> {
            DashboardUI dashboard = new DashboardUI(currentUser);
            dashboard.show(stage);
        });

        loadBudgets();

        Scene scene = new Scene(layout, 800, 600);
        stage.setScene(scene);
        stage.show();
    }

    private void loadCategories() {
        try {
            List<Category> categories = categoryDAO.findByUserId(currentUser.getId());
            categoryComboBox.setItems(FXCollections.observableArrayList(categories));
            if (!categories.isEmpty()) {
                categoryComboBox.setValue(categories.get(0));
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error loading categories", e);
            showError("Failed to load categories: " + e.getMessage());
        }
    }

    private void loadBudgets() {
        try {
            List<Budget> budgetList = budgetDAO.findByUserId(currentUser.getId());
            budgets.clear();
            budgets.addAll(budgetList);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error loading budgets", e);
            showError("Failed to load budgets: " + e.getMessage());
        }
    }

    private void addBudget(Category category, String limitText) {
        if (category == null || limitText.isEmpty()) {
            showError("Please select a category and enter a budget limit");
            return;
        }

        try {
            double limit = Double.parseDouble(limitText);
            budgetDAO.createBudget(currentUser.getId(), category.getId(), limit);
            loadBudgets();
            showInfo("Budget set successfully");
        } catch (NumberFormatException e) {
            showError("Invalid budget limit format");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error adding budget", e);
            showError("Failed to set budget: " + e.getMessage());
        }
    }

    private void updateSelectedBudget(String limitText) {
        Budget selected = budgetTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a budget to update");
            return;
        }

        if (limitText.isEmpty()) {
            showError("Please enter a new budget limit");
            return;
        }

        try {
            double limit = Double.parseDouble(limitText);
            budgetDAO.updateBudget(selected.getId(), limit);
            loadBudgets();
            showInfo("Budget updated successfully");
        } catch (NumberFormatException e) {
            showError("Invalid budget limit format");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error updating budget", e);
            showError("Failed to update budget: " + e.getMessage());
        }
    }

    private void deleteSelectedBudget() {
        Budget selected = budgetTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a budget to delete");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete Budget");
        confirmation.setHeaderText("Are you sure you want to delete this budget?");
        confirmation.setContentText("This action cannot be undone.");

        confirmation.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    budgetDAO.deleteBudget(selected.getId());
                    loadBudgets();
                    showInfo("Budget deleted successfully");
                } catch (SQLException e) {
                    logger.log(Level.SEVERE, "Error deleting budget", e);
                    showError("Failed to delete budget: " + e.getMessage());
                }
            }
        });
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