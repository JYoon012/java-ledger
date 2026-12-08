import javax.swing.*;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.List;

/**
 * 가계부 메인 화면
 * - 왼쪽: 입력 폼, 가운데: 내역 표, 오른쪽: 분류별 지출 그래프
 * - 상단: 월 선택, 하단: 수입/지출/잔액 합계
 */
public class LedgerApp extends JFrame {

    private static final String[] INCOME_CATEGORIES = {"월급", "용돈", "아르바이트", "기타수입"};
    private static final String[] EXPENSE_CATEGORIES = {"식비", "교통", "쇼핑", "문화", "통신", "주거", "교육", "기타"};

    private final LedgerStore store = new LedgerStore(new File("ledger.csv"));

    // 입력 폼
    private final JTextField dateField = new JTextField(10);
    private final JComboBox<Transaction.Type> typeBox = new JComboBox<>(Transaction.Type.values());
    private final JComboBox<String> categoryBox = new JComboBox<>();
    private final JTextField amountField = new JTextField(10);
    private final JTextField memoField = new JTextField(10);
    private final JButton addButton = new JButton("추가");
    private final JButton updateButton = new JButton("수정");
    private final JButton deleteButton = new JButton("삭제");
    private final JButton clearButton = new JButton("새로 입력");

    // 표, 그래프, 합계
    private final JComboBox<String> monthBox = new JComboBox<>();
    private final TransactionTableModel tableModel = new TransactionTableModel();
    private final JTable table = new JTable(tableModel);
    private final ChartPanel chart = new ChartPanel();
    private final JLabel incomeLabel = new JLabel();
    private final JLabel expenseLabel = new JLabel();
    private final JLabel balanceLabel = new JLabel();

    private boolean refreshingMonths = false;

    public LedgerApp() {
        super("가계부");
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setSize(1100, 600);
        setLocationRelativeTo(null);

        add(createTopBar(), BorderLayout.NORTH);
        add(createFormPanel(), BorderLayout.WEST);
        add(createTablePanel(), BorderLayout.CENTER);
        add(chart, BorderLayout.EAST);
        add(createSummaryBar(), BorderLayout.SOUTH);

        connectEvents();
        loadData();
        clearForm();
    }

    // ---------------- 화면 구성 ----------------

    private JPanel createTopBar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.LEFT, 10, 8));
        p.add(new JLabel("조회 월:"));
        monthBox.setPrototypeDisplayValue("2026-12   ");
        p.add(monthBox);
        return p;
    }

    private JPanel createFormPanel() {
        JPanel p = new JPanel(new GridBagLayout());
        p.setBorder(BorderFactory.createCompoundBorder(
                BorderFactory.createEmptyBorder(4, 8, 8, 4),
                BorderFactory.createTitledBorder("내역 입력")));

        GridBagConstraints c = new GridBagConstraints();
        c.insets = new Insets(4, 6, 4, 6);
        c.anchor = GridBagConstraints.WEST;
        c.fill = GridBagConstraints.HORIZONTAL;

        String[] labels = {"날짜 (YYYY-MM-DD)", "구분", "분류", "금액 (원)", "메모"};
        JComponent[] fields = {dateField, typeBox, categoryBox, amountField, memoField};
        for (int i = 0; i < labels.length; i++) {
            c.gridx = 0; c.gridy = i * 2; c.gridwidth = 2;
            p.add(new JLabel(labels[i]), c);
            c.gridy = i * 2 + 1;
            p.add(fields[i], c);
        }

        c.gridwidth = 1;
        c.gridy = labels.length * 2;
        c.gridx = 0; p.add(addButton, c);
        c.gridx = 1; p.add(updateButton, c);
        c.gridy++;
        c.gridx = 0; p.add(deleteButton, c);
        c.gridx = 1; p.add(clearButton, c);

        // 남는 공간은 아래로
        c.gridy++; c.weighty = 1;
        p.add(Box.createVerticalGlue(), c);
        return p;
    }

    private JScrollPane createTablePanel() {
        table.setRowHeight(24);
        table.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        table.setAutoCreateRowSorter(true);

        // 금액은 오른쪽 정렬, 수입은 파란색 / 지출은 빨간색
        table.getColumnModel().getColumn(3).setCellRenderer(new DefaultTableCellRenderer() {
            @Override
            public Component getTableCellRendererComponent(JTable t, Object value, boolean sel,
                                                           boolean focus, int row, int col) {
                Component comp = super.getTableCellRendererComponent(t, value, sel, focus, row, col);
                setHorizontalAlignment(RIGHT);
                Transaction tr = tableModel.getAt(t.convertRowIndexToModel(row));
                if (!sel) {
                    comp.setForeground(tr.getType() == Transaction.Type.INCOME
                            ? new Color(25, 103, 210) : new Color(200, 40, 40));
                }
                return comp;
            }
        });
        table.getColumnModel().getColumn(0).setPreferredWidth(90);
        table.getColumnModel().getColumn(4).setPreferredWidth(160);

        JScrollPane sp = new JScrollPane(table);
        sp.setBorder(BorderFactory.createEmptyBorder(4, 4, 8, 4));
        return sp;
    }

    private JPanel createSummaryBar() {
        JPanel p = new JPanel(new FlowLayout(FlowLayout.RIGHT, 24, 8));
        Font f = incomeLabel.getFont().deriveFont(Font.BOLD, 14f);
        incomeLabel.setFont(f);
        expenseLabel.setFont(f);
        balanceLabel.setFont(f);
        incomeLabel.setForeground(new Color(25, 103, 210));
        expenseLabel.setForeground(new Color(200, 40, 40));
        p.add(incomeLabel);
        p.add(expenseLabel);
        p.add(balanceLabel);
        return p;
    }

    // ---------------- 이벤트 ----------------

    private void connectEvents() {
        typeBox.addActionListener(e -> updateCategoryChoices());
        addButton.addActionListener(e -> addTransaction());
        updateButton.addActionListener(e -> updateTransaction());
        deleteButton.addActionListener(e -> deleteTransaction());
        clearButton.addActionListener(e -> clearForm());
        monthBox.addActionListener(e -> {
            if (!refreshingMonths) refreshView();
        });

        // 표에서 행을 고르면 입력 폼에 채우기
        table.getSelectionModel().addListSelectionListener(e -> {
            if (e.getValueIsAdjusting()) return;
            Transaction t = selectedTransaction();
            updateButton.setEnabled(t != null);
            deleteButton.setEnabled(t != null);
            if (t != null) fillForm(t);
        });
    }

    private void updateCategoryChoices() {
        Transaction.Type type = (Transaction.Type) typeBox.getSelectedItem();
        String[] cats = (type == Transaction.Type.INCOME) ? INCOME_CATEGORIES : EXPENSE_CATEGORIES;
        categoryBox.setModel(new DefaultComboBoxModel<>(cats));
    }

    private void addTransaction() {
        Transaction t = readForm();
        if (t == null) return;
        store.add(t);
        saveData();
        selectMonth(t.yearMonth());
        clearForm();
    }

    private void updateTransaction() {
        Transaction old = selectedTransaction();
        if (old == null) return;
        Transaction t = readForm();
        if (t == null) return;
        store.replace(old, t);
        saveData();
        selectMonth(t.yearMonth());
        clearForm();
    }

    private void deleteTransaction() {
        Transaction t = selectedTransaction();
        if (t == null) return;
        int answer = JOptionPane.showConfirmDialog(this,
                t.getDate() + " " + t.getCategory() + " " + String.format("%,d원", t.getAmount())
                        + " 내역을 삭제할까요?", "삭제 확인", JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) return;
        store.remove(t);
        saveData();
        refreshMonths();
        clearForm();
    }

    /** 입력 폼을 읽어 Transaction으로 만듦. 잘못된 입력이면 안내 후 null */
    private Transaction readForm() {
        LocalDate date;
        try {
            date = LocalDate.parse(dateField.getText().trim());
        } catch (DateTimeParseException e) {
            return warn(dateField, "날짜를 2026-12-08 형식으로 입력하세요.");
        }

        long amount;
        try {
            amount = Long.parseLong(amountField.getText().trim().replace(",", ""));
        } catch (NumberFormatException e) {
            return warn(amountField, "금액은 숫자로만 입력하세요.");
        }
        if (amount <= 0) {
            return warn(amountField, "금액은 0보다 커야 합니다.");
        }

        return new Transaction(date,
                (Transaction.Type) typeBox.getSelectedItem(),
                (String) categoryBox.getSelectedItem(),
                amount,
                memoField.getText().trim());
    }

    private Transaction warn(JComponent field, String message) {
        JOptionPane.showMessageDialog(this, message, "입력 오류", JOptionPane.WARNING_MESSAGE);
        field.requestFocus();
        return null;
    }

    private void fillForm(Transaction t) {
        dateField.setText(t.getDate().toString());
        typeBox.setSelectedItem(t.getType());   // 분류 목록이 바뀜
        categoryBox.setSelectedItem(t.getCategory());
        amountField.setText(String.valueOf(t.getAmount()));
        memoField.setText(t.getMemo());
    }

    private void clearForm() {
        table.clearSelection();
        dateField.setText(LocalDate.now().toString());
        typeBox.setSelectedItem(Transaction.Type.EXPENSE);
        updateCategoryChoices();
        amountField.setText("");
        memoField.setText("");
        updateButton.setEnabled(false);
        deleteButton.setEnabled(false);
        amountField.requestFocus();
    }

    private Transaction selectedTransaction() {
        int row = table.getSelectedRow();
        if (row < 0) return null;
        return tableModel.getAt(table.convertRowIndexToModel(row));
    }

    // ---------------- 데이터 / 화면 갱신 ----------------

    private void loadData() {
        try {
            int skipped = store.load();
            if (skipped > 0) {
                JOptionPane.showMessageDialog(this,
                        "형식이 잘못된 " + skipped + "줄은 건너뛰고 불러왔습니다.",
                        "불러오기", JOptionPane.INFORMATION_MESSAGE);
            }
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "파일을 읽을 수 없습니다: " + e.getMessage(),
                    "오류", JOptionPane.ERROR_MESSAGE);
        }
        refreshMonths();
    }

    private void saveData() {
        try {
            store.save();
        } catch (IOException e) {
            JOptionPane.showMessageDialog(this, "저장에 실패했습니다: " + e.getMessage(),
                    "오류", JOptionPane.ERROR_MESSAGE);
        }
    }

    /** 월 목록을 다시 만들고, 이전 선택(없으면 최근 월)을 유지 */
    private void refreshMonths() {
        String previous = (String) monthBox.getSelectedItem();
        refreshingMonths = true;
        monthBox.removeAllItems();
        monthBox.addItem("전체");
        for (String m : store.months()) monthBox.addItem(m);
        refreshingMonths = false;

        if (previous != null && ((DefaultComboBoxModel<String>) monthBox.getModel()).getIndexOf(previous) >= 0) {
            monthBox.setSelectedItem(previous);
        } else if (monthBox.getItemCount() > 1) {
            monthBox.setSelectedIndex(1);
        } else {
            monthBox.setSelectedIndex(0);
        }
        refreshView();
    }

    private void selectMonth(String yearMonth) {
        refreshMonths();
        String current = (String) monthBox.getSelectedItem();
        if (!"전체".equals(current)) monthBox.setSelectedItem(yearMonth);
    }

    private void refreshView() {
        List<Transaction> list = store.filterByMonth((String) monthBox.getSelectedItem());
        tableModel.setItems(list);

        long income = LedgerStore.total(list, Transaction.Type.INCOME);
        long expense = LedgerStore.total(list, Transaction.Type.EXPENSE);
        incomeLabel.setText(String.format("수입 %,d원", income));
        expenseLabel.setText(String.format("지출 %,d원", expense));
        balanceLabel.setText(String.format("잔액 %,d원", income - expense));

        chart.setData(LedgerStore.expenseByCategory(list));
    }

    // ---------------- 표 모델 ----------------

    private static class TransactionTableModel extends AbstractTableModel {
        private final String[] columns = {"날짜", "구분", "분류", "금액", "메모"};
        private List<Transaction> items = new ArrayList<>();

        void setItems(List<Transaction> items) {
            this.items = items;
            fireTableDataChanged();
        }

        Transaction getAt(int row) { return items.get(row); }

        @Override public int getRowCount() { return items.size(); }
        @Override public int getColumnCount() { return columns.length; }
        @Override public String getColumnName(int col) { return columns[col]; }

        @Override
        public Object getValueAt(int row, int col) {
            Transaction t = items.get(row);
            switch (col) {
                case 0: return t.getDate().toString();
                case 1: return t.getType().getLabel();
                case 2: return t.getCategory();
                case 3: return String.format("%,d", t.getAmount());
                default: return t.getMemo();
            }
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new LedgerApp().setVisible(true));
    }
}
