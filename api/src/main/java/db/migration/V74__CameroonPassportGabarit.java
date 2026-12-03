package db.migration;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.UUID;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * Ajoute le gabarit livré du passeport camerounais, série 2021, page de données.
 * La photo reste dans le stockage des spécimens.
 */
public class V74__CameroonPassportGabarit extends BaseJavaMigration {

    private static final String FOLDER = "CAMEROON_PASSPORT_2021_FRONT";
    private static final String DOCUMENT_ID = "CAMEROON_PASSPORT:2021:FRONT";
    private static final String VERSION = "2021";

    @Override
    public void migrate(Context context) throws Exception {
        if (exists(context)) {
            return;
        }
        String coco = resource("db/migration/gabarits/" + FOLDER + "/annotations.coco.json");
        String sha = resource("db/migration/gabarits/" + FOLDER + "/reference.sha256").trim();
        Timestamp now = Timestamp.from(Instant.now());
        try (PreparedStatement statement = context.getConnection().prepareStatement(
                "INSERT INTO authenticity_entries "
                        + "(id, document_id, version, checksum_present, created_at, updated_at, coco_json, sha256, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            statement.setString(1, UUID.randomUUID().toString());
            statement.setString(2, DOCUMENT_ID);
            statement.setString(3, VERSION);
            statement.setBoolean(4, true);
            statement.setTimestamp(5, now);
            statement.setTimestamp(6, now);
            statement.setString(7, coco);
            statement.setString(8, sha);
            statement.setString(9, "ACTIVE");
            statement.executeUpdate();
        }
    }

    private static boolean exists(Context context) throws Exception {
        try (PreparedStatement statement = context.getConnection().prepareStatement(
                "SELECT 1 FROM authenticity_entries WHERE document_id = ?")) {
            statement.setString(1, DOCUMENT_ID);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
        
    }

    private static String resource(String path) throws Exception {
        try (InputStream in = V74__CameroonPassportGabarit.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Gabarit de migration absent : " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }
}
