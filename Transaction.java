import java.time.LocalDate;

/**
 * 가계부 내역 한 건 (날짜, 수입/지출, 분류, 금액, 메모)
 */
public class Transaction {

    public enum Type {
        INCOME("수입"), EXPENSE("지출");

        private final String label;
        Type(String label) { this.label = label; }

        public String getLabel() { return label; }

        public static Type fromLabel(String label) {
            for (Type t : values()) {
                if (t.label.equals(label)) return t;
            }
            throw new IllegalArgumentException("알 수 없는 구분: " + label);
        }

        @Override
        public String toString() { return label; }
    }

    private LocalDate date;
    private Type type;
    private String category;
    private long amount;
    private String memo;

    public Transaction(LocalDate date, Type type, String category, long amount, String memo) {
        if (amount <= 0) {
            throw new IllegalArgumentException("금액은 0보다 커야 합니다.");
        }
        this.date = date;
        this.type = type;
        this.category = category;
        this.amount = amount;
        this.memo = (memo == null) ? "" : memo;
    }

    public LocalDate getDate() { return date; }
    public Type getType() { return type; }
    public String getCategory() { return category; }
    public long getAmount() { return amount; }
    public String getMemo() { return memo; }

    /** 수입이면 +금액, 지출이면 -금액 */
    public long signedAmount() {
        return (type == Type.INCOME) ? amount : -amount;
    }

    /** "2026-12" 형태의 연-월 문자열 */
    public String yearMonth() {
        return String.format("%d-%02d", date.getYear(), date.getMonthValue());
    }
}
