# 가계부 (Java Swing)

자바 Swing으로 만든 가계부 프로그램입니다.
2026-2학기 자바 프로그래밍 수업에서 배운 클래스 설계, 컬렉션, 파일 입출력, 예외 처리, Swing GUI, 이벤트 처리, 그래픽을 하나의 프로그램으로 묶어 구현했습니다.

![실행 화면](screenshot.png)

## 기능
- 수입/지출 내역 추가, 수정, 삭제 (날짜, 구분, 분류, 금액, 메모)
- 월별 조회와 수입, 지출, 잔액 합계 표시
- 분류별 지출 막대그래프 (금액과 비율 표시)
- 표의 열 제목을 눌러 정렬, 행을 누르면 입력 칸에 채워져 바로 수정 가능
- 내역을 `ledger.csv` 파일에 자동 저장하고 실행할 때 불러옴 (엑셀에서도 열 수 있음)
- 날짜나 금액을 잘못 입력하면 안내 창 표시

## 실행 방법
```bash
javac -encoding UTF-8 *.java
java LedgerApp
```
JDK 11 이상에서 동작합니다. `ledger.csv`는 실행한 폴더에 만들어집니다.

## 구조
| 파일 | 역할 |
|---|---|
| `Transaction.java` | 내역 한 건을 나타내는 클래스 (수입/지출 구분은 enum) |
| `LedgerStore.java` | 내역 목록 관리, 월별 필터와 합계 계산, CSV 저장/불러오기 |
| `ChartPanel.java` | `JPanel`을 상속해 `paintComponent`로 막대그래프를 직접 그림 |
| `LedgerApp.java` | 메인 화면 (입력 폼, `JTable` 내역 표, 합계, 이벤트 처리) |

## 수업 내용 적용
| 수업 내용 | 적용한 곳 |
|---|---|
| 클래스와 객체, 상속 | `Transaction`, `LedgerStore` 설계, `ChartPanel extends JPanel`, `AbstractTableModel` 상속 |
| 제네릭과 컬렉션 | `ArrayList`로 내역 관리, `HashMap`으로 분류별 합계, `TreeSet`으로 월 목록 |
| 입출력 스트림과 파일 | `BufferedReader` / `BufferedWriter`로 CSV 읽고 쓰기 |
| 예외 처리 | 날짜·금액 입력 오류(`DateTimeParseException`, `NumberFormatException`), 파일 오류(`IOException`) |
| Swing 컴포넌트 | `JTable`, `JComboBox`, `JTextField`, `JOptionPane`, `GridBagLayout` |
| 이벤트 처리 | 버튼 `ActionListener`, 표 선택 `ListSelectionListener` |
| 그래픽 | `Graphics2D`로 막대그래프 그리기 |
