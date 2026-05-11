# Dynamic SQLite Management Tool (Java Swing + JDBC)

A lightweight desktop application for dynamic database management. Unlike static CRUD apps, this tool introspects database metadata to build UI components on the fly.

## ✨ Key Features

* **Metadata-Driven UI:** Automatically generates input fields and table views by querying `PRAGMA table_info` and `DatabaseMetaData`.
* **Role-Based Access (RBAC):** Implemented a custom security layer that restricts View/Insert/Delete actions based on User permissions.
* **Smart Data Mapping:** The "Insert" module automatically detects column data types (INTEGER, REAL, TEXT) and performs client-side validation before execution.
* **Relationship Awareness:** Custom logic to replace foreign key IDs with human-readable names (e.g., Employee names instead of `employee_id`) for better UX.

## 🛠 Technical Highlights

* **JDBC & SQLite:** Pure JDBC implementation using `PreparedStatement` to prevent SQL injection.
* **Resource Management:** Strict adherence to the `try-with-resources` pattern for safe connection handling.
* **Swing GUI:** Utilizes a decoupled Frame-based architecture with event listeners for real-time data synchronization.

## 📦 Database Schema Supported
The tool is optimized for project management schemas (Employees, Projects, Tasks) but scales to any SQLite database due to its dynamic nature.
