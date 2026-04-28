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
import smartspend.model.Category;
import smartspend.model.User;

import java.sql.SQLException;
import java.util.List;
import java.util.logging.Level;
import java.util.logging.Logger;

public class CategoryUI {

    private static final Logger logger = Logger.getLogger(CategoryUI.class.getName());

    private final User currentUser;
    private final CategoryDAO categoryDAO = new CategoryDAO();

    private ObservableList<Category> categories;
    private TableView<Category> categoryTable;

    public CategoryUI(User currentUser) {
        this.currentUser = currentUser;
    }

    @SuppressWarnings("unchecked")
    public void show(Stage stage) {
        stage.setTitle("SmartSpend - Category Management");

        // Create table
        categoryTable = new TableView<>();
        categories = FXCollections.observableArrayList();

        TableColumn<Category, String> nameCol = new TableColumn<>("Name");
        nameCol.setCellValueFactory(new PropertyValueFactory<>("name"));

        TableColumn<Category, String> descriptionCol = new TableColumn<>("Description");
        descriptionCol.setCellValueFactory(new PropertyValueFactory<>("description"));

        categoryTable.getColumns().addAll(nameCol, descriptionCol);
        categoryTable.setItems(categories);

        // Form for adding categories
        TextField nameField = new TextField();
        nameField.setPromptText("Category Name");

        TextField descriptionField = new TextField();
        descriptionField.setPromptText("Description (optional)");

        Button addButton = new Button("Add Category");
        Button updateButton = new Button("Update Selected");
        Button deleteButton = new Button("Delete Selected");
        Button backButton = new Button("Back to Dashboard");

        HBox formBox = new HBox(10);
        formBox.getChildren().addAll(
            new Label("Name:"), nameField,
            new Label("Description:"), descriptionField,
            addButton, updateButton
        );

        HBox buttonBox = new HBox(10);
        buttonBox.getChildren().addAll(deleteButton, backButton);

        // Layout
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(20));
        layout.getChildren().addAll(
            new Label("Category Management"),
            categoryTable,
            formBox,
            buttonBox
        );

        // Event handlers
        addButton.setOnAction(e -> addCategory(nameField.getText(), descriptionField.getText()));
        updateButton.setOnAction(e -> updateSelectedCategory(nameField.getText(), descriptionField.getText()));
        deleteButton.setOnAction(e -> deleteSelectedCategory());
        backButton.setOnAction(e -> {
            DashboardUI dashboard = new DashboardUI(currentUser);
            dashboard.show(stage);
        });

        loadCategories();

        Scene scene = new Scene(layout, 800, 600);
        stage.setScene(scene);
        stage.show();
    }

    private void loadCategories() {
        try {
            List<Category> categoryList = categoryDAO.findByUserId(currentUser.getId());
            categories.clear();
            categories.addAll(categoryList);
        } catch (SQLException e) {
            logger.log(Level.SEVERE, "Error loading categories", e);
            showError("Failed to load categories: " + e.getMessage());
        }
    }

    private void addCategory(String name, String description) {
        if (name == null || name.trim().isEmpty()) {
            showError("Category name is required");
            return;
        }

        try {
            categoryDAO.createCategory(name.trim(), description.trim(), currentUser.getId());
            loadCategories();
            showInfo("Category added successfully");
        } catch (SQLException e) {
            if (e.getMessage().contains("Duplicate entry")) {
                showError("Category name already exists");
            } else {
                logger.log(Level.SEVERE, "Error adding category", e);
                showError("Failed to add category: " + e.getMessage());
            }
        }
    }

    private void updateSelectedCategory(String name, String description) {
        Category selected = categoryTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a category to update");
            return;
        }

        if (name == null || name.trim().isEmpty()) {
            showError("Category name is required");
            return;
        }

        try {
            categoryDAO.updateCategory(selected.getId(), name.trim(), description.trim());
            loadCategories();
            showInfo("Category updated successfully");
        } catch (SQLException e) {
            if (e.getMessage().contains("Duplicate entry")) {
                showError("Category name already exists");
            } else {
                logger.log(Level.SEVERE, "Error updating category", e);
                showError("Failed to update category: " + e.getMessage());
            }
        }
    }

    private void deleteSelectedCategory() {
        Category selected = categoryTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showError("Please select a category to delete");
            return;
        }

        Alert confirmation = new Alert(Alert.AlertType.CONFIRMATION);
        confirmation.setTitle("Delete Category");
        confirmation.setHeaderText("Are you sure you want to delete this category?");
        confirmation.setContentText("This will also delete all transactions associated with this category. This action cannot be undone.");

        confirmation.showAndWait().ifPresent(response -> {
            if (response == ButtonType.OK) {
                try {
                    categoryDAO.deleteCategory(selected.getId());
                    loadCategories();
                    showInfo("Category deleted successfully");
                } catch (SQLException e) {
                    logger.log(Level.SEVERE, "Error deleting category", e);
                    showError("Failed to delete category: " + e.getMessage());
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