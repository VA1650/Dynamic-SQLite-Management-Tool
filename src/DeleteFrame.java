import javax.swing.*;
import java.awt.*;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.util.List;

public class DeleteFrame extends JFrame implements ActionListener {

    private final JComboBox<String> tableComboBox;
    private final JComboBox<String> rowComboBox;
    private final JButton deleteButton;
    private final DatabaseConnector dbConnector;
    private final User user;

    public DeleteFrame(String title, DatabaseConnector dbConnector, User user) {
        super(title);
        this.dbConnector = dbConnector;
        this.user = user;
        setDefaultCloseOperation(JFrame.DISPOSE_ON_CLOSE);
        setSize(600, 400);
        setLayout(new BorderLayout());

        tableComboBox = new JComboBox<>();
        tableComboBox.addItem("");
        rowComboBox = new JComboBox<>();
        deleteButton = new JButton("Delete Row");

        List<String> tableNames = dbConnector.getTableNames();
        for (String tableName : tableNames) {
            tableComboBox.addItem(tableName);
        }

        tableComboBox.addActionListener(e -> populateRowComboBox((String) tableComboBox.getSelectedItem()));
        deleteButton.addActionListener(this);

        JPanel inputPanel = new JPanel(new GridLayout(2, 2));
        inputPanel.add(new JLabel("Table:"));
        inputPanel.add(tableComboBox);
        inputPanel.add(new JLabel("Row to Delete:"));
        inputPanel.add(rowComboBox);

        add(inputPanel, BorderLayout.NORTH);
        add(deleteButton, BorderLayout.SOUTH);

        setVisible(false);
    }

    private void populateRowComboBox(String tableName) {
        rowComboBox.removeAllItems();
        if (tableName != null && !tableName.isEmpty()) {
            List<String> rowIdentifiers = dbConnector.getRowIdentifiers(tableName);
            if (rowIdentifiers != null) {
                for (String identifier : rowIdentifiers) {
                    rowComboBox.addItem(identifier);
                }
            } else {
                JOptionPane.showMessageDialog(this, "Could not retrieve row identifiers for table: " + tableName, "Error", JOptionPane.ERROR_MESSAGE);
            }
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        if (e.getSource() == deleteButton) {
            String tableName = (String) tableComboBox.getSelectedItem();
            boolean canDelete = false;

            assert tableName != null;
            if ((tableName.equals("project_tasks") || tableName.equals("employee_projects")) && user.canDeleteFromEmployees()) {
                canDelete = true;
            }

            if (!canDelete) {
                JOptionPane.showMessageDialog(this, "У вас нет прав для удаления данных из этой таблицы.", "Ошибка", JOptionPane.ERROR_MESSAGE);
            } else {
                deleteRow();
            }
        }
    }

    private void deleteRow() {
        String tableName = (String) tableComboBox.getSelectedItem();
        String rowIdentifier = (String) rowComboBox.getSelectedItem();

        if (tableName == null || tableName.isEmpty() || rowIdentifier == null || rowIdentifier.isEmpty()) {
            JOptionPane.showMessageDialog(this, "Please select a table and a row to delete.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }

        String[] parts = rowIdentifier.split(" - ");
        int idToDelete;
        try {
            idToDelete = Integer.parseInt(parts[0]);
        } catch (NumberFormatException e) {
            JOptionPane.showMessageDialog(this, "Invalid row identifier format.", "Error", JOptionPane.ERROR_MESSAGE);
            return;
        }


        String sql = "DELETE FROM " + tableName + " WHERE id = ?";

        try (Connection conn = dbConnector.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {

            pstmt.setInt(1, idToDelete);

            int rowsAffected = pstmt.executeUpdate();

            if (rowsAffected > 0) {
                JOptionPane.showMessageDialog(this, "Row deleted successfully!", "Success", JOptionPane.INFORMATION_MESSAGE);
                populateRowComboBox(tableName); // Refresh the row list
            } else {
                JOptionPane.showMessageDialog(this, "Failed to delete row.", "Error", JOptionPane.ERROR_MESSAGE);
            }

        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this, "SQL Error: " + ex.getMessage(), "Error", JOptionPane.ERROR_MESSAGE);
        }
    }


    public void setVisible(boolean visible) {
        super.setVisible(visible);
    }
}
