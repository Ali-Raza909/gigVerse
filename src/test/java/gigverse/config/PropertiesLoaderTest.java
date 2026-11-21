package gigverse.config;

import gigverse.bl.exception.GigVerseException;
import org.junit.jupiter.api.Test;

import java.util.Properties;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class PropertiesLoaderTest {

    @Test
    void loadsResourceWithoutCorruptingHashCharacters() {
        Properties properties = PropertiesLoader.load("properties-loader.properties");

        assertEquals("abc#123", properties.getProperty("value"));
        assertEquals("value with spaces", properties.getProperty("trimmed"));
        assertEquals("mock", properties.getProperty("mode"));
    }

    @Test
    void rejectsNullAndBlankResourceNames() {
        assertThrows(GigVerseException.class, () -> PropertiesLoader.load(null));
        assertThrows(GigVerseException.class, () -> PropertiesLoader.load("   "));
    }

    @Test
    void reportsMissingResources() {
        GigVerseException exception = assertThrows(
                GigVerseException.class,
                () -> PropertiesLoader.load("does-not-exist.properties")
        );

        assertEquals("Missing resource: does-not-exist.properties", exception.getMessage());
    }
}
