package gigverse.config;

import gigverse.bl.exception.GigVerseException;

import java.io.IOException;
import java.io.InputStream;
import java.util.Properties;

public final class PropertiesLoader {

    private PropertiesLoader() {
    }

    public static Properties load(String resourceName) {
        Properties properties = new Properties();
        try (InputStream input = PropertiesLoader.class.getClassLoader().getResourceAsStream(resourceName)) {
            if (input == null) {
                throw new GigVerseException("Missing resource: " + resourceName);
            }
            properties.load(input);
            return properties;
        } catch (IOException e) {
            throw new GigVerseException("Failed to load " + resourceName, e);
        }
    }
}
