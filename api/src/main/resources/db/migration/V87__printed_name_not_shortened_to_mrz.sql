UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'surname on the Name/Nom line; copy every printed word, including a repeated name"',
        'surname on the Name/Nom line; copy every printed word, including a repeated name. Read the printed zone and do not shorten the name to the MRZ"');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'surname on the line directly under the document number; copy every printed word, including a repeated name"',
        'surname on the line directly under the document number; copy every printed word, including a repeated name. Read the printed zone and do not shorten the name to the MRZ"');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'Copy every printed word, including a repeated name"',
        'Copy every printed word, including a repeated name. Read the printed zone and do not shorten the name to the MRZ"');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'given names on the line under the surname; copy every printed word, including a repeated given name"',
        'given names on the line under the surname; copy every printed word, including a repeated given name. Read the printed zone and do not shorten the name to the MRZ"');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'given names after <<, written with spaces and with no < character; copy every printed word, including a repeated given name"',
        'given names after <<, written with spaces and with no < character; copy every printed word, including a repeated given name. Read the printed zone and do not shorten the name to the MRZ"');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'field 1, Nom / Surname; copy every printed word, including a repeated surname"',
        'field 1, Nom / Surname; copy every printed word, including a repeated surname. Read the printed zone and do not shorten the name to the MRZ"');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'field 2, Prénoms / Given names; copy every printed word, including a repeated given name"',
        'field 2, Prénoms / Given names; copy every printed word, including a repeated given name. Read the printed zone and do not shorten the name to the MRZ"');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'Copy every surname word from field 1, including a repeated surname. Copy every given name word from field 2, including a repeated given name.',
        'Copy every surname word from field 1, including a repeated surname. Copy every given name word from field 2, including a repeated given name. Read the printed zone and do not shorten a printed name to match the MRZ.');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'Copy every printed surname word, including a repeated name. The given names are the next line. Copy every printed given name word, including a repeated given name.',
        'Copy every printed surname word, including a repeated name. The given names are the next line. Copy every printed given name word, including a repeated given name. Read the printed zone and do not shorten a printed name to match the MRZ.');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        '"hint":"copy every printed word, including a repeated given name"',
        '"hint":"copy every printed word, including a repeated given name. Read the printed zone and do not shorten the name to the MRZ"');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        '"hint":"copy every printed word, including a repeated name"',
        '"hint":"copy every printed word, including a repeated name. Read the printed zone and do not shorten the name to the MRZ"');
