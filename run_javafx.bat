@echo off
echo Compiling and Running SmartSpend JavaFX UI...
echo.
echo NOTE: This requires OpenJFX to be installed.
echo If you get "module not found" errors, install OpenJFX:
echo 1. Download from: https://openjfx.io/
echo 2. Extract to a folder (e.g., C:\javafx)
echo 3. Update the --module-path below to point to lib folder
echo.
if not exist out mkdir out

REM Compile all classes including JavaFX UI files
javac --module-path "C:\javafx\lib" --add-modules javafx.controls,javafx.fxml -cp "lib\mysql-connector.jar" -d out ^
  src\SmartSpendApp.java ^
  src\model\User.java ^
  src\model\Category.java ^
  src\model\Transaction.java ^
  src\model\Budget.java ^
  src\model\Expense.java ^
  src\model\Income.java ^
  src\util\DBConnection.java ^
  src\dao\UserDAO.java ^
  src\dao\CategoryDAO.java ^
  src\dao\TransactionDAO.java ^
  src\dao\BudgetDAO.java ^
  src\service\ForecastingService.java ^
  src\service\ReportService.java ^
  src\ui\LoginUI.java ^
  src\ui\DashboardUI.java ^
  src\ui\TransactionUI.java ^
  src\ui\CategoryUI.java ^
  src\ui\BudgetUI.java ^
  src\ui\ForecastUI.java ^
  src\ui\ReportUI.java ^
  src\ui\SmartSpendUI.java

if %errorlevel% neq 0 (
    echo.
    echo Compilation failed! Make sure OpenJFX is installed and the path is correct.
    echo Download OpenJFX from: https://openjfx.io/
    pause
    exit /b 1
)

echo.
echo Compilation successful! Running JavaFX-based SmartSpend UI...
java --module-path "C:\javafx\lib" --add-modules javafx.controls,javafx.fxml -cp "out;lib/mysql-connector.jar" smartspend.SmartSpendApp
pause