package com.kyc.services.documentia;

import com.kyc.dto.documentia.ParsedDocument;
import com.kyc.dto.documentia.ParsedDocument.ExtractedField;
import java.util.ArrayList;
import java.util.List;

/** La typographie se mesure après l'identité, seulement sur une pièce connue qui a du texte. */
public final class TypographyNeed {

    private TypographyNeed() {}

    public static boolean measure(ParsedDocument document) {
        if (document == null || document.typography() != null || document.classification() == null) {
            return false;
        }
        String code = document.classification().code();
        if (code == null || code.isBlank() || "UNKNOWN".equals(code)) {
            return false;
        }
        return !fieldNames(document).isEmpty();
    }

    public static List<String> fieldNames(ParsedDocument document) {
        List<String> names = new ArrayList<>();
        if (document == null || document.fields() == null) {
            return List.of();
        }
        for (ExtractedField field : document.fields()) {
            if (field == null || field.field() == null || field.field().isBlank()) {
                continue;
            }
            if ("mrz".equals(field.field()) || "barcode".equals(field.field())) {
                continue;
            }
            if (!names.contains(field.field())) {
                names.add(field.field());
            }
        }
        return List.copyOf(names);
    }
}
