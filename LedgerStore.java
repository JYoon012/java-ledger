import java.io.*;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.*;

/**
 * 내역 목록을 관리하고 CSV 파일로 저장/불러오기
 */
public class LedgerStore {

    private final File file;
    private final List<Transaction> items = new ArrayList<>();

    public LedgerStore(File file) {
        this.file = file;
    }

    public List<Transaction> getAll() {
        return Collections.unmodifiableList(items);
    }

    public void add(Transaction t) {
        items.add(t);
        sortByDate();
    }

    public void replace(Transaction oldItem, Transaction newItem) {
        int index = items.indexOf(oldItem);
        if (index >= 0) {
            items.set(index, newItem);
            sortByDate();
        }
    }

    public void remove(Transaction t) {
        items.remove(t);
    }

    private void sortByDate() {
        items.sort(Comparator.comparing(Transaction::getDate));
    }

    /** 해당 월의 내역만 ("전체"면 모두) */
    public List<Transaction> filterByMonth(String yearMonth) {
        if (yearMonth == null || yearMonth.equals("전체")) return new ArrayList<>(items);
        List<Transaction> result = new ArrayList<>();
        for (Transaction t : items) {
            if (t.yearMonth().equals(yearMonth)) result.add(t);
        }
        return result;
    }

    /** 내역이 있는 월 목록 (최근 월이 먼저) */
    public List<String> months() {
        TreeSet<String> set = new TreeSet<>(Comparator.reverseOrder());
        for (Transaction t : items) set.add(t.yearMonth());
        return new ArrayList<>(set);
    }

    /** 분류별 지출 합계 (금액 큰 순서) */
    public static Map<String, Long> expenseByCategory(List<Transaction> list) {
        Map<String, Long> sums = new HashMap<>();
        for (Transaction t : list) {
            if (t.getType() == Transaction.Type.EXPENSE) {
                sums.merge(t.getCategory(), t.getAmount(), Long::sum);
            }
        }
        List<Map.Entry<String, Long>> entries = new ArrayList<>(sums.entrySet());
        entries.sort((a, b) -> Long.compare(b.getValue(), a.getValue()));
        Map<String, Long> sorted = new LinkedHashMap<>();
        for (Map.Entry<String, Long> e : entries) sorted.put(e.getKey(), e.getValue());
        return sorted;
    }

    public static long total(List<Transaction> list, Transaction.Type type) {
        long sum = 0;
        for (Transaction t : list) {
            if (t.getType() == type) sum += t.getAmount();
        }
        return sum;
    }

    // ---------- CSV 저장 / 불러오기 ----------

    public void save() throws IOException {
        try (BufferedWriter w = new BufferedWriter(
                new OutputStreamWriter(new FileOutputStream(file), StandardCharsets.UTF_8))) {
            w.write("날짜,구분,분류,금액,메모");
            w.newLine();
            for (Transaction t : items) {
                w.write(t.getDate() + "," + t.getType().getLabel() + ","
                        + escape(t.getCategory()) + "," + t.getAmount() + "," + escape(t.getMemo()));
                w.newLine();
            }
        }
    }

    /** 파일을 읽어 목록을 채움. 잘못된 줄은 건너뛰고 그 개수를 돌려줌 */
    public int load() throws IOException {
        items.clear();
        if (!file.exists()) return 0;

        int skipped = 0;
        try (BufferedReader r = new BufferedReader(
                new InputStreamReader(new FileInputStream(file), StandardCharsets.UTF_8))) {
            String line = r.readLine(); // 첫 줄은 제목 행
            while ((line = r.readLine()) != null) {
                if (line.isBlank()) continue;
                try {
                    List<String> f = splitCsv(line);
                    items.add(new Transaction(
                            LocalDate.parse(f.get(0)),
                            Transaction.Type.fromLabel(f.get(1)),
                            f.get(2),
                            Long.parseLong(f.get(3)),
                            f.size() > 4 ? f.get(4) : ""));
                } catch (DateTimeParseException | IllegalArgumentException | IndexOutOfBoundsException e) {
                    skipped++;
                }
            }
        }
        sortByDate();
        return skipped;
    }

    /** 쉼표나 따옴표가 들어간 글자를 CSV 규칙에 맞게 감싸기 */
    private static String escape(String s) {
        if (s.contains(",") || s.contains("\"")) {
            return "\"" + s.replace("\"", "\"\"") + "\"";
        }
        return s;
    }

    private static List<String> splitCsv(String line) {
        List<String> fields = new ArrayList<>();
        StringBuilder cur = new StringBuilder();
        boolean inQuotes = false;
        for (int i = 0; i < line.length(); i++) {
            char c = line.charAt(i);
            if (inQuotes) {
                if (c == '"' && i + 1 < line.length() && line.charAt(i + 1) == '"') {
                    cur.append('"');
                    i++;
                } else if (c == '"') {
                    inQuotes = false;
                } else {
                    cur.append(c);
                }
            } else if (c == '"') {
                inQuotes = true;
            } else if (c == ',') {
                fields.add(cur.toString());
                cur.setLength(0);
            } else {
                cur.append(c);
            }
        }
        fields.add(cur.toString());
        return fields;
    }
}
