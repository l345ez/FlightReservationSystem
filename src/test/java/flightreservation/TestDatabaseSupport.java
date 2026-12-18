package flightreservation;

import flightreservation.data.DatabaseManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Path;

/**
 * Base test support that isolates each test against a fresh temporary SQLite database
 * initialized with the full schema and seeded demo data.
 */
public abstract class TestDatabaseSupport {

    @TempDir
    protected Path tempDir;

    protected Path dbPath;

    @BeforeEach
    void initIsolatedDatabase() {
        dbPath = tempDir.resolve("test-frs.db");
        System.setProperty("frs.db", dbPath.toString());
        DatabaseManager.reset();
        DatabaseManager.getInstance().initSchema();
    }

    @AfterEach
    void tearDownIsolatedDatabase() {
        DatabaseManager.reset();
        System.clearProperty("frs.db");
    }
}
