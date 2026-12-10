package db.migration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Fige le dossier d'identification et pose le Canada comme autorité de la carte de résident. */
public class V79__IdvDossier extends BaseJavaMigration {

    private static final String[] PR_VERSIONS = {
        "018f5a00-0000-7000-8000-0000000000e2",
        "018f5a00-0000-7000-8000-0000000000e4"
    };

    @Override
    public void migrate(Context context) throws Exception {
        try (Statement statement = context.getConnection().createStatement()) {
            statement.execute("ALTER TABLE verifications ADD COLUMN decided_at TIMESTAMP(6)");
            statement.execute("ALTER TABLE verifications ADD COLUMN verification_method VARCHAR(32)");
            statement.execute("ALTER TABLE verifications ADD COLUMN vision_version VARCHAR(32)");
            statement.execute("ALTER TABLE verifications ADD COLUMN bio_version VARCHAR(32)");
        }
        ObjectMapper mapper = new ObjectMapper();
        String select = "SELECT schema_json FROM document_definition_versions WHERE id = ?";
        String update = "UPDATE document_definition_versions SET schema_json = ? WHERE id = ?";
        try (PreparedStatement read = context.getConnection().prepareStatement(select);
                PreparedStatement write = context.getConnection().prepareStatement(update)) {
            for (String id : PR_VERSIONS) {
                read.setString(1, id);
                try (ResultSet rows = read.executeQuery()) {
                    if (!rows.next()) {
                        continue;
                    }
                    ObjectNode schema = (ObjectNode) mapper.readTree(rows.getString(1));
                    schema.put("issuingJurisdiction", "CA");
                    write.setString(1, mapper.writeValueAsString(schema));
                    write.setString(2, id);
                    write.executeUpdate();
                }
            }
        }
    }
}
