package gigverse.config;

import gigverse.bl.exception.GigVerseException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class PropertiesLoader {

    private PropertiesLoader() {
    }

    public static Properties load(String resourceName) {
        if (resourceName == null || resourceName.trim().isEmpty()) {
            throw new GigVerseException("Missing resource name");
        }

        Properties properties = new Properties();
        try (InputStream input = PropertiesLoader.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (input == null) {
                throw new GigVerseException("Missing resource: " + resourceName);
            }
            properties.load(input);
            for (String name : properties.stringPropertyNames()) {
                String value = properties.getProperty(name);
                int comment = inlineCommentIndex(value);
                if (comment >= 0) {
                    value = value.substring(0, comment);
                }
                properties.setProperty(name, value.trim());
            }
            return properties;
        } catch (IOException e) {
            throw new GigVerseException("Failed to load " + resourceName, e);
        }
    }

    private static int inlineCommentIndex(String value) {
        for (int i = 1; i < value.length(); i++) {
            if (value.charAt(i) == '#' && Character.isWhitespace(value.charAt(i - 1))) {
                return i;
            }
        }
        return -1;
    }
}
