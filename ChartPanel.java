import javax.swing.*;
import java.awt.*;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * 분류별 지출을 가로 막대그래프로 그리는 패널 (Graphics로 직접 그림)
 */
public class ChartPanel extends JPanel {

    private static final Color BAR_COLOR = new Color(66, 133, 244);
    private Map<String, Long> data = new LinkedHashMap<>();

    public ChartPanel() {
        setBackground(Color.WHITE);
        setPreferredSize(new Dimension(320, 300));
    }

    public void setData(Map<String, Long> data) {
        this.data = data;
        repaint(); // 데이터가 바뀌면 다시 그리기
    }

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        g2.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_ON);

        int pad = 16;
        g2.setColor(Color.DARK_GRAY);
        g2.setFont(getFont().deriveFont(Font.BOLD, 14f));
        g2.drawString("분류별 지출", pad, pad + 10);

        if (data.isEmpty()) {
            g2.setFont(getFont().deriveFont(Font.PLAIN, 13f));
            g2.setColor(Color.GRAY);
            g2.drawString("지출 내역이 없습니다.", pad, pad + 44);
            return;
        }

        long max = 1;
        long total = 0;
        for (long v : data.values()) {
            max = Math.max(max, v);
            total += v;
        }

        g2.setFont(getFont().deriveFont(Font.PLAIN, 12f));
        FontMetrics fm = g2.getFontMetrics();
        int labelWidth = 70;
        int top = pad + 34;
        int barHeight = 22;
        int gap = 12;
        int barAreaWidth = getWidth() - pad * 2 - labelWidth;

        int y = top;
        for (Map.Entry<String, Long> e : data.entrySet()) {
            if (y + barHeight > getHeight() - pad) break; // 공간이 모자라면 생략

            g2.setColor(Color.DARK_GRAY);
            g2.drawString(e.getKey(), pad, y + barHeight / 2 + fm.getAscent() / 2 - 2);

            int w = (int) Math.max(2, barAreaWidth * e.getValue() / max);
            g2.setColor(BAR_COLOR);
            g2.fillRoundRect(pad + labelWidth, y, w, barHeight, 6, 6);

            String text = String.format("%,d원 (%d%%)", e.getValue(), Math.round(e.getValue() * 100.0 / total));
            int textX = pad + labelWidth + w + 6;
            if (textX + fm.stringWidth(text) > getWidth() - pad) {
                textX = pad + labelWidth + 6; // 막대 안에 흰 글씨로
                g2.setColor(Color.WHITE);
            } else {
                g2.setColor(Color.DARK_GRAY);
            }
            g2.drawString(text, textX, y + barHeight / 2 + fm.getAscent() / 2 - 2);

            y += barHeight + gap;
        }
    }
}
