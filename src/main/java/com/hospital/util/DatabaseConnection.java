package com.hospital.util;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

/**
 * Veritabanı Bağlantı Yöneticisi
 *
 * PostgreSQL veritabanı bağlantısını yöneten singleton sınıf.
 * Bağlantı bilgilerini environment variable veya system property'den alır.
 *
 * Konfigürasyon önceliği:
 * 1. Environment variable (DB_URL, DB_USERNAME, DB_PASSWORD)
 * 2. System property (-DDB_URL, -DDB_USERNAME, -DDB_PASSWORD)
 * 3. Varsayılan değerler (geliştirme ortamı için)
 *
 * Kullanım:
 *   Connection conn = DatabaseConnection.getConnection();
 */
public class DatabaseConnection {

    private static final String URL = getConfigValue("DB_URL", "jdbc:postgresql://78.189.160.184:5432/acil_servis_db");
    private static final String USERNAME = getConfigValue("DB_USERNAME", "postgres");
    private static final String PASSWORD = getConfigValue("DB_PASSWORD", "Semafor4.");

    private static Connection connection;

    private DatabaseConnection() {}

    private static String getConfigValue(String key, String defaultValue) {
        String value = System.getenv(key);
        if (value != null && !value.isEmpty()) {
            return value;
        }
        value = System.getProperty(key);
        if (value != null && !value.isEmpty()) {
            return value;
        }
        return defaultValue;
    }

    public static Connection getConnection() throws SQLException {
        if (connection == null || connection.isClosed()) {
            try {
                Class.forName("org.postgresql.Driver");
                connection = DriverManager.getConnection(URL, USERNAME, PASSWORD);
            } catch (ClassNotFoundException ex) {
                throw new SQLException("PostgreSQL JDBC sürücüsü bulunamadı.", ex);
            }
        }
        return connection;
    }
}
