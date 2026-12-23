#!/bin/bash
# Creates or updates the database user of triage-service, which only sees its own schema.
set -euo pipefail
: "${TRIAGE_DB_PASSWORD:?set TRIAGE_DB_PASSWORD}"
psql -v ON_ERROR_STOP=1 -v password="$TRIAGE_DB_PASSWORD" <<'SQL'
SELECT 'CREATE ROLE triage' WHERE NOT EXISTS (SELECT FROM pg_roles WHERE rolname = 'triage') \gexec
ALTER ROLE triage LOGIN PASSWORD :'password';
GRANT triage TO CURRENT_USER;
CREATE SCHEMA IF NOT EXISTS triage AUTHORIZATION triage;
SQL
