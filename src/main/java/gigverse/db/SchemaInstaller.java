package gigverse.db;

import gigverse.bl.exception.RepositoryException;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.stream.Collectors;

public final class SchemaInstaller {

    private SchemaInstaller() {
    }

    public static void install(Database db) {
        String sql = loadResource("schema.sql");
        db.withConnection(connection -> {
            try (Statement statement = connection.createStatement()) {
                for (String raw : sql.split(";")) {
                    String trimmed = raw.trim();
                    if (trimmed.isEmpty() || isCommentOnly(trimmed)) {
                        continue;
                    }
                    try {
                        statement.execute(trimmed);
                    } catch (SQLException e) {
                        if (!isAlreadyExists(e)) {
                            throw new RepositoryException("Failed to install schema: " + e.getMessage(), e);
                        }
                    }
                }
            } catch (SQLException e) {
                throw new RepositoryException("Failed to install schema: " + e.getMessage(), e);
            }
            return null;
        });
    }

    private static boolean isAlreadyExists(SQLException e) {
        if (e.getErrorCode() == 955) {
            return true;
        }
        String message = e.getMessage();
        if (message == null) {
            return false;
        }
        String upper = message.toUpperCase();
        return upper.contains("ORA-00955") || upper.contains("NAME IS ALREADY USED");
    }

    private static boolean isCommentOnly(String statement) {
        for (String line : statement.split("\\R")) {
            String trimmed = line.trim();
            if (!trimmed.isEmpty() && !trimmed.startsWith("--")) {
                return false;
            }
        }
        return true;
    }

    private static String loadResource(String name) {
        try (InputStream in = SchemaInstaller.class.getClassLoader().getResourceAsStream(name)) {
            if (in == null) {
                throw new RepositoryException("Missing resource: " + name);
            }
            try (BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8))) {
                return reader.lines().collect(Collectors.joining("\n"));
            }
        } catch (IOException e) {
            throw new RepositoryException("Failed to load resource: " + name, e);
        }
    }
}
