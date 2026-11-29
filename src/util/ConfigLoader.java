package util;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;

/** Loads local settings from db.properties. Never reads credentials from source code. */
public final class ConfigLoader {
    private static Properties properties;

    private ConfigLoader() {
    }

    public static synchronized Properties getProperties() throws IOException {
        if (properties != null) {
            return properties;
        }

        Path localFile = Paths.get("db.properties");
        Properties loaded = new Properties();

        if (Files.exists(localFile)) {
            try (InputStream input = Files.newInputStream(localFile)) {
                loaded.load(input);
            }
        } else {
            try (InputStream input = ConfigLoader.class.getResourceAsStream("/db.properties")) {
                if (input == null) {
                    throw new IOException("db.properties was not found. Copy db.properties.example to db.properties and enter your MySQL details.");
                }
                loaded.load(input);
            }
        }

        properties = loaded;
        return properties;
    }

    public static String getRequired(String key) throws IOException {
        String value = getProperties().getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            throw new IOException("Missing required setting '" + key + "' in db.properties.");
        }
        return value.trim();
    }

    public static int getInt(String key, int defaultValue) throws IOException {
        String value = getProperties().getProperty(key);
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        try {
            return Integer.parseInt(value.trim());
        } catch (NumberFormatException e) {
            throw new IOException("Setting '" + key + "' must be a whole number.");
        }
    }
}
