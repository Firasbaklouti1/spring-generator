package com.firas.generator.util.sql.implementation;

import com.firas.generator.util.sql.SqlConnection;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.util.UUID;

@Component
public class MysqlConnection implements SqlConnection {

    @Value("${mysql.host}")
    private String host;

    @Value("${mysql.port}")
    private String port;

    @Value("${mysql.user}")
    private String user;

    @Value("${mysql.password}")
    private String pass;

    private final ThreadLocal<String> currentTempDb = new ThreadLocal<>();

    private String buildAdminUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/?useSSL=true&allowPublicKeyRetrieval=true&serverTimezone=UTC";
    }

    @Override
    public Connection getConnection(String sql) throws SQLException {
        // 1. Create a unique temp database (avoids orphaned tablespace issues)
        String tempDb = "sqlparser_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        currentTempDb.set(tempDb);

        try (Connection rootConn = DriverManager.getConnection(buildAdminUrl(), user, pass)) {
            rootConn.prepareStatement("CREATE DATABASE " + tempDb).execute();
        }

        // 2. Connect to the temp database
        String url = "jdbc:mysql://" + host + ":" + port + "/" + tempDb
                + "?useSSL=true&allowPublicKeyRetrieval=true&serverTimezone=UTC";
        Connection conn = DriverManager.getConnection(url, user, pass);

        // 3. Execute SQL dump
        for (String stmt : sql.split(";")) {
            String trimmed = stmt.trim();
            if (!trimmed.isEmpty()) {
                try {
                    conn.prepareStatement(trimmed).execute();
                } catch (SQLException e) {
                    System.err.println("SQL Exec error: " + trimmed);
                    e.printStackTrace();
                }
            }
        }

        // 4. Return the OPEN connection
        return conn;
    }

    @Override
    public void cleanup() {
        String tempDb = currentTempDb.get();
        if (tempDb != null) {
            try (Connection rootConn = DriverManager.getConnection(buildAdminUrl(), user, pass)) {
                rootConn.prepareStatement("DROP DATABASE IF EXISTS " + tempDb).execute();
            } catch (Exception e) {
                System.err.println("Warning: failed to drop temp database " + tempDb + ": " + e.getMessage());
            } finally {
                currentTempDb.remove();
            }
        }
    }
}
