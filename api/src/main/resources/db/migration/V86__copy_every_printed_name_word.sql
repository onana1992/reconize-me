UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'surname on the Name/Nom line; it may contain two words',
        'surname on the Name/Nom line; copy every printed word, including a repeated name');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'surname on the line directly under the document number; it may contain two words',
        'surname on the line directly under the document number; copy every printed word, including a repeated name');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'every surname letter before <<, including a leading O. Write spaces, no <, and do not drop a letter that looked like 0',
        'every surname letter before <<, including a leading O. Write spaces, no <, and do not drop a letter that looked like 0. Copy every printed word, including a repeated name');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'given names on the line under the surname',
        'given names on the line under the surname; copy every printed word, including a repeated given name');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'given names after <<, written with spaces and with no < character',
        'given names after <<, written with spaces and with no < character; copy every printed word, including a repeated given name');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'field 2, Prénoms / Given names',
        'field 2, Prénoms / Given names; copy every printed word, including a repeated given name');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'Copy every surname word from field 1, including a repeated surname.',
        'Copy every surname word from field 1, including a repeated surname. Copy every given name word from field 2, including a repeated given name.');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        'The surname is the line directly under that number. The given names are the next line.',
        'The surname is the line directly under that number. Copy every printed surname word, including a repeated name. The given names are the next line. Copy every printed given name word, including a repeated given name.');

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        '{"name":"firstName","type":"NAME","required":true,"normalizer":"ICAO_NAME"}',
        '{"name":"firstName","type":"NAME","required":true,"normalizer":"ICAO_NAME","hint":"copy every printed word, including a repeated given name"}')
WHERE schema_json LIKE '%{"name":"firstName","type":"NAME","required":true,"normalizer":"ICAO_NAME"}%';

UPDATE document_definition_versions
SET schema_json = REPLACE(
        schema_json,
        '{"name":"lastName","type":"NAME","required":true,"normalizer":"ICAO_NAME"}',
        '{"name":"lastName","type":"NAME","required":true,"normalizer":"ICAO_NAME","hint":"copy every printed word, including a repeated name"}')
WHERE schema_json LIKE '%{"name":"lastName","type":"NAME","required":true,"normalizer":"ICAO_NAME"}%';
