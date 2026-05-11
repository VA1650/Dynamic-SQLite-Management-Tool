import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DatabaseConnector {

    private Connection conn = null;

    public DatabaseConnector() {
        try {
            // Современному JDBC Class.forName уже не обязателен, но для SQLite лишним не будет
            Class.forName("org.sqlite.JDBC");
            String dbURL = "jdbc:sqlite:2.db";
            conn = DriverManager.getConnection(dbURL);
            System.out.println("Connected to database");
        } catch (ClassNotFoundException | SQLException e) {
            System.err.println("Database Initialization Error: " + e.getMessage());
        }
    }

    // Вспомогательный метод для безопасного обращения к именам таблиц в PRAGMA и запросах
    private String escapeIdentifier(String identifier) {
        return "\"" + identifier.replace("\"", "\"\"") + "\"";
    }

    public List<String> getTableNames() {
        List<String> tableNames = new ArrayList<>();
        try {
            DatabaseMetaData metaData = conn.getMetaData();
            try (ResultSet tables = metaData.getTables(null, null, "%", new String[]{"TABLE"})) {
                while (tables.next()) {
                    String tableName = tables.getString("TABLE_NAME");
                    if (!tableName.startsWith("sqlite_")) {
                        tableNames.add(tableName);
                    }
                }
            }
        } catch (SQLException e) {
            System.err.println("Error getting table names: " + e.getMessage());
        }
        return tableNames;
    }

    public List<String> getColumnNames(String tableName) {
        List<String> columnNames = new ArrayList<>();
        // Используем escapeIdentifier для защиты от инъекций в именах таблиц
        String sql = "PRAGMA table_info(" + escapeIdentifier(tableName) + ")";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                columnNames.add(rs.getString("name"));
            }
        } catch (SQLException e) {
            System.err.println("Error getting column names: " + e.getMessage());
        }
        return columnNames;
    }

    public List<String> getColumnTypes(String tableName) {
        List<String> columnTypes = new ArrayList<>();
        String sql = "PRAGMA table_info(" + escapeIdentifier(tableName) + ")";
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {
            while (rs.next()) {
                columnTypes.add(rs.getString("type"));
            }
        } catch (SQLException e) {
            System.err.println("Error getting column types: " + e.getMessage());
        }
        return columnTypes;
    }

    public ResultSet executeQuery(String sql) {
        try {
            // Внимание: вызывающий код обязан закрыть ResultSet и Statement!
            Statement stmt = conn.createStatement();
            return stmt.executeQuery(sql);
        } catch (SQLException e) {
            System.err.println("Error executing query: " + e.getMessage());
            return null;
        }
    }

    public List<String> getRowIdentifiers(String tableName) {
        List<String> rowIdentifiers = new ArrayList<>();
        String sql = "SELECT id, * FROM " + escapeIdentifier(tableName);
        try (Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(sql)) {

            ResultSetMetaData metaData = rs.getMetaData();
            int columnCount = metaData.getColumnCount();

            while (rs.next()) {
                StringBuilder rowRepresentation = new StringBuilder();
                rowRepresentation.append(rs.getInt("id")).append(" - ");

                for (int i = 2; i <= columnCount; i++) {
                    rowRepresentation.append(metaData.getColumnName(i))
                            .append(": ")
                            .append(rs.getString(i));
                    if (i < columnCount) rowRepresentation.append(", ");
                }
                rowIdentifiers.add(rowRepresentation.toString());
            }
        } catch (SQLException e) {
            System.err.println("Error getting row identifiers: " + e.getMessage());
            return null;
        }
        return rowIdentifiers;
    }

    public void closeConnection() {
        try {
            if (conn != null && !conn.isClosed()) {
                conn.close();
                System.out.println("Connection closed");
            }
        } catch (SQLException e) {
            System.err.println("Error closing connection: " + e.getMessage());
        }
    }

    public Connection getConnection() {
        return this.conn;
    }
}