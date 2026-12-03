package db.migration;

import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.Arrays;
import java.util.UUID;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/**
 * Le registre ne lit plus le classpath. Cette migration copie une fois les quatre gabarits
 * livrés (COCO et somme) dans la table. La photo reste dans le stockage des spécimens.
 */
public class V73__AuthenticityTemplates extends BaseJavaMigration {

    private static final String[] FOLDERS = {
        "CANADA_PERMANENT_RESIDENT_2015_BACK",
        "CANADA_PERMANENT_RESIDENT_2015_FRONT",
        "QUEBEC_DRIVER_LICENSE_2024_BACK",
        "QUEBEC_DRIVER_LICENSE_2024_FRONT"
    };

    @Override
    public void migrate(Context context) throws Exception {
        execute(context, "ALTER TABLE authenticity_entries ADD COLUMN coco_json TEXT");
        execute(context, "ALTER TABLE authenticity_entries ADD COLUMN sha256 VARCHAR(64)");
        execute(context, "ALTER TABLE authenticity_entries ADD COLUMN status VARCHAR(16) NOT NULL DEFAULT 'DRAFT'");
        for (String folder : FOLDERS) {
            String[] identity = identity(folder);
            String coco = resource("db/migration/gabarits/" + folder + "/annotations.coco.json");
            String sha = resource("db/migration/gabarits/" + folder + "/reference.sha256").trim();
            if (exists(context, identity[0])) {
                fill(context, identity[0], identity[1], coco, sha);
                continue;
            }
            insert(context, identity[0], identity[1], coco, sha);
        }
    }

    private static boolean exists(Context context, String documentId) throws Exception {
        try (PreparedStatement statement = context.getConnection().prepareStatement(
                "SELECT 1 FROM authenticity_entries WHERE document_id = ?")) {
            statement.setString(1, documentId);
            try (ResultSet rows = statement.executeQuery()) {
                return rows.next();
            }
        }
    }

    private static void fill(Context context, String documentId, String version, String coco, String sha256)
            throws Exception {
        try (PreparedStatement statement = context.getConnection().prepareStatement(
                "UPDATE authenticity_entries SET version = ?, checksum_present = ?, updated_at = ?, "
                        + "coco_json = ?, sha256 = ?, status = ? WHERE document_id = ? AND coco_json IS NULL")) {
            statement.setString(1, version);
            statement.setBoolean(2, true);
            statement.setTimestamp(3, Timestamp.from(Instant.now()));
            statement.setString(4, coco);
            statement.setString(5, sha256);
            statement.setString(6, "ACTIVE");
            statement.setString(7, documentId);
            statement.executeUpdate();
        }
    }

    private static void insert(Context context, String documentId, String version, String coco, String sha256)
            throws Exception {
        Timestamp now = Timestamp.from(Instant.now());
        try (PreparedStatement statement = context.getConnection().prepareStatement(
                "INSERT INTO authenticity_entries "
                        + "(id, document_id, version, checksum_present, created_at, updated_at, coco_json, sha256, status) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)")) {
            statement.setString(1, UUID.randomUUID().toString());
            statement.setString(2, documentId);
            statement.setString(3, version);
            statement.setBoolean(4, true);
            statement.setTimestamp(5, now);
            statement.setTimestamp(6, now);
            statement.setString(7, coco);
            statement.setString(8, sha256);
            statement.setString(9, "ACTIVE");
            statement.executeUpdate();
        }
    }

    private static String[] identity(String folder) {
        String[] parts = folder.split("_");
        String side = parts[parts.length - 1];
        String version = parts[parts.length - 2];
        String code = String.join("_", Arrays.copyOf(parts, parts.length - 2));
        return new String[] {code + ":" + version + ":" + side, version};
    }

    private static String resource(String path) throws Exception {
        try (InputStream in = V73__AuthenticityTemplates.class.getClassLoader().getResourceAsStream(path)) {
            if (in == null) {
                throw new IllegalStateException("Gabarit de migration absent : " + path);
            }
            return new String(in.readAllBytes(), StandardCharsets.UTF_8);
        }
    }

    private static void execute(Context context, String sql) throws Exception {
        try (PreparedStatement statement = context.getConnection().prepareStatement(sql)) {
            statement.executeUpdate();
        }
    }
}
