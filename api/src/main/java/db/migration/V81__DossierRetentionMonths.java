package db.migration;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.Statement;
import java.sql.Timestamp;
import java.time.Instant;
import java.time.ZoneOffset;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Durée de conservation réglable, et date de fin pour l'authentification et le criblage. */
public class V81__DossierRetentionMonths extends BaseJavaMigration {

    private static final int MONTHS = 36;

    @Override
    public void migrate(Context context) throws Exception {
        try (Statement statement = context.getConnection().createStatement()) {
            statement.execute(
                    "ALTER TABLE idv_policies ADD COLUMN retention_months INT NOT NULL DEFAULT " + MONTHS);
            statement.execute(
                    "ALTER TABLE authentication_policies ADD COLUMN retention_months INT NOT NULL DEFAULT " + MONTHS);
            statement.execute("ALTER TABLE aml_policies ADD COLUMN retention_months INT NOT NULL DEFAULT " + MONTHS);
            statement.execute("ALTER TABLE authentications ADD COLUMN retained_until TIMESTAMP(6)");
            statement.execute("ALTER TABLE screenings ADD COLUMN retained_until TIMESTAMP(6)");
        }
        backfill(context, "authentications", true);
        backfill(context, "screenings", false);
        try (Statement statement = context.getConnection().createStatement()) {
            statement.execute("CREATE INDEX idx_authentications_retained_until ON authentications (retained_until)");
            statement.execute("CREATE INDEX idx_screenings_retained_until ON screenings (retained_until)");
        }
    }

    private static void backfill(Context context, String table, boolean decided) throws Exception {
        String select = decided
                ? "SELECT id, decided_at, created_at FROM " + table
                : "SELECT id, created_at FROM " + table;
        String update = "UPDATE " + table + " SET retained_until = ? WHERE id = ?";
        try (Statement read = context.getConnection().createStatement();
                ResultSet rows = read.executeQuery(select);
                PreparedStatement write = context.getConnection().prepareStatement(update)) {
            while (rows.next()) {
                Timestamp created = rows.getTimestamp("created_at");
                Timestamp basis = created;
                if (decided) {
                    Timestamp decidedAt = rows.getTimestamp("decided_at");
                    if (decidedAt != null) {
                        basis = decidedAt;
                    }
                }
                Instant until = basis.toInstant().atZone(ZoneOffset.UTC).plusMonths(MONTHS).toInstant();
                write.setTimestamp(1, Timestamp.from(until));
                write.setString(2, rows.getString("id"));
                write.addBatch();
            }
            write.executeBatch();
        }
    }
}
