package db.migration;

import java.sql.PreparedStatement;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Retire PASSPORT_TD3 du catalogue. Les analyses qui le citaient gardent leur ligne, sans version. */
public class V72__RemovePassportTd3 extends BaseJavaMigration {

    private static final String DEFINITION_ID = "018f5a00-0000-7000-8000-0000000000b1";
    private static final String VERSION_ID = "018f5a00-0000-7000-8000-0000000000b2";

    @Override
    public void migrate(Context context) throws Exception {
        execute(context, "UPDATE verification_document_analyses SET schema_version_id = NULL WHERE schema_version_id = ?", VERSION_ID);
        execute(context, "DELETE FROM idv_policy_documents WHERE definition_code = ?", "PASSPORT_TD3");
        execute(context, "DELETE FROM document_validation_rules WHERE version_id = ?", VERSION_ID);
        execute(context, "DELETE FROM document_fields WHERE version_id = ?", VERSION_ID);
        execute(context, "DELETE FROM document_definition_versions WHERE id = ?", VERSION_ID);
        execute(context, "DELETE FROM document_definitions WHERE id = ?", DEFINITION_ID);
    }

    private static void execute(Context context, String sql, String value) throws Exception {
        try (PreparedStatement statement = context.getConnection().prepareStatement(sql)) {
            statement.setString(1, value);
            statement.executeUpdate();
        }
    }
}
