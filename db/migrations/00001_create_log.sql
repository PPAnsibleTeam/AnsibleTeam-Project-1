BEGIN;

CREATE TABLE IF NOT EXISTS log.migration (
    migration_id serial PRIMARY KEY,
    version      varchar(50)  NOT NULL UNIQUE,
    filename     varchar(255) NOT NULL UNIQUE,
    applied_at   timestamptz  NOT NULL DEFAULT now()
);

INSERT INTO log.migration (version, filename)
SELECT '00001', '00001_create_log.sql'
WHERE NOT EXISTS (
    SELECT 1 FROM log.migration WHERE filename = '00001_create_log.sql'
);

COMMIT;
