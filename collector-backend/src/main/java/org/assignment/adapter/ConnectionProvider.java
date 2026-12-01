package org.assignment.adapter;

import org.assignment.config.AppConfig;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;

public class ConnectionProvider {
    private final AppConfig config;

    public ConnectionProvider(AppConfig config) {
        this.config = config;
    }

    public Connection openConnection() throws SQLException {
        return DriverManager.getConnection(
                config.dbUrl(), config.dbUser(), config.dbPass());
    }
}
