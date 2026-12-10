package db.migration;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneOffset;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Pose la date jusqu'à laquelle chaque dossier d'identification reste conservé. */
public class V80__DossierRetention extends BaseJavaMigration {

    @Override
    public void migrate(Context context) throws Exception {
        try (Statement statement = context.getConnection().createStatement()) {
            statement.execute("ALTER TABLE verifications ADD COLUMN retained_until TIMESTAMP(6)");
        }
        String select = "SELECT id, decided_at, created_at FROM verifications";
        String update = "UPDATE verifications SET retained_until = ? WHERE id = ?";
        try (Statement read = context.getConnection().createStatement();
                ResultSet rows = read.executeQuery(select);
                PreparedStatement write = context.getConnection().prepareStatement(update)) {
            while (rows.next()) {
                Timestamp decided = rows.getTimestamp("decided_at");
                Timestamp created = rows.getTimestamp("created_at");
                Instant basis = (decided != null ? decided : created).toInstant();
                Instant until = basis.atZone(ZoneOffset.UTC).plusYears(5).toInstant();
                write.setTimestamp(1, Timestamp.from(until));
                write.setString(2, rows.getString("id"));
                write.addBatch();
            }
            write.executeBatch();
        }
        try (Statement statement = context.getConnection().createStatement()) {
            statement.execute("CREATE INDEX idx_verifications_retained_until ON verifications (retained_until)");
        }
    }
}
