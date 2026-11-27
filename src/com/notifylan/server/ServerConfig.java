package com.notifylan.server;

import java.io.*;
import java.nio.file.*;
import java.util.Properties;

/**
 * Server settings stored in  %USERPROFILE%\NotifyLAN\server.properties
 * (a writable folder, so it also works when the app is installed in Program Files).
 */
public class ServerConfig {

    private static final Path DIR = Paths.get(System.getProperty("user.home"), "NotifyLAN");
    private static final Path FILE = DIR.resolve("server.properties");

    private final Properties props = new Properties();

    public ServerConfig() {
        props.setProperty("db.url",
                "jdbc:mysql://localhost:3306/notifylan?useSSL=false&allowPublicKeyRetrieval=true&serverTimezone=UTC");
        props.setProperty("db.user", "notifylan");
        props.setProperty("db.password", "notifylan123");
        props.setProperty("admin.name", "Admin");
        load();
    }

    private void load() {
        if (!Files.exists(FILE)) {
            save();            // write defaults the first time
            return;
        }
        try (InputStream in = Files.newInputStream(FILE)) {
            props.load(in);
        } catch (IOException e) {
            System.err.println("Could not read " + FILE + ": " + e.getMessage());
        }
    }

    public void save() {
        try {
            Files.createDirectories(DIR);
            try (OutputStream out = Files.newOutputStream(FILE)) {
                props.store(out, "NotifyLAN Server settings");
            }
        } catch (IOException e) {
            System.err.println("Could not save " + FILE + ": " + e.getMessage());
        }
    }

    public String getDbUrl() { return props.getProperty("db.url"); }
    public String getDbUser() { return props.getProperty("db.user"); }
    public String getDbPassword() { return props.getProperty("db.password"); }
    public String getAdminName() { return props.getProperty("admin.name", "Admin"); }

    public void setDb(String url, String user, String password) {
        props.setProperty("db.url", url);
        props.setProperty("db.user", user);
        props.setProperty("db.password", password);
    }

    public static Path getFile() { return FILE; }
}
