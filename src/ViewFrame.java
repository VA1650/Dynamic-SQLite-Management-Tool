
import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ViewFrame extends JFrame implements ActionListener {

    private final JComboBox<String> tableComboBox;
    private final JComboBox<String> columnComboBox;
    private final JComboBox<String> whereColumnComboBox;
    private final JComboBox<String> whereValueComboBox;
    private final JTextArea resultTextArea;
    private final JButton executeButton;
    private final DatabaseConnector dbConnector;
    private final User user;

    private final Map<String, List<String>> whereValuesCache = new HashMap<>();
    public ViewFrame(String title, DatabaseConnector dbConnector, User user) {
        super(title);
        this.dbConnector = dbConnector;
        this.user = user;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(800, 600);
        setLayout(new BorderLayout());

        tableComboBox = new JComboBox<>();
        tableComboBox.addItem("");
        columnComboBox = new JComboBox<>();
        columnComboBox.addItem("*");
        whereColumnComboBox = new JComboBox<>();
        whereColumnComboBox.addItem("");
        whereValueComboBox = new JComboBox<>();
        whereValueComboBox.addItem("*");
        resultTextArea = new JTextArea();
        executeButton = new JButton("Execute");

        List<String> tableNames = dbConnector.getTableNames();
        for (String tableName : tableNames) {
            tableComboBox.addItem(tableName);
        }

        tableComboBox.addActionListener(e -> {
            String selectedTable = (String) tableComboBox.getSelectedItem();
            populateColumnComboBox(selectedTable);
            populateWhereColumnComboBox(selectedTable);
        });

        whereColumnComboBox.addActionListener(e -> {
            String selectedTable = (String) tableComboBox.getSelectedItem();
            String selectedWhereColumn = (String) whereColumnComboBox.getSelectedItem();
            populateWhereValueComboBox(selectedTable, selectedWhereColumn);
        });


        executeButton.addActionListener(this);

        JPanel inputPanel = new JPanel();
        inputPanel.setLayout(new BoxLayout(inputPanel, BoxLayout.Y_AXIS));
        JPanel tablePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        tablePanel.add(new JLabel("Table:"));
        tablePanel.add(tableComboBox);
        inputPanel.add(tablePanel);

        JPanel columnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        columnPanel.add(new JLabel("Column:"));
        columnPanel.add(columnComboBox);
        inputPanel.add(columnPanel);

        JPanel whereColumnPanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        whereColumnPanel.add(new JLabel("Where Column:"));
        whereColumnPanel.add(whereColumnComboBox);
        inputPanel.add(whereColumnPanel);

        JPanel whereValuePanel = new JPanel(new FlowLayout(FlowLayout.LEFT));
        whereValuePanel.add(new JLabel("Where Value:"));
        whereValuePanel.add(whereValueComboBox);
        inputPanel.add(whereValuePanel);


        add(inputPanel, BorderLayout.NORTH);
        add(new JScrollPane(resultTextArea), BorderLayout.CENTER);
        add(executeButton, BorderLayout.SOUTH);

        setVisible(false);
    }

    private void populateColumnComboBox(String tableName) {
        columnComboBox.removeAllItems();
        columnComboBox.addItem("*");

        if (tableName != null && !tableName.isEmpty()) {
            List<String> columnNames = dbConnector.getColumnNames(tableName);
            for (String columnName : columnNames) {
                columnComboBox.addItem(columnName);
            }
        }
    }

    private void populateWhereColumnComboBox(String tableName) {
        whereColumnComboBox.removeAllItems();
        whereColumnComboBox.addItem("");
        if (tableName != null && !tableName.isEmpty()) {
            List<String> columnNames = dbConnector.getColumnNames(tableName);
            for (String columnName : columnNames) {
                whereColumnComboBox.addItem(columnName);
            }
        }
    }


    private void populateWhereValueComboBox(String tableName, String columnName) {
        whereValueComboBox.removeAllItems();
        whereValueComboBox.addItem("*");

        if (tableName != null && !tableName.isEmpty() && columnName != null && !columnName.isEmpty()) {
            if (whereValuesCache.containsKey(tableName + "_" + columnName)) {
                List<String> values = whereValuesCache.get(tableName + "_" + columnName);
                for (String value : values) {
                    whereValueComboBox.addItem(value);
                }
                return;
            }

            String sql = "SELECT DISTINCT " + columnName + " FROM " + tableName;
            try (ResultSet rs = dbConnector.executeQuery(sql)) {
                try {
                    List<String> values = new java.util.ArrayList<>();
                    if (rs != null) {
                        while (rs.next()) {
                            String value = rs.getString(1);
                            whereValueComboBox.addItem(value);
                            values.add(value);
                        }
                    }
                    whereValuesCache.put(tableName + "_" + columnName, values);
                } catch (SQLException e) {
                    System.err.println("Error populating WHERE values: " + e.getMessage());
                }
            } catch (SQLException ignored) {  }
        }
    }



    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == executeButton) {
            String selectedTable = (String) tableComboBox.getSelectedItem();

            if(!user.canViewAll()){
                JOptionPane.showMessageDialog(this, "У вас нет прав для просмотра всех данных.", "Ошибка", JOptionPane.ERROR_MESSAGE);
                return;
            }

            String selectedColumn = (String) columnComboBox.getSelectedItem();
            String selectedWhereColumn = (String) whereColumnComboBox.getSelectedItem();
            String selectedWhereValue = (String) whereValueComboBox.getSelectedItem();

            if (selectedTable != null && !selectedTable.isEmpty()) {
                StringBuilder sqlBuilder = new StringBuilder("SELECT ");
                sqlBuilder.append(selectedColumn).append(" FROM ").append(selectedTable);

                if (selectedWhereColumn != null && !selectedWhereColumn.isEmpty() &&
                        selectedWhereValue != null && !selectedWhereValue.equals("*")) {
                    sqlBuilder.append(" WHERE ").append(selectedWhereColumn).append(" = '").append(selectedWhereValue).append("'");
                }

                String sql = sqlBuilder.toString();
                System.out.println("Executing query: " + sql);
                ResultSet rs = dbConnector.executeQuery(sql);
                displayResults(rs);
            } else {
                resultTextArea.setText("Пожалуйста, выберите таблицу.");
            }
        }
    }

    private void displayResults(ResultSet rs) {
        resultTextArea.setText("");
        if (rs != null) {
            try (rs) {
                try {
                    ResultSetMetaData metaData = rs.getMetaData();
                    int columnCount = metaData.getColumnCount();

                    for (int i = 1; i <= columnCount; i++) {
                        resultTextArea.append(metaData.getColumnName(i) + "\t");
                    }
                    resultTextArea.append("\n");

                    while (rs.next()) {
                        for (int i = 1; i <= columnCount; i++) {
                            resultTextArea.append(rs.getString(i) + "\t");
                        }
                        resultTextArea.append("\n");
                    }
                } catch (SQLException e) {
                    resultTextArea.setText("Error displaying results: " + e.getMessage());
                }
            } catch (SQLException e) {
                System.err.println("Error closing ResultSet: " + e.getMessage());
            }
        } else {
            resultTextArea.setText("No results or error executing query.");
        }
    }

    public void setVisible(boolean visible) {
        super.setVisible(visible);
    }
}
