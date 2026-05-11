import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.*;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class InsertFrame extends JFrame implements ActionListener {

    private final JComboBox<String> tableComboBox;
    private final JButton addDataButton;
    private final JPanel dataEntryPanel;
    private final DatabaseConnector dbConnector;

    private final List<JTextField> columnTextFields = new ArrayList<>();
    private List<String> columnTypes = new ArrayList<>();

    // Добавил поле для отображения результата SELECT
    private final JTextArea resultTextArea;

    public InsertFrame(String title, DatabaseConnector dbConnector) {
        super(title);
        this.dbConnector = dbConnector;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(800, 600);
        setLayout(new BorderLayout());

        // Create components
        tableComboBox = new JComboBox<>();
        tableComboBox.addItem("");
        resultTextArea = new JTextArea();
        resultTextArea.setEditable(false);
        addDataButton = new JButton("Add Data");
        dataEntryPanel = new JPanel();

        List<String> tableNames = dbConnector.getTableNames();
        for (String tableName : tableNames) {
            tableComboBox.addItem(tableName);
        }

        // При выборе таблицы теперь создаём поля ввода и отображаем данные таблицы
        tableComboBox.addActionListener(e -> {
            String selected = (String) tableComboBox.getSelectedItem();
            createDataEntryFields(selected);
            displayTableData(selected);
        });
        addDataButton.addActionListener(this);

        JPanel inputPanel = new JPanel(new GridLayout(1, 2));
        inputPanel.add(new JLabel("Table:"));
        inputPanel.add(tableComboBox);

        add(inputPanel, BorderLayout.NORTH);
        add(new JScrollPane(resultTextArea), BorderLayout.CENTER);
        add(addDataButton, BorderLayout.SOUTH);

        dataEntryPanel.setLayout(new BoxLayout(dataEntryPanel, BoxLayout.Y_AXIS));
        add(new JScrollPane(dataEntryPanel), BorderLayout.WEST);

        setVisible(false);
    }

    private void createDataEntryFields(String tableName) {
        dataEntryPanel.removeAll();
        columnTextFields.clear();
        columnTypes.clear();
        dataEntryPanel.revalidate();
        dataEntryPanel.repaint();

        if (tableName != null && !tableName.isEmpty()) {
            List<String> columnNames = dbConnector.getColumnNames(tableName);

            if (columnNames != null && !columnNames.isEmpty()) {
                columnTypes = dbConnector.getColumnTypes(tableName);
                if (columnTypes == null || columnTypes.isEmpty()) {
                    JOptionPane.showMessageDialog(this, "Could not retrieve column types for table: " + tableName, "Error", JOptionPane.ERROR_MESSAGE);
                    return;
                }

                for (String columnName : columnNames) {
                    JLabel label = new JLabel(columnName + ":");
                    JTextField textField = new JTextField(20);
                    columnTextFields.add(textField);

                    JPanel rowPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
                    rowPanel.add(label);
                    rowPanel.add(textField);
                    dataEntryPanel.add(rowPanel);
                }
                dataEntryPanel.revalidate();
                dataEntryPanel.repaint();
            } else {
                JOptionPane.showMessageDialog(this, "Could not retrieve column names for table: " + tableName, "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == addDataButton) {
            String tableName = (String) tableComboBox.getSelectedItem();
            if (tableName != null && (tableName.equals("employee_projects") || tableName.equals("project_tasks") || tableName.equals("employees") || tableName.equals("projects"))) {
                insertData();
                // после вставки обновим отображение
                displayTableData(tableName);
            } else {
                JOptionPane.showMessageDialog(this, "У вас нет прав для добавления данных в эту таблицу.", "Ошибка", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private void insertData() {
        String tableName = (String) tableComboBox.getSelectedItem();

        if (tableName != null && !tableName.isEmpty()) {
            List<String> columnNames = dbConnector.getColumnNames(tableName);
            if (columnNames == null || columnNames.isEmpty()) {
                JOptionPane.showMessageDialog(this, "Could not retrieve column names.", "Error", JOptionPane.ERROR_MESSAGE);
                return;
            }

            StringBuilder sql = getStringBuilder(tableName, columnNames);

            // Используем существующий коннект из dbConnector
            // Убираем DriverManager.getConnection и просто берем ссылку
            try (PreparedStatement pstmt = dbConnector.getConnection().prepareStatement(sql.toString())) {

                for (int i = 0; i < columnNames.size(); i++) {
                    String text = columnTextFields.get(i).getText();
                    String columnType = columnTypes.get(i).toLowerCase();

                    try {
                        switch (columnType) {
                            case "integer":
                                int intValue = Integer.parseInt(text);
                                if (intValue < 0) {
                                    JOptionPane.showMessageDialog(this, "Value must be non-negative.", "Error", JOptionPane.ERROR_MESSAGE);
                                    return;
                                }
                                pstmt.setInt(i + 1, intValue);
                                break;
                            case "real":
                                double doubleValue = Double.parseDouble(text);
                                if (doubleValue < 0) {
                                    JOptionPane.showMessageDialog(this, "Value must be non-negative.", "Error", JOptionPane.ERROR_MESSAGE);
                                    return;
                                }
                                pstmt.setDouble(i + 1, doubleValue);
                                break;
                            default:
                                pstmt.setString(i + 1, text);
                                break;
                        }
                    } catch (NumberFormatException ex) {
                        JOptionPane.showMessageDialog(this, "Invalid format for " + columnNames.get(i), "Error", JOptionPane.ERROR_MESSAGE);
                        return;
                    }
                }

                int rowsAffected = pstmt.executeUpdate();

                if (rowsAffected > 0) {
                    JOptionPane.showMessageDialog(this, "Data inserted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                    columnTextFields.forEach(tf -> tf.setText(""));
                }

            } catch (SQLException ex) {
                JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    private static StringBuilder getStringBuilder(String tableName, List<String> columnNames) {
        StringBuilder sql = new StringBuilder("INSERT INTO " + tableName + " (");
        StringBuilder values = new StringBuilder();

        for (int i = 0; i < columnNames.size(); i++) {
            sql.append(columnNames.get(i));
            values.append("?");
            if (i < columnNames.size() - 1) {
                sql.append(", ");
                values.append(", ");
            }
        }

        sql.append(") VALUES (");
        sql.append(values);
        sql.append(")");
        return sql;
    }

    // Новый метод: отображает содержимое таблицы, подставляя имя сотрудника/проекта вместо соответствующих id
    private void displayTableData(String tableName) {
        if (tableName == null || tableName.isEmpty()) {
            resultTextArea.setText("");
            return;
        }

        List<String> columnNames = dbConnector.getColumnNames(tableName);
        if (columnNames == null || columnNames.isEmpty()) {
            resultTextArea.setText("Could not retrieve column names for table: " + tableName);
            return;
        }

        // Определим, нужны ли нам мапы для подстановки
        boolean needEmployeeNames = false;
        boolean needProjectNames = false;
        for (String col : columnNames) {
            if (col.equalsIgnoreCase("employee_id")) needEmployeeNames = true;
            if (col.equalsIgnoreCase("project_id")) needProjectNames = true;
        }

        Map<Integer, String> employeeNames = new HashMap<>();
        Map<Integer, String> projectNames = new HashMap<>();

        try (Connection conn = DriverManager.getConnection("jdbc:sqlite:2.db")) {
            if (needEmployeeNames) {
                String sqlEmployees = "SELECT id, name FROM employees";
                try (Statement s = conn.createStatement(); ResultSet rs = s.executeQuery(sqlEmployees)) {
                    while (rs.next()) {
                        employeeNames.put(rs.getInt("id"), rs.getString("name"));
                    }
                } catch (SQLException ex) {
                    // не фатально — оставим мап пустой, тогда будем показывать id
                    System.err.println("Warning loading employees map: " + ex.getMessage());
                }
            }

            if (needProjectNames) {
                String sqlProjects = "SELECT id, name FROM projects";
                try (Statement s = conn.createStatement(); ResultSet rs = s.executeQuery(sqlProjects)) {
                    while (rs.next()) {
                        projectNames.put(rs.getInt("id"), rs.getString("name"));
                    }
                } catch (SQLException ex) {
                    System.err.println("Warning loading projects map: " + ex.getMessage());
                }
            }

            // Выполним SELECT из выбранной таблицы
            String selectSql = "SELECT * FROM " + tableName;
            try (Statement s = conn.createStatement(); ResultSet rs = s.executeQuery(selectSql)) {
                StringBuilder sb = new StringBuilder();

                // Заголовок (имена колонок)
                for (int i = 0; i < columnNames.size(); i++) {
                    sb.append(columnNames.get(i));
                    if (i < columnNames.size() - 1) sb.append(" | ");
                }
                sb.append("\n");
                sb.append("-".repeat(Math.max(0, sb.length() - 1)));
                sb.append("\n");

                // Строки данных
                ResultSetMetaData meta = rs.getMetaData();
                int colCount = meta.getColumnCount();

                while (rs.next()) {
                    for (int i = 1; i <= colCount; i++) {
                        String colName = meta.getColumnName(i);
                        String cell;
                        if (colName.equalsIgnoreCase("employee_id")) {
                            int id = rs.getInt(i);
                            String name = employeeNames.get(id);
                            cell = (name != null) ? name + " (" + id + ")" : String.valueOf(id);
                        } else if (colName.equalsIgnoreCase("project_id")) {
                            int id = rs.getInt(i);
                            String name = projectNames.get(id);
                            cell = (name != null) ? name + " (" + id + ")" : String.valueOf(id);
                        } else {
                            // безопасно получить строковое представление
                            cell = rs.getString(i);
                        }

                        sb.append(cell == null ? "NULL" : cell);
                        if (i < colCount) sb.append(" | ");
                    }
                    sb.append("\n");
                }

                resultTextArea.setText(sb.toString());
            } catch (SQLException ex) {
                resultTextArea.setText("Error executing SELECT on " + tableName + ": " + ex.getMessage());
            }

        } catch (SQLException ex) {
            resultTextArea.setText("DB connection error: " + ex.getMessage());
        }
    }

    public void setVisible(boolean visible) {
        super.setVisible(visible);
    }
}
