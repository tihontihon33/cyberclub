package com.cyberclub.config;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class AppConfig {
    private final String dbUrl;
    private final String dbUser;
    private final String dbPassword;
    private final int serverPort;

    public AppConfig(Path configPath) {
        Properties props = new Properties();
        if (Files.exists(configPath)) {
            try (InputStream in = Files.newInputStream(configPath)) {
                props.load(in);
            } catch (IOException e) {
                throw new IllegalStateException("Не удалось прочитать файл конфигурации: " + configPath, e);
            }
        }
        this.dbUrl = props.getProperty("db.url", "jdbc:h2:file:./data/cyberclub;AUTO_SERVER=TRUE");
        this.dbUser = props.getProperty("db.user", "sa");
        this.dbPassword = props.getProperty("db.password", "");
        this.serverPort = Integer.parseInt(props.getProperty("server.port", "8080"));
    }

    public String getDbUrl() { return dbUrl; }
    public String getDbUser() { return dbUser; }
    public String getDbPassword() { return dbPassword; }
    public int getServerPort() { return serverPort; }
}
