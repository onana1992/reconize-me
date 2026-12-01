package db.migration;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.util.List;
import java.util.Map;
import org.flywaydb.core.api.migration.BaseJavaMigration;
import org.flywaydb.core.api.migration.Context;

/** Ajoute les signes distinctifs lus par le prompt, sans réécrire le reste du schéma. */
public class V71__DocumentMarks extends BaseJavaMigration {

    private static final Map<String, List<String>> MARKS = Map.of(
            "018f5a00-0000-7000-8000-0000000000a2",
            List.of(
                    "title Permis de conduire",
                    "Quebec wordmark at the upper left",
                    "photo on the left, fleur-de-lis on the right"),
            "018f5a00-0000-7000-8000-0000000000c2",
            List.of("no photo and no holder name", "PDF417 barcode at the upper left", "saaq.gouv.qc.ca"),
            "018f5a00-0000-7000-8000-0000000000e2",
            List.of(
                    "title Permanent Resident Card or Carte de résident permanent",
                    "issued by the Government of Canada"),
            "018f5a00-0000-7000-8000-0000000000e4",
            List.of("three-line machine-readable zone", "PD number printed above that zone"),
            "018f5a00-0000-7000-8000-0000000000b2",
            List.of("passport biodata page", "two-line machine-readable zone"));

    @Override
    public void migrate(Context context) throws Exception {
        ObjectMapper mapper = new ObjectMapper();
        String select = "SELECT schema_json FROM document_definition_versions WHERE id = ?";
        String update = "UPDATE document_definition_versions SET schema_json = ? WHERE id = ?";
        try (PreparedStatement read = context.getConnection().prepareStatement(select);
                PreparedStatement write = context.getConnection().prepareStatement(update)) {
            for (Map.Entry<String, List<String>> entry : MARKS.entrySet()) {
                read.setString(1, entry.getKey());
                try (ResultSet rows = read.executeQuery()) {
                    if (!rows.next()) {
                        continue;
                    }
                    ObjectNode schema = (ObjectNode) mapper.readTree(rows.getString(1));
                    ArrayNode marks = schema.putArray("marks");
                    entry.getValue().forEach(marks::add);
                    write.setString(1, mapper.writeValueAsString(schema));
                    write.setString(2, entry.getKey());
                    write.executeUpdate();
                }
            }
        }
    }
}
