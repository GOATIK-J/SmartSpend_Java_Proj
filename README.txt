================================================================
  SmartSpend – Smart Personal Finance Manager
  Java Swing UI + MySQL  |  No JAR version
================================================================

Team:
  Panchal Shlok   – 24070126132 – B3  (Forecasting Module)
  Priyansh Johri  – 24070126142 – B3  (Analytics Module)
  Ranjan Verma    – 24070126149 – B3  (UI & Version Control)
  Gatik Johar     – 24070126060 – A3  (System Architecture)

Faculty Guide : Prof. Pratima Joshi
Institution   : Symbiosis Institute of Technology, Pune
Course        : Programming in Java

================================================================
  FOLDER STRUCTURE
================================================================

SmartSpend_NoJAR/
├── src/                        ← Java source files (.java)
│   ├── model/
│   │   ├── Transaction.java    ← Abstract base class
│   │   ├── Income.java         ← Extends Transaction
│   │   └── Expense.java        ← Extends Transaction
│   ├── service/
│   │   ├── TransactionDAO.java ← All MySQL queries
│   │   └── ForecastingService.java ← Prediction algorithms
│   ├── util/
│   │   └── DBConnection.java   ← MySQL connection setup
│   └── ui/
│       └── SmartSpendUI.java   ← Full Swing UI
│
├── out/                        ← Compiled .class files (ready to run)
│   └── smartspend/...
│
├── lib/
│   └── mysql-connector.jar     ← JDBC driver (needed at runtime)
│
├── smartspend_setup.sql        ← Run this in MySQL Workbench FIRST
│
├── compile.bat                 ← Recompile on Windows
├── run.bat                     ← Run on Windows  ← USE THIS
└── run.sh                      ← Run on Linux/Mac

================================================================
  HOW TO RUN  (3 steps only)
================================================================

STEP 1 – MySQL Workbench
  1. Open MySQL Workbench
  2. Open: smartspend_setup.sql
  3. Click the lightning bolt ⚡ (Execute All)
  4. You should see: "SmartSpend database setup complete!"

STEP 2 – Set your MySQL password
  Open: src/util/DBConnection.java
  Find this line:
      private static final String PASSWORD = "root";
  Change "root" to YOUR MySQL password.
  Then recompile (Step 3a) before running.

STEP 3a – If you changed the password, recompile first:
  Windows:  double-click compile.bat
  Terminal: javac -cp "lib/mysql-connector.jar" -d out src/model/*.java src/util/*.java src/service/*.java src/ui/*.java

STEP 3b – Run the app:
  Windows:  double-click run.bat
  Terminal: java -cp "out:lib/mysql-connector.jar" smartspend.ui.SmartSpendUI

================================================================
  IF DEFAULT PASSWORD IS "root" – SKIP STEP 2 AND 3a
  Just do Step 1, then double-click run.bat
================================================================

================================================================
  FEATURES
================================================================

  Dashboard       – Income / Expense / Savings / Health cards,
                    category progress bars, monthly summary table

  Add Entry       – Income or Expense form with category dropdown
                    and date input. Saves directly to MySQL.

  Transactions    – Full color-coded table (green=income, red=expense)
                    with delete row button.

  Forecast        – Moving Average, Linear Trend, Combined prediction,
                    Month-over-month growth rate + advice.

================================================================
  OOP CONCEPTS
================================================================

  Encapsulation   – Transaction fields are private with getters
  Abstraction     – Transaction is abstract with displayDetails()
  Inheritance     – Income and Expense extend Transaction
  Polymorphism    – displayDetails() differs per subclass
  Modular Design  – model / service / util / ui layers separated

================================================================
