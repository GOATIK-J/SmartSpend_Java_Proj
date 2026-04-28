# SmartSpend - Personal Finance Manager

A comprehensive JavaFX-based personal finance management application with user authentication, category management, budgeting, reporting, and expense forecasting features.

## Features

### 🔐 User Authentication
- Secure user registration and login
- Password hashing with SHA-256
- Session management

### 📊 Dashboard
- Real-time financial overview
- Total income and expenses display
- Remaining budget calculation
- Monthly summary
- Expense forecasting

### 💰 Transaction Management
- Add, edit, and delete transactions
- Categorize transactions
- Support for income and expense tracking
- Date-based transaction entry

### 🏷️ Category Management
- Create custom categories
- Edit and delete categories
- Default categories provided for new users
- Category-based budgeting

### 🎯 Budget Management
- Set budget limits per category
- Track budget utilization
- Budget vs actual expense comparison

### 📈 Reports & Analytics
- Monthly financial reports
- Income vs expense analysis
- CSV export functionality
- Detailed transaction summaries

### 🔮 Forecasting
- Predict future expenses using historical data
- Moving average and linear trend analysis
- Smart forecasting algorithms

## Project Structure (MVC Architecture)

```
src/
├── model/           # Data models
│   ├── User.java
│   ├── Category.java
│   ├── Transaction.java
│   └── Budget.java
├── dao/            # Data Access Objects
│   ├── UserDAO.java
│   ├── CategoryDAO.java
│   ├── TransactionDAO.java
│   └── BudgetDAO.java
├── service/        # Business logic
│   ├── ForecastingService.java
│   └── ReportService.java
├── ui/             # JavaFX User Interface
│   ├── LoginUI.java
│   ├── DashboardUI.java
│   ├── TransactionUI.java
│   ├── BudgetUI.java
│   ├── CategoryUI.java
│   ├── ReportUI.java
│   └── ForecastUI.java
├── util/           # Utilities
│   └── DBConnection.java
└── SmartSpendApp.java  # Main application class
```

## Database Schema

The application uses MySQL with the following tables:
- `users` - User authentication
- `categories` - Transaction categories
- `transactions` - Financial transactions
- `budgets` - Category-based budgets

## Prerequisites

- Java 11 or higher
- JavaFX SDK 11+
- MySQL 8.0+
- MySQL Connector/J (JDBC driver)

## Setup Instructions

1. **Database Setup:**
   ```sql
   -- Run the smartspend_setup.sql file in MySQL Workbench
   source smartspend_setup.sql;
   ```

2. **Dependencies:**
   - Download MySQL Connector/J and place in `lib/` folder
   - Ensure JavaFX SDK is installed and configured

3. **Configuration:**
   - Update database credentials in `src/util/DBConnection.java`
   - Update JavaFX path in `compile.bat` and `run.bat`

4. **Compilation:**
   ```batch
   compile.bat
   ```

5. **Run:**
   ```batch
   run.bat
   ```

## Usage

1. **First Time:**
   - Run the application
   - Click "Create Account" to register
   - Default categories will be created automatically

2. **Regular Use:**
   - Login with your credentials
   - Use the sidebar to navigate between features
   - Add transactions, set budgets, generate reports

## Security Features

- Password hashing with SHA-256
- Input validation
- SQL injection prevention with PreparedStatements
- User session isolation

## Error Handling & Logging

- Comprehensive exception handling
- Java Util Logging for error tracking
- User-friendly error messages
- Database connection error recovery

## Future Enhancements

- Data visualization with charts
- Multi-currency support
- Recurring transactions
- Mobile app version
- Cloud backup integration

## Development Notes

- Follows MVC architecture for maintainability
- Modular design for easy feature addition
- Professional UI with JavaFX
- Comprehensive documentation

## License

This project is developed for educational purposes.