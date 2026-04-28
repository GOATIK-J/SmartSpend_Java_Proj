@echo off
echo Compiling SmartSpend (Swing UI version)...
if not exist out mkdir out

REM Compile core classes and Swing UI (excluding JavaFX UI files)
javac -cp "lib\mysql-connector.jar" -d out ^
  src\model\User.java ^
  src\model\Category.java ^
  src\model\Transaction.java ^
  src\model\Budget.java ^
  src\util\DBConnection.java ^
  src\dao\UserDAO.java ^
  src\dao\CategoryDAO.java ^
  src\dao\TransactionDAO.java ^
  src\dao\BudgetDAO.java ^
  src\service\ForecastingService.java ^
  src\service\ReportService.java ^
  src\ui\SmartSpendUI.java

if %errorlevel% neq 0 (
    echo Compilation failed!
    pause
    exit /b 1
)

echo.
echo Compilation successful! Running Swing-based SmartSpend UI...
java -cp "out;lib/mysql-connector.jar" smartspend.ui.SmartSpendUI
pause
