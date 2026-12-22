ALTER TABLE two_factor_challenges
    ALTER COLUMN token_hash TYPE VARCHAR(64),
    ALTER COLUMN code_hash TYPE VARCHAR(64);
