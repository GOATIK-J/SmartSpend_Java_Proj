package smartspend.ui;

import smartspend.model.Budget;
import smartspend.model.Category;
import smartspend.model.Transaction;
import smartspend.dao.BudgetDAO;
import smartspend.dao.CategoryDAO;
import smartspend.service.ForecastingService;
import smartspend.dao.TransactionDAO;
import smartspend.util.DBConnection;

import javax.swing.*;
import javax.swing.border.*;
import javax.swing.table.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.SQLException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.io.*;
import java.awt.event.ItemEvent;

public class SmartSpendUI extends JFrame {

    // ── Palette ──────────────────────────────────────────────
    private static final Color BG        = new Color(245, 247, 250);
    private static final Color SIDEBAR   = new Color(30,  41,  59);
    private static final Color ACCENT    = new Color(99, 179, 237);
    private static final Color GREEN     = new Color(72, 187, 120);
    private static final Color RED       = new Color(252, 100,  83);
    private static final Color YELLOW    = new Color(246, 194,  62);
    private static final Color WHITE     = Color.WHITE;
    private static final Color TEXT_DARK = new Color(30, 41, 59);
    private static final Color TEXT_GRAY = new Color(107, 114, 128);

    private static final Font FONT_TITLE  = new Font("Segoe UI", Font.BOLD,  22);
    private static final Font FONT_LABEL  = new Font("Segoe UI", Font.BOLD,  13);
    private static final Font FONT_PLAIN  = new Font("Segoe UI", Font.PLAIN, 13);
    private static final Font FONT_SMALL  = new Font("Segoe UI", Font.PLAIN, 11);
    private static final Font FONT_CARD   = new Font("Segoe UI", Font.BOLD,  24);
    private static final Font FONT_NAV    = new Font("Segoe UI", Font.PLAIN, 14);

    private final TransactionDAO dao = new TransactionDAO();
    private final BudgetDAO      budgetDao = new BudgetDAO();
    private final CategoryDAO    categoryDao = new CategoryDAO();
    private final CardLayout     cards = new CardLayout();
    private final JPanel         mainPanel = new JPanel(cards);

    private int currentUserId() { return 1; }

    // Shared table model
    private DefaultTableModel txnTableModel;

    public SmartSpendUI() {
        super("SmartSpend – Personal Finance Manager");
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setSize(1100, 700);
        setMinimumSize(new Dimension(900, 600));
        setLocationRelativeTo(null);
        setLayout(new BorderLayout());

        add(buildSidebar(), BorderLayout.WEST);

        mainPanel.setBackground(BG);
        mainPanel.add(buildDashboard(),    "dashboard");
        mainPanel.add(buildAddPanel(),     "add");
        mainPanel.add(buildTransactions(), "transactions");
        mainPanel.add(buildBudget(),       "budget");
        mainPanel.add(buildForecast(),     "forecast");
        add(mainPanel, BorderLayout.CENTER);

        cards.show(mainPanel, "dashboard");
        setVisible(true);
        refreshDashboard();
    }

    // ═══════════════════════════════════════════════════════════
    //  SIDEBAR
    // ═══════════════════════════════════════════════════════════
    private JPanel buildSidebar() {
        JPanel sidebar = new JPanel();
        sidebar.setBackground(SIDEBAR);
        sidebar.setPreferredSize(new Dimension(200, 0));
        sidebar.setLayout(new BoxLayout(sidebar, BoxLayout.Y_AXIS));
        sidebar.setBorder(BorderFactory.createEmptyBorder(20, 10, 20, 10));

        // Logo
        JLabel logo = new JLabel("SmartSpend");
        logo.setFont(new Font("Segoe UI", Font.BOLD, 16));
        logo.setForeground(WHITE);
        logo.setAlignmentX(Component.CENTER_ALIGNMENT);
        logo.setBorder(BorderFactory.createEmptyBorder(0, 0, 30, 0));
        sidebar.add(logo);

        String[][] navItems = {
            {"Dashboard","dashboard"},
            {"Add Entry","add"},
            {"Transactions","transactions"},
            {"Budget","budget"},
            {"Forecast","forecast"},
        };

        for (String[] item : navItems) {
            sidebar.add(navButton(item[0], item[1]));
            sidebar.add(Box.createRigidArea(new Dimension(0, 6)));
        }

        sidebar.add(Box.createVerticalGlue());

        JLabel footer = new JLabel("Personal Finance Manager");
        footer.setFont(FONT_SMALL);
        footer.setForeground(new Color(148, 163, 184));
        footer.setAlignmentX(Component.CENTER_ALIGNMENT);
        sidebar.add(footer);

        return sidebar;
    }

    private JButton navButton(String text, String card) {
        JButton btn = new JButton(text);
        btn.setFont(FONT_NAV);
        btn.setForeground(new Color(203, 213, 225));
        btn.setBackground(SIDEBAR);
        btn.setBorderPainted(false);
        btn.setFocusPainted(false);
        btn.setHorizontalAlignment(SwingConstants.LEFT);
        btn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 40));
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.addMouseListener(new MouseAdapter() {
            public void mouseEntered(MouseEvent e) { btn.setBackground(new Color(51, 65, 85)); }
            public void mouseExited(MouseEvent e)  { btn.setBackground(SIDEBAR); }
        });
        btn.addActionListener(e -> {
            cards.show(mainPanel, card);
            if (card.equals("dashboard"))    refreshDashboard();
            if (card.equals("transactions")) refreshTransactionTable();
            if (card.equals("budget"))       refreshBudget();
            if (card.equals("forecast"))     refreshForecast();
        });
        return btn;
    }

    // ═══════════════════════════════════════════════════════════
    //  DASHBOARD
    // ═══════════════════════════════════════════════════════════
    private JLabel lblIncome, lblExpense, lblSavings, lblHealth;
    private JPanel categoryPanel, monthlyPanel;

    private JPanel buildDashboard() {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel title = new JLabel("Dashboard");
        title.setFont(FONT_TITLE);
        title.setForeground(TEXT_DARK);
        panel.add(title, BorderLayout.NORTH);

        // Cards row
        JPanel cardsRow = new JPanel(new GridLayout(1, 4, 16, 0));
        cardsRow.setOpaque(false);
        lblIncome  = new JLabel("Rs. 0");
        lblExpense = new JLabel("Rs. 0");
        lblSavings = new JLabel("Rs. 0");
        lblHealth  = new JLabel("--");
        cardsRow.add(summaryCard("Total Income",  lblIncome,  GREEN));
        cardsRow.add(summaryCard("Total Expense", lblExpense, RED));
        cardsRow.add(summaryCard("Net Savings",   lblSavings, ACCENT));
        cardsRow.add(summaryCard("Health Status", lblHealth,  YELLOW));

        // Bottom two panels
        categoryPanel = new JPanel();
        categoryPanel.setBackground(WHITE);
        categoryPanel.setBorder(cardBorder("Category Breakdown"));
        categoryPanel.setLayout(new BoxLayout(categoryPanel, BoxLayout.Y_AXIS));

        monthlyPanel = new JPanel();
        monthlyPanel.setBackground(WHITE);
        monthlyPanel.setBorder(cardBorder("Monthly Summary"));
        monthlyPanel.setLayout(new BoxLayout(monthlyPanel, BoxLayout.Y_AXIS));

        JPanel bottom = new JPanel(new GridLayout(1, 2, 16, 0));
        bottom.setOpaque(false);
        bottom.add(new JScrollPane(categoryPanel));
        bottom.add(new JScrollPane(monthlyPanel));

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(cardsRow, BorderLayout.NORTH);
        center.add(bottom,   BorderLayout.CENTER);
        panel.add(center, BorderLayout.CENTER);

        return panel;
    }

    private void refreshDashboard() {
        try {
            // For demo purposes, use user ID 1 (this should be replaced with actual user session)
            int demoUserId = 1;
            double income = dao.getTotalIncome(demoUserId);
            double expense = dao.getTotalExpenses(demoUserId);
            double savings = income - expense;
            double savRate = income > 0 ? (savings / income) * 100 : 0;

            List<Double> monthly = dao.getMonthlyExpenseTotals(demoUserId);
            double growth = 0;
            if (monthly.size() >= 2) {
                double prev = monthly.get(monthly.size() - 2);
                double curr = monthly.get(monthly.size() - 1);
                growth = prev > 0 ? ((curr - prev) / prev) * 100 : 0;
            }

            lblIncome.setText(String.format("Rs. %,.0f", income));
            lblExpense.setText(String.format("Rs. %,.0f", expense));
            lblSavings.setText(String.format("Rs. %,.0f", savings));
            String health = ForecastingService.healthStatus(savRate, growth);
            lblHealth.setText(health);

            // Category breakdown bars
            categoryPanel.removeAll();
            categoryPanel.add(Box.createRigidArea(new Dimension(0, 6)));
            Map<String, Double> catExpenses = dao.getCategoryExpenses(demoUserId);
            if (catExpenses.isEmpty()) {
                categoryPanel.add(new JLabel("No expense data for category breakdown."));
            } else {
                for (Map.Entry<String, Double> entry : catExpenses.entrySet()) {
                    String cat = entry.getKey();
                    double amt = entry.getValue();
                    double pct = expense > 0 ? amt / expense : 0;
                    categoryPanel.add(categoryRow(cat, amt, pct));
                }
            }
            categoryPanel.add(Box.createRigidArea(new Dimension(0, 10)));
            categoryPanel.revalidate(); categoryPanel.repaint();

            // Monthly summary rows
            monthlyPanel.removeAll();
            monthlyPanel.add(monthlyHeader());
            List<Map<String, Object>> monthlySummary = dao.getMonthlyIncomeExpense(demoUserId);
            if (monthlySummary.isEmpty()) {
                monthlyPanel.add(new JLabel("No monthly summary data available."));
            } else {
                for (Map<String, Object> row : monthlySummary) {
                    String mo = (String) row.get("month");
                    double inc = (Double) row.get("income");
                    double exp = (Double) row.get("expense");
                    monthlyPanel.add(monthlyRow(mo, inc, exp));
                }
            }
            monthlyPanel.revalidate(); monthlyPanel.repaint();

        } catch (SQLException e) {
            showError("DB Error: " + e.getMessage());
        }
    }

    private JPanel summaryCard(String title, JLabel valueLabel, Color accent) {
        JPanel card = new JPanel(new BorderLayout(0, 8));
        card.setBackground(WHITE);
        card.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(229, 231, 235), 1, true),
            BorderFactory.createEmptyBorder(16, 16, 16, 16)
        ));
        JLabel t = new JLabel(title);
        t.setFont(FONT_SMALL);
        t.setForeground(TEXT_GRAY);

        valueLabel.setFont(FONT_CARD);
        valueLabel.setForeground(accent);

        card.add(t, BorderLayout.NORTH);
        card.add(valueLabel, BorderLayout.CENTER);
        return card;
    }

    private JPanel categoryRow(String cat, double amount, double pct) {
        JPanel row = new JPanel(new BorderLayout(8, 0));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(0, 12, 0, 12));

        JLabel lbl = new JLabel(cat);
        lbl.setFont(FONT_PLAIN);
        lbl.setPreferredSize(new Dimension(110, 20));

        JProgressBar bar = new JProgressBar(0, 100);
        bar.setValue((int)(pct * 100));
        bar.setBackground(new Color(229, 231, 235));
        bar.setForeground(RED);
        bar.setBorderPainted(false);
        bar.setPreferredSize(new Dimension(0, 12));

        JLabel amt = new JLabel(String.format("Rs.%,.0f", amount));
        amt.setFont(FONT_SMALL);
        amt.setForeground(TEXT_GRAY);
        amt.setPreferredSize(new Dimension(80, 20));
        amt.setHorizontalAlignment(SwingConstants.RIGHT);

        row.add(lbl, BorderLayout.WEST);
        row.add(bar, BorderLayout.CENTER);
        row.add(amt, BorderLayout.EAST);
        return row;
    }

    private JPanel monthlyHeader() {
        JPanel h = new JPanel(new GridLayout(1, 4));
        h.setBackground(new Color(248, 250, 252));
        h.setBorder(BorderFactory.createEmptyBorder(6, 12, 6, 12));
        for (String s : new String[]{"Month", "Income", "Expense", "Savings"}) {
            JLabel l = new JLabel(s); l.setFont(FONT_LABEL); l.setForeground(TEXT_GRAY);
            h.add(l);
        }
        return h;
    }

    private JPanel monthlyRow(String mo, double inc, double exp) {
        JPanel row = new JPanel(new GridLayout(1, 4));
        row.setOpaque(false);
        row.setBorder(BorderFactory.createEmptyBorder(5, 12, 5, 12));
        double sav = inc - exp;
        JLabel[] labels = {
            new JLabel(mo),
            new JLabel(String.format("Rs.%,.0f", inc)),
            new JLabel(String.format("Rs.%,.0f", exp)),
            new JLabel(String.format("Rs.%,.0f", sav))
        };
        labels[0].setFont(FONT_PLAIN);
        labels[1].setForeground(GREEN);  labels[1].setFont(FONT_PLAIN);
        labels[2].setForeground(RED);    labels[2].setFont(FONT_PLAIN);
        labels[3].setForeground(sav >= 0 ? GREEN : RED); labels[3].setFont(FONT_PLAIN);
        for (JLabel l : labels) row.add(l);
        return row;
    }

    // ═══════════════════════════════════════════════════════════
    //  ADD ENTRY
    // ═══════════════════════════════════════════════════════════
    private JPanel buildAddPanel() {
        JPanel outer = new JPanel(new GridBagLayout());
        outer.setBackground(BG);
        outer.setBorder(BorderFactory.createEmptyBorder(20, 20, 20, 20));

        JPanel form = new JPanel();
        form.setBackground(WHITE);
        form.setLayout(new BoxLayout(form, BoxLayout.Y_AXIS));
        form.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(229, 231, 235), 1, true),
            BorderFactory.createEmptyBorder(28, 32, 28, 32)
        ));
        form.setPreferredSize(new Dimension(520, 520));
        form.setMaximumSize(new Dimension(520, Integer.MAX_VALUE));
        form.setAlignmentX(Component.CENTER_ALIGNMENT);

        JLabel title = new JLabel("Add Transaction");
        title.setFont(FONT_TITLE); title.setForeground(TEXT_DARK);
        title.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(title);
        form.add(vgap(18));

        // Type toggle
        JPanel typeRow = new JPanel(new GridLayout(1, 2, 8, 0));
        typeRow.setOpaque(false); typeRow.setMaximumSize(new Dimension(Integer.MAX_VALUE, 38));
        JToggleButton btnInc = new JToggleButton("💰 Income");
        JToggleButton btnExp = new JToggleButton("💸 Expense");
        btnInc.setOpaque(true); btnExp.setOpaque(true);
        ButtonGroup bg = new ButtonGroup();
        bg.add(btnInc); bg.add(btnExp);
        btnInc.setSelected(true);
        styleToggle(btnInc);
        styleToggle(btnExp);
        typeRow.add(btnInc); typeRow.add(btnExp);
        typeRow.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(typeRow);
        form.add(vgap(16));

        // Amount
        form.add(formLabel("Amount (Rs.)"));
        JTextField amtField = formField("e.g. 5000");
        form.add(amtField); form.add(vgap(12));

        // Category
        form.add(formLabel("Category"));
        int demoUserId = 1;
        List<Category> categories;
        try {
            categories = categoryDao.findByUserId(demoUserId);
        } catch (SQLException e) {
            categories = new ArrayList<>();
        }
        String[] catNames = categories.stream().map(Category::getName).toArray(String[]::new);
        JComboBox<String> catBox = new JComboBox<>(catNames);
        catBox.setFont(FONT_PLAIN); catBox.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        catBox.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(catBox); form.add(vgap(12));

        ItemListener toggleListener = e -> {
            if (e.getStateChange() == ItemEvent.SELECTED || e.getStateChange() == ItemEvent.DESELECTED) {
                styleToggle(btnInc);
                styleToggle(btnExp);
            }
        };
        btnInc.addItemListener(toggleListener);
        btnExp.addItemListener(toggleListener);

        // Date
        form.add(formLabel("Date (yyyy-MM-dd)"));
        JTextField dateField = formField(LocalDate.now().toString());
        dateField.setText(LocalDate.now().toString());
        form.add(dateField); form.add(vgap(12));

        // Description
        form.add(formLabel("Description"));
        JTextField descField = formField("Optional description");
        form.add(descField); form.add(vgap(20));

        // CSV Upload Section
        JSeparator sep = new JSeparator();
        sep.setMaximumSize(new Dimension(Integer.MAX_VALUE, 1));
        form.add(sep);
        form.add(vgap(15));

        JLabel csvLabel = new JLabel("Bulk Import");
        csvLabel.setFont(FONT_LABEL); csvLabel.setForeground(TEXT_DARK);
        csvLabel.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(csvLabel);
        form.add(vgap(8));

        JLabel csvInfo = new JLabel("<html><i>Upload CSV file with columns: date, type, category, amount, description</i></html>");
        csvInfo.setFont(FONT_SMALL); csvInfo.setForeground(TEXT_GRAY);
        csvInfo.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(csvInfo);
        form.add(vgap(12));

        JButton csvUploadBtn = new JButton("📂 Upload CSV File");
        csvUploadBtn.setFont(FONT_LABEL);
        csvUploadBtn.setBackground(new Color(33, 150, 243));
        csvUploadBtn.setForeground(WHITE);
        csvUploadBtn.setBorderPainted(false);
        csvUploadBtn.setFocusPainted(false);
        csvUploadBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        csvUploadBtn.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        csvUploadBtn.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(csvUploadBtn);

        JLabel csvStatusLbl = new JLabel(" ");
        csvStatusLbl.setFont(FONT_PLAIN); csvStatusLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(vgap(8)); form.add(csvStatusLbl);

        csvUploadBtn.addActionListener(e -> importTransactionsFromCSV(csvStatusLbl, categoryDao, demoUserId));

        // Submit
        JButton submit = new JButton("Save Transaction");
        submit.setFont(FONT_LABEL);
        submit.setBackground(ACCENT);
        submit.setForeground(WHITE);
        submit.setBorderPainted(false);
        submit.setFocusPainted(false);
        submit.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        submit.setMaximumSize(new Dimension(Integer.MAX_VALUE, 42));
        submit.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(submit);

        JLabel statusLbl = new JLabel(" ");
        statusLbl.setFont(FONT_PLAIN); statusLbl.setAlignmentX(Component.LEFT_ALIGNMENT);
        form.add(vgap(10)); form.add(statusLbl);

        submit.addActionListener(e -> {
            String type = btnInc.isSelected() ? "INCOME" : "EXPENSE";
            String amtStr = amtField.getText().trim();
            String cat  = (String) catBox.getSelectedItem();
            String dateStr = dateField.getText().trim();
            String desc = descField.getText().trim();
            try {
                double amount = Double.parseDouble(amtStr);
                if (amount <= 0) throw new NumberFormatException();
                LocalDate date = LocalDate.parse(dateStr);
                Optional<Category> catOpt = categoryDao.findByNameAndUserId(cat, demoUserId);
                if (catOpt.isPresent()) {
                    dao.createTransaction(demoUserId, catOpt.get().getId(), type, amount, desc, date);
                    statusLbl.setForeground(GREEN);
                    statusLbl.setText("✓ " + type + " of Rs." + String.format("%,.0f", amount) + " saved!");
                    amtField.setText("");
                    descField.setText("");
                    dateField.setText(LocalDate.now().toString());
                    refreshTransactionTable();
                } else {
                    statusLbl.setForeground(RED);
                    statusLbl.setText("✗ Category not found.");
                }
            } catch (NumberFormatException ex) {
                statusLbl.setForeground(RED); statusLbl.setText("✗ Enter a valid positive amount.");
            } catch (DateTimeParseException ex) {
                statusLbl.setForeground(RED); statusLbl.setText("✗ Date must be yyyy-MM-dd.");
            } catch (SQLException ex) {
                statusLbl.setForeground(RED); statusLbl.setText("✗ DB error: " + ex.getMessage());
            }
        });

        GridBagConstraints gbc = new GridBagConstraints();
        gbc.gridx = 0;
        gbc.gridy = 0;
        gbc.anchor = GridBagConstraints.NORTH;
        gbc.fill = GridBagConstraints.HORIZONTAL;
        outer.add(form, gbc);
        return outer;
    }

    // ═══════════════════════════════════════════════════════════
    //  TRANSACTIONS TABLE
    // ═══════════════════════════════════════════════════════════
    private JComboBox<String> categoryFilterComboBox;
    private JButton filterButton, clearFilterButton;
    private Category currentFilterCategory = null;

    private JPanel buildTransactions() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("All Transactions");
        title.setFont(FONT_TITLE); title.setForeground(TEXT_DARK);
        
        JPanel btnPanel = new JPanel();
        btnPanel.setOpaque(false);
        btnPanel.setLayout(new BoxLayout(btnPanel, BoxLayout.X_AXIS));
        btnPanel.add(Box.createHorizontalGlue());
        
        JButton exportBtn = new JButton("📥 Export CSV");
        exportBtn.setFont(FONT_PLAIN);
        exportBtn.setBackground(ACCENT); exportBtn.setForeground(WHITE);
        exportBtn.setBorderPainted(false); exportBtn.setFocusPainted(false);
        exportBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        exportBtn.setPreferredSize(new Dimension(130, 36));
        
        JButton del = new JButton("🗑 Delete Selected");
        del.setFont(FONT_PLAIN);
        del.setBackground(RED); del.setForeground(WHITE);
        del.setBorderPainted(false); del.setFocusPainted(false);
        del.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        del.setPreferredSize(new Dimension(150, 36));
        
        btnPanel.add(exportBtn);
        btnPanel.add(Box.createRigidArea(new Dimension(8, 0)));
        btnPanel.add(del);
        top.add(title, BorderLayout.WEST);
        top.add(btnPanel, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);

        // Filter section
        JPanel filterPanel = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 5));
        filterPanel.setOpaque(false);
        filterPanel.setBorder(BorderFactory.createEmptyBorder(10, 0, 10, 0));

        JLabel filterLabel = new JLabel("Filter by Category:");
        filterLabel.setFont(FONT_LABEL);
        filterLabel.setForeground(TEXT_DARK);

        categoryFilterComboBox = new JComboBox<>();
        categoryFilterComboBox.setFont(FONT_PLAIN);
        categoryFilterComboBox.addItem("All Categories");
        loadCategoriesForFilter();

        filterButton = new JButton("Apply Filter");
        filterButton.setFont(FONT_PLAIN);
        filterButton.setBackground(new Color(34, 197, 94));
        filterButton.setForeground(WHITE);
        filterButton.setBorderPainted(false);
        filterButton.setFocusPainted(false);
        filterButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        filterButton.setPreferredSize(new Dimension(120, 32));

        clearFilterButton = new JButton("Clear Filter");
        clearFilterButton.setFont(FONT_PLAIN);
        clearFilterButton.setBackground(new Color(156, 163, 175));
        clearFilterButton.setForeground(WHITE);
        clearFilterButton.setBorderPainted(false);
        clearFilterButton.setFocusPainted(false);
        clearFilterButton.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        clearFilterButton.setPreferredSize(new Dimension(120, 32));

        filterPanel.add(filterLabel);
        filterPanel.add(categoryFilterComboBox);
        filterPanel.add(filterButton);
        filterPanel.add(clearFilterButton);

        panel.add(filterPanel, BorderLayout.CENTER);

        String[] cols = {"ID", "Type", "Category", "Amount (Rs.)", "Date"};
        txnTableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(txnTableModel);
        table.setFont(FONT_PLAIN);
        table.setRowHeight(30);
        table.getTableHeader().setFont(FONT_LABEL);
        table.getTableHeader().setBackground(new Color(248, 250, 252));
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setGridColor(new Color(229, 231, 235));
        table.setShowVerticalLines(false);

        // Color rows by type
        table.setDefaultRenderer(Object.class, new DefaultTableCellRenderer() {
            public Component getTableCellRendererComponent(JTable t, Object v,
                    boolean sel, boolean foc, int r, int c) {
                Component comp = super.getTableCellRendererComponent(t, v, sel, foc, r, c);
                if (!sel) {
                    String type = (String) t.getValueAt(r, 1);
                    comp.setBackground("INCOME".equals(type)
                        ? new Color(240, 253, 244) : new Color(254, 242, 242));
                }
                return comp;
            }
        });

        del.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { showError("Select a row first."); return; }
            int id = (int) txnTableModel.getValueAt(row, 0);
            int confirm = JOptionPane.showConfirmDialog(this,
                "Delete transaction ID " + id + "?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try { dao.deleteTransaction(id); refreshTransactionTable(); }
                catch (SQLException ex) { showError(ex.getMessage()); }
            }
        });

        exportBtn.addActionListener(e -> exportTransactionsToCSV());

        // Filter event handlers
        filterButton.addActionListener(e -> applyCategoryFilter());
        clearFilterButton.addActionListener(e -> clearCategoryFilter());

        JPanel tablePanel = new JPanel(new BorderLayout());
        tablePanel.setOpaque(false);
        tablePanel.add(new JScrollPane(table), BorderLayout.CENTER);
        panel.add(tablePanel, BorderLayout.SOUTH);

        return panel;
    }

    private void refreshTransactionTable() {
        try {
            txnTableModel.setRowCount(0);
            List<Transaction> transactions = dao.findByUserId(1);
            
            // Apply category filter if set
            if (currentFilterCategory != null) {
                transactions = transactions.stream()
                    .filter(t -> t.getCategoryId() == currentFilterCategory.getId())
                    .toList();
            }
            
            for (Transaction t : transactions) {
                String catName = getCategoryName(t.getCategoryId());
                txnTableModel.addRow(new Object[]{
                    t.getId(),
                    t.getType(),
                    catName,
                    String.format("%,.0f", t.getAmount()),
                    t.getDate().toString()
                });
            }
        } catch (SQLException e) {
            showError("Error loading transactions: " + e.getMessage());
        }
    }

    private void loadCategoriesForFilter() {
        try {
            List<Category> categories = categoryDao.findByUserId(1); // Using demo user ID
            categoryFilterComboBox.removeAllItems();
            categoryFilterComboBox.addItem("All Categories");
            for (Category cat : categories) {
                categoryFilterComboBox.addItem(cat.getName());
            }
        } catch (SQLException e) {
            showError("Error loading categories for filter: " + e.getMessage());
        }
    }

    private void applyCategoryFilter() {
        String selectedCategoryName = (String) categoryFilterComboBox.getSelectedItem();
        if ("All Categories".equals(selectedCategoryName)) {
            currentFilterCategory = null;
        } else {
            try {
                Optional<Category> categoryOpt = categoryDao.findByNameAndUserId(selectedCategoryName, 1);
                currentFilterCategory = categoryOpt.orElse(null);
            } catch (SQLException e) {
                showError("Error finding category: " + e.getMessage());
                currentFilterCategory = null;
            }
        }
        refreshTransactionTable();
    }

    private void clearCategoryFilter() {
        categoryFilterComboBox.setSelectedItem("All Categories");
        currentFilterCategory = null;
        refreshTransactionTable();
    }

    private String getCategoryName(int categoryId) {
        try {
            Optional<Category> categoryOpt = categoryDao.findById(categoryId);
            return categoryOpt.map(Category::getName).orElse("Unknown");
        } catch (SQLException e) {
            return "Unknown";
        }
    }

    private void exportTransactionsToCSV() {
        try {
            JFileChooser fileChooser = new JFileChooser();
            fileChooser.setDialogTitle("Save Transactions as CSV");
            fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
            fileChooser.setSelectedFile(new java.io.File("SmartSpend_Transactions.csv"));
            
            int result = fileChooser.showSaveDialog(this);
            if (result != JFileChooser.APPROVE_OPTION) return;
            
            java.io.File file = fileChooser.getSelectedFile();
            try (java.io.PrintWriter writer = new java.io.PrintWriter(file)) {
                // Write header
                writer.println("ID,Type,Category,Amount (Rs.),Date");
                
                // Write all transactions from table
                for (int i = 0; i < txnTableModel.getRowCount(); i++) {
                    StringBuilder line = new StringBuilder();
                    for (int j = 0; j < txnTableModel.getColumnCount(); j++) {
                        Object value = txnTableModel.getValueAt(i, j);
                        String cellValue = value != null ? value.toString() : "";
                        
                        // Escape quotes and wrap in quotes if contains comma
                        if (cellValue.contains(",") || cellValue.contains("\"")) {
                            cellValue = "\"" + cellValue.replace("\"", "\"\"") + "\"";
                        }
                        
                        line.append(cellValue);
                        if (j < txnTableModel.getColumnCount() - 1) {
                            line.append(",");
                        }
                    }
                    writer.println(line.toString());
                }
                writer.flush();
                JOptionPane.showMessageDialog(this, 
                    "✓ Transactions exported successfully!\n\nFile: " + file.getAbsolutePath(), 
                    "Export Complete", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (Exception ex) {
            showError("Export failed: " + ex.getMessage());
        }
    }

    // ═══════════════════════════════════════════════════════════
    //  BUDGET
    // ═══════════════════════════════════════════════════════════
    private DefaultTableModel budgetTableModel;

    private JPanel buildBudget() {
        JPanel panel = new JPanel(new BorderLayout(0, 12));
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JPanel top = new JPanel(new BorderLayout());
        top.setOpaque(false);
        JLabel title = new JLabel("Budget Management");
        title.setFont(FONT_TITLE); title.setForeground(TEXT_DARK);
        
        JPanel btnPanel = new JPanel(new FlowLayout(FlowLayout.RIGHT, 8, 0));
        btnPanel.setOpaque(false);
        JButton refreshBtn = new JButton("Refresh");
        refreshBtn.setFont(FONT_PLAIN);
        refreshBtn.setBackground(ACCENT); refreshBtn.setForeground(WHITE);
        refreshBtn.setBorderPainted(false); refreshBtn.setFocusPainted(false);
        refreshBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        refreshBtn.addActionListener(e -> refreshBudget());
        
        JButton addBtn = new JButton("Add Budget");
        addBtn.setFont(FONT_PLAIN);
        addBtn.setBackground(GREEN); addBtn.setForeground(WHITE);
        addBtn.setBorderPainted(false); addBtn.setFocusPainted(false);
        addBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        addBtn.addActionListener(e -> showAddBudgetDialog());
        
        JButton delBtn = new JButton("Delete Selected");
        delBtn.setFont(FONT_PLAIN);
        delBtn.setBackground(RED); delBtn.setForeground(WHITE);
        delBtn.setBorderPainted(false); delBtn.setFocusPainted(false);
        delBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        
        btnPanel.add(refreshBtn);
        btnPanel.add(addBtn);
        btnPanel.add(delBtn);
        top.add(title, BorderLayout.WEST);
        top.add(btnPanel, BorderLayout.EAST);
        panel.add(top, BorderLayout.NORTH);

        String[] cols = {"Category", "Budget Limit (Rs.)", "Spent This Month (Rs.)", "Remaining (Rs.)", "Status"};
        budgetTableModel = new DefaultTableModel(cols, 0) {
            public boolean isCellEditable(int r, int c) { return false; }
        };
        JTable table = new JTable(budgetTableModel);
        table.setFont(FONT_PLAIN);
        table.setRowHeight(30);
        table.getTableHeader().setFont(FONT_LABEL);
        table.getTableHeader().setBackground(new Color(248, 250, 252));
        table.setSelectionBackground(new Color(219, 234, 254));
        table.setGridColor(new Color(229, 231, 235));
        table.setShowVerticalLines(false);

        // Set column widths
        table.getColumnModel().getColumn(0).setPreferredWidth(100);
        table.getColumnModel().getColumn(1).setPreferredWidth(120);
        table.getColumnModel().getColumn(2).setPreferredWidth(120);
        table.getColumnModel().getColumn(3).setPreferredWidth(120);
        table.getColumnModel().getColumn(4).setPreferredWidth(80);

        // Center align numeric columns
        DefaultTableCellRenderer centerRenderer = new DefaultTableCellRenderer();
        centerRenderer.setHorizontalAlignment(SwingConstants.CENTER);
        
        // Color status column and center numeric columns
        // Remaining Column Color (Column index 3)
table.getColumnModel().getColumn(3)
    .setCellRenderer(new DefaultTableCellRenderer() {

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value,
            boolean isSelected, boolean hasFocus,
            int row, int column) {

        Component comp = super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);

        try {
            double remaining = Double.parseDouble(value.toString().replace(",", ""));
            if (remaining < 0) {
                comp.setForeground(Color.RED);
            } else {
                comp.setForeground(new Color(0, 128, 0)); // Green
            }
        } catch (NumberFormatException e) {
            comp.setForeground(Color.BLACK); // Default for non-numeric
        }

        return comp;
    }
});
// Status Column Color (Column index 4)
table.getColumnModel().getColumn(4)
    .setCellRenderer(new DefaultTableCellRenderer() {

    @Override
    public Component getTableCellRendererComponent(
            JTable table, Object value,
            boolean isSelected, boolean hasFocus,
            int row, int column) {

        Component comp = super.getTableCellRendererComponent(
                table, value, isSelected, hasFocus, row, column);

        String status = value.toString();

        if (status.equalsIgnoreCase("Over Budget")) {
            comp.setForeground(Color.RED);
        }
        else if (status.equalsIgnoreCase("Good")) {
            comp.setForeground(new Color(0, 128, 0));
        }

        return comp;
    }
});

        delBtn.addActionListener(e -> {
            int row = table.getSelectedRow();
            if (row < 0) { showError("Select a budget to delete."); return; }
            String cat = (String) budgetTableModel.getValueAt(row, 0);
            int confirm = JOptionPane.showConfirmDialog(this,
                "Delete budget for " + cat + "?", "Confirm", JOptionPane.YES_NO_OPTION);
            if (confirm == JOptionPane.YES_OPTION) {
                try {
                    int userId = currentUserId();
                    Optional<Category> categoryOpt = categoryDao.findByNameAndUserId(cat, userId);
                    if (categoryOpt.isPresent()) {
                        Category category = categoryOpt.get();
                        Optional<Budget> budgetOpt = budgetDao.findByUserIdAndCategoryId(userId, category.getId());
                        if (budgetOpt.isPresent()) {
                            Budget budget = budgetOpt.get();
                            budgetDao.deleteBudget(budget.getId());
                            refreshBudget();
                            JOptionPane.showMessageDialog(this, "Budget deleted.", "Success", JOptionPane.INFORMATION_MESSAGE);
                        } else {
                            showError("Budget not found.");
                        }
                    } else {
                        showError("Category not found.");
                    }
                } catch (SQLException ex) {
                    showError(ex.getMessage());
                }
            }
        });

        panel.add(new JScrollPane(table), BorderLayout.CENTER);
        return panel;
    }

    private void refreshBudget() {
        try {
            int userId = currentUserId();
            budgetTableModel.setRowCount(0);
            List<Budget> budgets;
            try {
                budgets = budgetDao.findByUserId(userId);
            } catch (SQLException e) {
                budgets = new ArrayList<>(); // Fallback
            }
            if (budgets.isEmpty()) {
                budgetTableModel.addRow(new Object[]{"No budgets set", "--", "--", "--", "--"});
                return;
            }

            Map<Integer, Double> spentThisMonth;
            try {
                spentThisMonth = budgetDao.getCurrentMonthExpenses(userId);
            } catch (SQLException e) {
                spentThisMonth = new HashMap<>(); // Fallback
            }
            for (Budget budget : budgets) {
                String category;
                try {
                    category = categoryDao.findById(budget.getCategoryId())
                        .map(Category::getName)
                        .orElse("Category " + budget.getCategoryId());
                } catch (SQLException e) {
                    category = "Category " + budget.getCategoryId();
                }
                double spent = spentThisMonth.getOrDefault(budget.getCategoryId(), 0.0);
                double remaining = budget.getBudgetLimit() - spent;
                String status = spent > budget.getBudgetLimit() ? "Over Budget"
                    : spent > budget.getBudgetLimit() * 0.8 ? "Warning"
                    : "Good";
                budgetTableModel.addRow(new Object[]{
                    category,
                    String.format("%,.0f", budget.getBudgetLimit()),
                    String.format("%,.0f", spent),
                    String.format("%,.0f", remaining),
                    status
                });
            }
        } catch (Exception ex) {
            showError("Budget refresh error: " + ex.getMessage());
        }
    }

    private void showAddBudgetDialog() {
        JDialog dialog = new JDialog(this, "Add Budget", true);
        dialog.setSize(300, 220);
        dialog.setLocationRelativeTo(this);
        dialog.setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 8, 8, 8);
        gbc.fill = GridBagConstraints.HORIZONTAL;

        gbc.gridx = 0; gbc.gridy = 0;
        dialog.add(new JLabel("Category:"), gbc);
        int userId = currentUserId();
        List<Category> categories;
        try {
            categories = categoryDao.findByUserId(userId);
        } catch (SQLException e) {
            categories = new ArrayList<>(); // Fallback to empty
        }
        String[] expenseCats;
        if (categories.isEmpty()) {
            expenseCats = new String[]{"Food", "Rent", "Transport", "Health", "Shopping", "Entertainment", "Education", "Other"};
        } else {
            expenseCats = categories.stream().map(Category::getName).toArray(String[]::new);
        }
        JComboBox<String> catBox = new JComboBox<>(expenseCats);
        catBox.setFont(FONT_PLAIN);
        gbc.gridx = 1;
        dialog.add(catBox, gbc);

        gbc.gridx = 0; gbc.gridy = 1;
        dialog.add(new JLabel("Budget Limit (Rs.):"), gbc);
        JTextField limitField = new JTextField(15);
        limitField.setFont(FONT_PLAIN);
        gbc.gridx = 1;
        dialog.add(limitField, gbc);

        JButton saveBtn = new JButton("Save");
        saveBtn.setFont(FONT_LABEL);
        saveBtn.setBackground(GREEN);
        saveBtn.setForeground(WHITE);
        saveBtn.setBorderPainted(false);
        saveBtn.setFocusPainted(false);
        saveBtn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        gbc.gridx = 0; gbc.gridy = 2; gbc.gridwidth = 2;
        dialog.add(saveBtn, gbc);

        saveBtn.addActionListener(e -> {
            try {
                String cat = (String) catBox.getSelectedItem();
                double limit = Double.parseDouble(limitField.getText().trim());
                if (limit <= 0) throw new NumberFormatException();
                int localUserId = currentUserId();
                Optional<Category> categoryOpt;
                try {
                    categoryOpt = categoryDao.findByNameAndUserId(cat, localUserId);
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(dialog, "Error finding category: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }
                int categoryId;
                if (categoryOpt.isEmpty()) {
                    try {
                        categoryDao.createCategory(cat, "", localUserId);
                        categoryOpt = categoryDao.findByNameAndUserId(cat, localUserId);
                        if (categoryOpt.isEmpty()) throw new SQLException("Category lookup failed");
                        categoryId = categoryOpt.get().getId();
                    } catch (SQLException ex) {
                        JOptionPane.showMessageDialog(dialog, "Error creating category: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                } else {
                    categoryId = categoryOpt.get().getId();
                }
                try {
                    budgetDao.createBudget(localUserId, categoryId, limit);
                    refreshBudget();
                    dialog.dispose();
                    JOptionPane.showMessageDialog(this, "Budget for " + cat + " set to Rs." + String.format("%,.0f", limit), "Success", JOptionPane.INFORMATION_MESSAGE);
                } catch (SQLException ex) {
                    JOptionPane.showMessageDialog(dialog, "Error creating budget: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
                }
            } catch (NumberFormatException ex) {
                JOptionPane.showMessageDialog(dialog, "Enter a valid positive budget limit", "Error", JOptionPane.ERROR_MESSAGE);
            }
        });

        dialog.setVisible(true);
    }

    // ═══════════════════════════════════════════════════════════
    //  FORECAST
    // ═══════════════════════════════════════════════════════════
    private JLabel lblMA, lblLT, lblCombined, lblGrowth, lblMonths;
    private JLabel lblAdvice;
    private JPanel chartPanel;

    private JPanel buildForecast() {
        JPanel panel = new JPanel(new BorderLayout(0, 16));
        panel.setBackground(BG);
        panel.setBorder(BorderFactory.createEmptyBorder(24, 24, 24, 24));

        JLabel title = new JLabel("Expense Forecast");
        title.setFont(FONT_TITLE); title.setForeground(TEXT_DARK);
        panel.add(title, BorderLayout.NORTH);

        // Chart panel
        chartPanel = new JPanel() {
            protected void paintComponent(Graphics g) {
                super.paintComponent(g);
                drawForecastChart((Graphics2D) g);
            }
        };
        chartPanel.setBackground(WHITE);
        chartPanel.setBorder(new LineBorder(new Color(229,231,235), 1, true));
        chartPanel.setPreferredSize(new Dimension(0, 280));

        JPanel center = new JPanel(new BorderLayout(0, 16));
        center.setOpaque(false);
        center.add(chartPanel, BorderLayout.NORTH);

        JPanel cards = new JPanel(new GridLayout(2, 2, 16, 16));
        cards.setOpaque(false);

        lblMonths   = new JLabel("--");
        lblMA       = new JLabel("Rs. --");
        lblLT       = new JLabel("Rs. --");
        lblCombined = new JLabel("Rs. --");
        lblGrowth   = new JLabel("--%");

        cards.add(forecastCard("Data Months",          lblMonths,   ACCENT));
        cards.add(forecastCard("Moving Average (3mo)", lblMA,       YELLOW));
        cards.add(forecastCard("Linear Trend",         lblLT,       new Color(167,139,250)));
        cards.add(forecastCard("Combined Prediction",  lblCombined, GREEN));

        center.add(cards, BorderLayout.CENTER);

        JPanel growthCard = new JPanel(new BorderLayout(0, 8));
        growthCard.setBackground(WHITE);
        growthCard.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(229,231,235), 1, true),
            BorderFactory.createEmptyBorder(16,16,16,16)
        ));
        JLabel gTitle = new JLabel("Month-over-Month Expense Growth");
        gTitle.setFont(FONT_LABEL); gTitle.setForeground(TEXT_GRAY);
        lblGrowth.setFont(FONT_CARD); lblGrowth.setForeground(RED);
        lblAdvice = new JLabel(" ");
        lblAdvice.setFont(FONT_PLAIN); lblAdvice.setForeground(TEXT_GRAY);
        growthCard.add(gTitle,    BorderLayout.NORTH);
        growthCard.add(lblGrowth, BorderLayout.CENTER);
        growthCard.add(lblAdvice, BorderLayout.SOUTH);

        JPanel bottom = new JPanel(new GridLayout(1, 2, 16, 0));
        bottom.setOpaque(false);
        JPanel note = notePanel();
        bottom.add(growthCard);
        bottom.add(note);

        JPanel wrapper = new JPanel(new BorderLayout(0, 16));
        wrapper.setOpaque(false);
        wrapper.add(center, BorderLayout.CENTER);
        wrapper.add(bottom, BorderLayout.SOUTH);
        panel.add(wrapper, BorderLayout.CENTER);
        return panel;
    }

    private void drawForecastChart(Graphics2D g) {
        try {
            int demoUserId = 1;
            LinkedHashMap<String, Double> monthlyData = dao.getMonthlyExpenseTotalsByMonth(demoUserId);
            List<Double> monthly = dao.getMonthlyExpenseTotals(demoUserId);
            
            if (monthly.isEmpty()) {
                g.setColor(TEXT_GRAY);
                g.setFont(FONT_SMALL);
                g.drawString("No expense data available for chart", 20, chartPanel.getHeight() / 2);
                return;
            }

            double predicted = ForecastingService.combined(monthly);
            int w = chartPanel.getWidth(), h = chartPanel.getHeight();
            int padding = 40, barWidth = Math.max(30, (w - 2*padding) / (monthlyData.size() + 1));
            
            double maxVal = Math.max(monthlyData.values().stream().mapToDouble(Double::doubleValue).max().orElse(predicted), predicted);
            double scale = (h - 2*padding) / maxVal;
            
            g.setColor(new Color(229,231,235));
            g.drawLine(padding, h - padding, w - padding, h - padding);
            g.drawLine(padding, padding, padding, h - padding);
            
            g.setColor(TEXT_GRAY);
            g.setFont(FONT_SMALL);
            int x = padding + 10;
            int idx = 0;
            for (Map.Entry<String, Double> entry : monthlyData.entrySet()) {
                double val = entry.getValue();
                int barHeight = (int)(val * scale);
                int barY = h - padding - barHeight;
                
                g.setColor(ACCENT);
                g.fillRect(x, barY, barWidth - 10, barHeight);
                g.setColor(new Color(100,100,100));
                g.setStroke(new java.awt.BasicStroke(1));
                g.drawRect(x, barY, barWidth - 10, barHeight);
                
                g.setColor(TEXT_GRAY);
                g.setFont(new Font("Segoe UI", Font.PLAIN, 9));
                String month = entry.getKey();
                g.drawString(month, x - 5, h - padding + 15);
                g.setFont(FONT_SMALL);
                g.drawString("₹" + String.format("%.0f", val), x - 15, barY - 5);
                
                x += barWidth;
                idx++;
            }
            
            int predY = h - padding - (int)(predicted * scale);
            g.setColor(GREEN);
            g.fillRect(x, predY, barWidth - 10, (int)(predicted * scale));
            g.setColor(new Color(100,100,100));
            g.setStroke(new java.awt.BasicStroke(1));
            g.drawRect(x, predY, barWidth - 10, (int)(predicted * scale));
            
            g.setColor(TEXT_GRAY);
            g.setFont(new Font("Segoe UI", Font.PLAIN, 9));
            g.drawString("Pred", x - 2, h - padding + 15);
            g.setFont(FONT_SMALL);
            g.drawString("₹" + String.format("%.0f", predicted), x - 15, predY - 5);
        } catch (SQLException e) {
            System.err.println("Error drawing chart: " + e.getMessage());
        }
    }

    private void refreshForecast() {
        try {
            int demoUserId = 1;
            List<Double> monthly = dao.getMonthlyExpenseTotals(demoUserId);
            int n = monthly.size();
            lblMonths.setText(String.valueOf(n));

            if (n == 0) {
                lblMA.setText("No data"); lblLT.setText("No data");
                lblCombined.setText("No data"); lblGrowth.setText("--");
                return;
            }
            double ma   = ForecastingService.movingAverage(monthly, 3);
            double lt   = ForecastingService.linearTrend(monthly);
            double comb = ForecastingService.combined(monthly);
            lblMA.setText(String.format("Rs. %,.0f", ma));
            lblLT.setText(String.format("Rs. %,.0f", lt));
            lblCombined.setText(String.format("Rs. %,.0f", comb));

            if (n >= 2) {
                double prev = monthly.get(n - 2), curr = monthly.get(n - 1);
                double growth = prev > 0 ? ((curr - prev) / prev) * 100 : 0;
                lblGrowth.setText(String.format("%.1f%%", growth));
                lblGrowth.setForeground(growth > 15 ? RED : (growth > 5 ? YELLOW : GREEN));
                lblAdvice.setText(growth > 15
                    ? "⚠ High growth – review your expenses"
                    : growth > 5
                    ? "Moderate growth – keep an eye on spending"
                    : "✓ Expense growth is under control");
            } else {
                lblGrowth.setText("Need 2+ months");
            }
            if (chartPanel != null) chartPanel.repaint();
        } catch (SQLException e) { showError(e.getMessage()); }
    }

    private JPanel forecastCard(String title, JLabel val, Color color) {
        JPanel c = new JPanel(new BorderLayout(0, 8));
        c.setBackground(WHITE);
        c.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(229,231,235), 1, true),
            BorderFactory.createEmptyBorder(16,16,16,16)
        ));
        JLabel t = new JLabel(title); t.setFont(FONT_SMALL); t.setForeground(TEXT_GRAY);
        val.setFont(FONT_CARD); val.setForeground(color);
        c.add(t, BorderLayout.NORTH); c.add(val, BorderLayout.CENTER);
        return c;
    }

    private JPanel notePanel() {
        JPanel p = new JPanel(); p.setBackground(WHITE);
        p.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(229,231,235),1,true),
            BorderFactory.createEmptyBorder(16,16,16,16)
        ));
        p.setLayout(new BoxLayout(p, BoxLayout.Y_AXIS));
        JLabel h = new JLabel("How predictions work");
        h.setFont(FONT_LABEL); h.setForeground(TEXT_DARK);
        p.add(h); p.add(vgap(10));
        String[] notes = {
            "Moving Average  –  Average of last 3 months' expenses.",
            "Linear Trend    –  Least-squares regression projection.",
            "Combined        –  40% Moving Average + 60% Linear Trend.",
            "More months of data = more accurate forecast."
        };
        for (String n : notes) {
            JLabel l = new JLabel("• " + n); l.setFont(FONT_SMALL); l.setForeground(TEXT_GRAY);
            p.add(l); p.add(vgap(4));
        }
        return p;
    }

    // ═══════════════════════════════════════════════════════════
    //  HELPERS
    // ═══════════════════════════════════════════════════════════
    private Border cardBorder(String title) {
        return BorderFactory.createCompoundBorder(
            BorderFactory.createTitledBorder(
                new LineBorder(new Color(229,231,235),1,true), "  " + title + "  ",
                TitledBorder.LEFT, TitledBorder.TOP, FONT_LABEL, TEXT_GRAY),
            BorderFactory.createEmptyBorder(4, 4, 4, 4)
        );
    }

    private JLabel formLabel(String text) {
        JLabel l = new JLabel(text); l.setFont(FONT_LABEL); l.setForeground(TEXT_DARK);
        l.setAlignmentX(Component.LEFT_ALIGNMENT); return l;
    }

    private JTextField formField(String placeholder) {
        JTextField f = new JTextField();
        f.setFont(FONT_PLAIN);
        f.setMaximumSize(new Dimension(Integer.MAX_VALUE, 36));
        f.setAlignmentX(Component.LEFT_ALIGNMENT);
        f.setBorder(BorderFactory.createCompoundBorder(
            new LineBorder(new Color(209,213,219),1,true),
            BorderFactory.createEmptyBorder(4,8,4,8)
        ));
        return f;
    }

    private void styleToggle(JToggleButton btn) {
        boolean selected = btn.isSelected();
        btn.setFont(FONT_LABEL);
        btn.setFocusPainted(false);
        btn.setBorderPainted(true);
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
        btn.setOpaque(true);
        btn.setBorder(BorderFactory.createLineBorder(selected ? ACCENT : new Color(209,213,219), 1, true));
        if (selected) {
            btn.setBackground(ACCENT);
            btn.setForeground(WHITE);
        } else {
            btn.setBackground(new Color(243,244,246));
            btn.setForeground(TEXT_GRAY);
        }
    }

    private Component vgap(int h) { return Box.createRigidArea(new Dimension(0, h)); }

    private void importTransactionsFromCSV(JLabel statusLabel, CategoryDAO categoryDao, int userId) {
        JFileChooser fileChooser = new JFileChooser();
        fileChooser.setDialogTitle("Import Transactions from CSV");
        fileChooser.setFileSelectionMode(JFileChooser.FILES_ONLY);
        fileChooser.setAcceptAllFileFilterUsed(false);
        fileChooser.addChoosableFileFilter(new javax.swing.filechooser.FileNameExtensionFilter("CSV Files", "csv"));
        
        int result = fileChooser.showOpenDialog(this);
        if (result != JFileChooser.APPROVE_OPTION) return;
        
        java.io.File file = fileChooser.getSelectedFile();
        int imported = 0, skipped = 0;
        StringBuilder warnings = new StringBuilder();
        
        try (BufferedReader reader = new BufferedReader(new FileReader(file))) {
            String headerLine = reader.readLine();
            if (headerLine == null) { showError("CSV file is empty."); return; }
            
            List<String> headers = parseCsvLine(headerLine);
            int dateIdx = -1, typeIdx = -1, catIdx = -1, amtIdx = -1, descIdx = -1;
            for (int i = 0; i < headers.size(); i++) {
                String h = headers.get(i).trim().toLowerCase();
                if (h.contains("date")) dateIdx = i;
                if (h.contains("type")) typeIdx = i;
                if (h.contains("category")) catIdx = i;
                if (h.contains("amount")) amtIdx = i;
                if (h.contains("description")) descIdx = i;
            }
            
            if (dateIdx < 0 || typeIdx < 0 || catIdx < 0 || amtIdx < 0) {
                showError("CSV must have: date, type, category, amount columns");
                return;
            }
            
            String line;
            int lineNum = 1;
            while ((line = reader.readLine()) != null) {
                lineNum++;
                if (line.trim().isEmpty()) continue;
                List<String> values = parseCsvLine(line);
                if (values.size() <= Math.max(Math.max(dateIdx, typeIdx), Math.max(catIdx, amtIdx))) {
                    skipped++; warnings.append("Line ").append(lineNum).append(": incomplete.\n");
                    continue;
                }
                
                try {
                    String dateStr = values.get(dateIdx).trim();
                    String typeStr = values.get(typeIdx).trim().toUpperCase();
                    String catStr = values.get(catIdx).trim();
                    String amtStr = values.get(amtIdx).trim();
                    String descStr = descIdx >= 0 && descIdx < values.size() ? values.get(descIdx).trim() : "";
                    
                    if (catStr.isEmpty() || dateStr.isEmpty() || amtStr.isEmpty() || typeStr.isEmpty())
                        throw new IllegalArgumentException("Missing required fields");
                    
                    if (!typeStr.equals("INCOME") && !typeStr.equals("EXPENSE"))
                        typeStr = typeStr.startsWith("I") ? "INCOME" : "EXPENSE";
                    
                    LocalDate date = LocalDate.parse(dateStr);
                    double amount = Double.parseDouble(amtStr);
                    if (amount <= 0) throw new NumberFormatException("Amount must be positive");
                    
                    Optional<Category> catOpt = categoryDao.findByNameAndUserId(catStr, userId);
                    Category cat;
                    if (catOpt.isPresent()) {
                        cat = catOpt.get();
                    } else {
                        categoryDao.createCategory(catStr, "Imported from CSV", userId);
                        catOpt = categoryDao.findByNameAndUserId(catStr, userId);
                        cat = catOpt.orElseThrow(() -> new SQLException("Failed to create category"));
                    }
                    
                    dao.createTransaction(userId, cat.getId(), typeStr, amount, descStr, date);
                    imported++;
                } catch (Exception ex) {
                    skipped++; warnings.append("Line ").append(lineNum).append(": ").append(ex.getMessage()).append("\n");
                }
            }
            
            refreshTransactionTable();
            statusLabel.setText("✓ Imported " + imported + " transactions, skipped " + skipped);
            statusLabel.setForeground(imported > 0 ? GREEN : RED);
            if (skipped > 0) System.err.println("Warnings:\n" + warnings);
            
        } catch (IOException e) {
            showError("CSV import failed: " + e.getMessage());
        }
    }

    private List<String> parseCsvLine(String line) {
        List<String> values = new ArrayList<>();
        StringBuilder current = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (c == '"') inQuotes = !inQuotes;
            else if (c == ',' && !inQuotes) { values.add(current.toString()); current.setLength(0); }
            else current.append(c);
        }
        values.add(current.toString());
        return values;
    }

    private void showError(String msg) {
        JOptionPane.showMessageDialog(this, msg, "Error", JOptionPane.ERROR_MESSAGE);
    }

    // ═══════════════════════════════════════════════════════════
    //  MAIN
    // ═══════════════════════════════════════════════════════════
    public static void main(String[] args) {
        // Test DB connection first
        try {
            DBConnection.getConnection();
        } catch (SQLException e) {
            JOptionPane.showMessageDialog(null,
                "Cannot connect to MySQL.\n\n" +
                "Make sure:\n" +
                "1. MySQL Workbench / MySQL Server is running\n" +
                "2. You ran smartspend_setup.sql in Workbench\n" +
                "3. Check credentials in DBConnection.java\n\n" +
                "Error: " + e.getMessage(),
                "Connection Failed", JOptionPane.ERROR_MESSAGE);
            System.exit(1);
        }

        SwingUtilities.invokeLater(() -> {
            try { UIManager.setLookAndFeel(UIManager.getSystemLookAndFeelClassName()); }
            catch (Exception ignored) {}
            new SmartSpendUI();
        });
    }
}
