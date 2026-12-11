package io.github.rolano.hardcoretoggle;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Properties;

final class HeartPreferences {
    private final Path file;
    private final Properties scopes = new Properties();

    HeartPreferences(Path file) {
        this.file = file;
        if (Files.isRegularFile(file)) {
            try (java.io.InputStream input = Files.newInputStream(file)) {
                scopes.load(input);
            } catch (IOException | IllegalArgumentException ignored) {
                scopes.clear();
            }
        }
    }

    boolean isFlipped(String scope) {
        return Boolean.parseBoolean(scopes.getProperty(scope));
    }

    boolean toggle(String scope) {
        boolean next = !isFlipped(scope);
        if (next) {
            scopes.setProperty(scope, "true");
        } else {
            scopes.remove(scope);
        }
        save();
        return next;
    }

    private void save() {
        Path pending = file.resolveSibling(file.getFileName() + ".tmp");
        try {
            Files.createDirectories(file.getParent());
            try (java.io.OutputStream output = Files.newOutputStream(pending)) {
                scopes.store(output, null);
            }
            try {
                Files.move(pending, file, StandardCopyOption.REPLACE_EXISTING, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException ignored) {
                Files.move(pending, file, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException error) {
            java.util.logging.Logger.getLogger("hardcore_toggle").log(java.util.logging.Level.WARNING, "Could not save heart styles", error);
        }
    }
}
