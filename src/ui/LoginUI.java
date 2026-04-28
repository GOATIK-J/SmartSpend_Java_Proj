package smartspend.ui;

import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;
import smartspend.dao.UserDAO;
import smartspend.model.User;
import smartspend.util.DBConnection;

import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.sql.SQLException;
import java.util.Optional;
import java.util.logging.Level;
import java.util.logging.Logger;

public class LoginUI {

    private static final Logger logger = Logger.getLogger(LoginUI.class.getName());

    private final UserDAO userDAO = new UserDAO();
    private User currentUser;

    public void show(Stage stage) {
        stage.setTitle("SmartSpend - Login");

        // Create UI components
        Label titleLabel = new Label("SmartSpend");
        titleLabel.setStyle("-fx-font-size: 24px; -fx-font-weight: bold;");

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");
        usernameField.setMaxWidth(250);

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");
        passwordField.setMaxWidth(250);

        Button loginButton = new Button("Login");
        loginButton.setMaxWidth(250);
        loginButton.setStyle("-fx-background-color: #4CAF50; -fx-text-fill: white;");

        Button registerButton = new Button("Create Account");
        registerButton.setMaxWidth(250);
        registerButton.setStyle("-fx-background-color: #2196F3; -fx-text-fill: white;");

        Label messageLabel = new Label();
        messageLabel.setStyle("-fx-text-fill: red;");

        // Layout
        VBox layout = new VBox(15);
        layout.setPadding(new Insets(30));
        layout.setAlignment(Pos.CENTER);
        layout.getChildren().addAll(
            titleLabel,
            usernameField,
            passwordField,
            loginButton,
            registerButton,
            messageLabel
        );

        // Event handlers
        loginButton.setOnAction(e -> {
            String username = usernameField.getText().trim();
            String password = passwordField.getText();

            if (username.isEmpty() || password.isEmpty()) {
                messageLabel.setText("Please enter both username and password");
                return;
            }

            try {
                String hashedPassword = hashPassword(password);
                if (userDAO.validateLogin(username, hashedPassword)) {
                    Optional<User> user = userDAO.findByUsername(username);
                    if (user.isPresent()) {
                        currentUser = user.get();
                        // Open main dashboard
                        DashboardUI dashboard = new DashboardUI(currentUser);
                        dashboard.show(stage);
                    }
                } else {
                    messageLabel.setText("Invalid username or password");
                }
            } catch (SQLException ex) {
                logger.log(Level.SEVERE, "Login error", ex);
                messageLabel.setText("Database error. Please try again.");
            }
        });

        registerButton.setOnAction(e -> {
            showRegisterDialog(stage);
        });

        Scene scene = new Scene(layout, 400, 350);
        stage.setScene(scene);
        stage.show();
    }

    private void showRegisterDialog(Stage parentStage) {
        Stage dialog = new Stage();
        dialog.setTitle("Create Account");
        dialog.initOwner(parentStage);

        TextField usernameField = new TextField();
        usernameField.setPromptText("Username");

        PasswordField passwordField = new PasswordField();
        passwordField.setPromptText("Password");

        PasswordField confirmPasswordField = new PasswordField();
        confirmPasswordField.setPromptText("Confirm Password");

        TextField emailField = new TextField();
        emailField.setPromptText("Email");

        Button createButton = new Button("Create Account");
        Button cancelButton = new Button("Cancel");

        Label messageLabel = new Label();
        messageLabel.setStyle("-fx-text-fill: red;");

        createButton.setOnAction(e -> {
            String username = usernameField.getText().trim();
            String password = passwordField.getText();
            String confirmPassword = confirmPasswordField.getText();
            String email = emailField.getText().trim();

            if (username.isEmpty() || password.isEmpty() || email.isEmpty()) {
                messageLabel.setText("All fields are required");
                return;
            }

            if (!password.equals(confirmPassword)) {
                messageLabel.setText("Passwords do not match");
                return;
            }

            if (!isValidEmail(email)) {
                messageLabel.setText("Invalid email format");
                return;
            }

            try {
                String hashedPassword = hashPassword(password);
                userDAO.createUser(username, hashedPassword, email);
                // Create default categories for new user
                createDefaultCategories(username);
                messageLabel.setStyle("-fx-text-fill: green;");
                messageLabel.setText("Account created successfully!");
                // Close dialog after a short delay
                new Thread(() -> {
                    try {
                        Thread.sleep(1500);
                        javafx.application.Platform.runLater(dialog::close);
                    } catch (InterruptedException ex) {
                        Thread.currentThread().interrupt();
                    }
                }).start();
            } catch (SQLException ex) {
                if (ex.getMessage().contains("Duplicate entry")) {
                    messageLabel.setText("Username or email already exists");
                } else {
                    logger.log(Level.SEVERE, "Registration error", ex);
                    messageLabel.setText("Registration failed. Please try again.");
                }
            }
        });

        cancelButton.setOnAction(e -> dialog.close());

        VBox layout = new VBox(10);
        layout.setPadding(new Insets(20));
        layout.getChildren().addAll(
            new Label("Username:"), usernameField,
            new Label("Password:"), passwordField,
            new Label("Confirm Password:"), confirmPasswordField,
            new Label("Email:"), emailField,
            createButton, cancelButton, messageLabel
        );

        Scene scene = new Scene(layout, 300, 350);
        dialog.setScene(scene);
        dialog.show();
    }

    private String hashPassword(String password) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] hash = md.digest(password.getBytes());
            StringBuilder sb = new StringBuilder();
            for (byte b : hash) {
                sb.append(String.format("%02x", b));
            }
            return sb.toString();
        } catch (NoSuchAlgorithmException e) {
            throw new RuntimeException("Error hashing password", e);
        }
    }

    private boolean isValidEmail(String email) {
        return email.contains("@") && email.contains(".");
    }

    private void createDefaultCategories(String username) {
        try {
            CategoryDAO categoryDAO = new CategoryDAO();
            User user = userDAO.findByUsername(username).orElseThrow();
            int userId = user.getId();

            // Default categories for expenses
            String[][] defaultCategories = {
                {"Food", "Groceries, dining out, snacks"},
                {"Transport", "Bus, taxi, fuel, parking"},
                {"Entertainment", "Movies, games, hobbies"},
                {"Shopping", "Clothes, electronics, household items"},
                {"Health", "Medical bills, pharmacy, insurance"},
                {"Education", "Books, courses, tuition"},
                {"Utilities", "Electricity, water, internet, phone"},
                {"Rent", "Monthly rent or mortgage"},
                {"Salary", "Monthly salary or income"},
                {"Other Income", "Freelance, gifts, investments"}
            };

            for (String[] category : defaultCategories) {
                categoryDAO.createCategory(category[0], category[1], userId);
            }
        } catch (SQLException e) {
            logger.log(Level.WARNING, "Failed to create default categories for user: " + username, e);
        }
    }

    public User getCurrentUser() {
        return currentUser;
    }
}