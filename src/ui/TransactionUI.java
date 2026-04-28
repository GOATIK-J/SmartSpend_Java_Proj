package smartspend.ui;

import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.control.cell.PropertyValueFactory;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import smartspend.dao.CategoryDAO;
import smartspend.dao.TransactionDAO;
import smartspend.model.Category;
import smartspend.model.Transaction;
import smartspend.model.User;

import java.sql.SQLException;
import java.time.LocalDate;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class TransactionUI {

    private static final Logger logger = Logger.getLogger(TransactionUI.class.getName());

    private final User currentUser;
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final CategoryDAO categoryDAO = new CategoryDAO();

    private ObservableList<Transaction> transactions;
    private TableView<Transaction> transactionTable;
    private ComboBox<Category> categoryComboBox;

    public TransactionUI(User currentUser) {
        this.currentUser = currentUser;
    }

    @SuppressWarnings("unchecked")
    public void show(Stage stage) {
        stage.setTitle("SmartSpend - Transactions");

        // Create table
        transactionTable = new TableView<>();
        transactions = FXCollections.observableArrayList();

        TableColumn<Transaction, LocalDate> dateCol = new TableColumn<>("Date");
        dateCol.setCellValueFactory(new PropertyValueFactory<>("date"));

        TableColumn<Transaction, String> typeCol = new TableColumn<>("Type");
        typeCol.setCellValueFactory(new PropertyValueFactory<>("type"));

        TableColumn<Transaction, Double> amountCol = new TableColumn<>("Amount");
        amountCol.setCellValueFactory(new PropertyValueFactory<>("amount"));

        TableColumn<Transaction, String> descriptionCol = new TableColumn<>("Description");
        descriptionCol.setCellValueFactory(new PropertyValueFactory<>("description"));

        transactionTable.getColumns().addAll(dateCol, typeCol, amountCol, descriptionCol);
        transactionTable.setItems(transactions);

        // Filter section
        Label filterLabel = new Label("Filter by Category:");
        ComboBox<Category> filterCategoryComboBox = new ComboBox<>();
        filterCategoryComboBox.setPromptText("All Categories");
        loadCategoriesForFilter(filterCategoryComboBox);

        Button filterButton = new Button("Apply Filter");
        Button clearFilterButton = new Button("Clear Filter");

        HBox filterBox = new HBox(10);
        filterBox.getChildren().addAll(filterLabel, filterCategoryComboBox, filterButton, clearFilterButton);

        // Form for adding transactions
        DatePicker datePicker = new DatePicker(LocalDate.now());
        ComboBox<String> typeComboBox = new ComboBox<>();
        typeComboBox.setItems(FXCollections.observableArrayList("INCOME", "EXPENSE"));
        typeComboBox.setValue("EXPENSE");

        categoryComboBox = new ComboBox<>();
        loadCategories();

        TextField amountField = new TextField();
        amountField.setPromptText("Amount");

        TextField descriptionField = new TextField();
        descriptionField.setPromptText("Description");

        Button addButton = new Button("Add Transaction");
        Button deleteButton = new Button("Delete Selected");
        Button backButton = new Button("Back to Dashboard");

        HBox formBox = new HBox(10);
        formBox.getChildren().addAll(
            new Label("Date:"), datePicker,
            new Label("Type:"), typeComboBox,
            new Label("Category:"), categoryComboBox,
            new Label("Amount:"), amountField,
            new Label("Description:"), descriptionField,
            addButton
        );

        HBox buttonBox = new HBox(10);
        buttonBox.getChildren().addAll(deleteButton, backButton);

        // Layout
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.getChildren().addAll(
            new Label("Transactions Management"),
            filterBox,
            transactionTable,
            formBox,
            buttonBox
        );

        // Event handlers
        filterButton.setOnAction(e -> filterTransactions(filterCategoryComboBox.getValue()));
        clearFilterButton.setOnAction(e -> loadTransactions());
        addButton.setOnAction(e -> addTransaction(datePicker.getValue(), typeComboBox.getValue(),
                                                categoryComboBox.getValue(), amountField.getText(),
                                                descriptionField.getText()));
        deleteButton.setOnAction(e -> deleteSelectedTransaction());
        backButton.setOnAction(e -> {
            DashboardUI dashboard = new DashboardUI(currentUser);
            dashboard.show(stage);
        });

        loadTransactions();

        Scene scene = new Scene(layout, 1000, 600);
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

    private void loadCategoriesForFilter(ComboBox<Category> filterComboBox) {
        try {
            List<Category> categories = categoryDAO.findByUserId(currentUser.getId());
            filterComboBox.setItems(FXCollections.observableArrayList(categories));
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error loading categories for filter", e);
            showError("Failed to load categories for filter: " + e.getMessage());
        }
    }

    private void loadTransactions() {
        try {
            List<Transaction> transactionList = transactionDAO.findByUserId(currentUser.getId());
            transactions.clear();
            transactions.addAll(transactionList);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error loading transactions", e);
            showError("Failed to load transactions: " + e.getMessage());
        }
    }

    private void filterTransactions(Category selectedCategory) {
        try {
            List<Transaction> allTransactions = transactionDAO.findByUserId(currentUser.getId());
            transactions.clear();
            
            if (selectedCategory == null) {
                // Show all transactions
                transactions.addAll(allTransactions);
            } else {
                // Filter by selected category
                for (Transaction transaction : allTransactions) {
                    if (transaction.getCategoryId() == selectedCategory.getId()) {
                        transactions.add(transaction);
                    }
                }
            }
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error filtering transactions", e);
            showError("Failed to filter transactions: " + e.getMessage());
        }
    }

    private void addTransaction(LocalDate date, String type, Category category,
                               String amountText, String description) {
        if (date == null || type == null || category == null || amountText.isEmpty()) {
            showError("Please fill all required fields");
            return;
        }

        try {
            double amount = Double.parseDouble(amountText);
            transactionDAO.createTransaction(currentUser.getId(), category.getId(),
                                           type, amount, description, date);
            loadTransactions(); // Refresh table
            showInfo("Transaction added successfully");
        } catch (NumberFormatException e) {
            showError("Invalid amount format");
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error adding transaction", e);
            showError("Failed to add transaction: " + e.getMessage());
        }
    }

    private void deleteSelectedTransaction() {
        Transaction selected = transactionTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a transaction to delete");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete Transaction");
        confirmation.setHeaderText("Are you sure you want to delete this transaction?");
        confirmation.setContentText("This action cannot be undone.");

        confirmation.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    transactionDAO.deleteTransaction(selected.getId());
                    loadTransactions();
                    showInfo("Transaction deleted successfully");
                } catch (SQLException e) {
                    logger.log(Level.SEVERE, "Error deleting transaction", e);
                    showError("Failed to delete transaction: " + e.getMessage());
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