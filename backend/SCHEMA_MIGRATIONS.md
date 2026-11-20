# Database schema migrations

Flyway is the schema change mechanism for MySQL environments. Hibernate is configured with
`ddl-auto=validate`; it must not create or update schema objects. H2 tests explicitly disable
Flyway and retain their isolated `create-drop` schema.

## Migration contents

`src/main/resources/db/migration/V1__Initial_schema.sql` is a data-free schema snapshot from the
development MySQL schema on 2026-10-30, before the wallet amount-sign correction. It defines these
24 InnoDB tables:

`chapter_editions`, `chapter_entitlements`, `chapter_price_adjustments`,
`chapter_price_reconciliations`, `chapter_purchases`, `chapter_sources`,
`chapter_translations`, `chapters`, `comment_reports`, `comment_votes`, `comments`,
`contact_messages`, `email_otps`, `invitations`, `novels`, `pending_registrations`,
`prompt_instructions`, `reactions`, `reader_library`, `terminology`,
`terminology_candidates`, `users`, `wallet_accounts`, and `wallet_ledger_entries`.

The snapshot preserves the observed column definitions, indexes, unique keys, check constraints,
and `utf8mb4` / `utf8mb4_unicode_ci` table defaults. It does not create the database itself; create
fresh schemas with those defaults. It has no foreign keys because none existed in the captured
schema. Runtime auto-increment counters and data are excluded. The pre-existing
`ix_chapter_reconciliation_status(status,id)` index is retained even though it is not declared in
the current reconciliation entity.

V1 deliberately retains the original `ck_wallet_ledger_amount_sign`, which permits only positive
`DEVELOPMENT_PROVISIONING_CREDIT` and negative `INTERNAL_DEBIT`.

V2 first inserts a deliberately invalid value into a temporary CHECK-protected table if it finds an
incompatible ledger row. MySQL then rejects that insert and aborts the migration before touching
the original constraint. If the preflight succeeds, V2 replaces the original constraint in one
`ALTER TABLE` statement. The wallet balance check is unchanged.

V3 adds the `PEARL_GIFT_DEBIT` ledger enum value and negative-amount constraint, then creates the
`pearl_gifts` table with sender-scoped idempotency, ledger linkage, source-shape checks, indexes, and
foreign keys. V3 is a schema change only; it does not create gifts or adjust wallet balances.
MySQL DDL can implicitly commit, so inspect the schema and Flyway history before any recovery from a
failed or interrupted V3 migration.

## Adopting an existing development schema

Do not run the application against a nonempty, unbaselined schema. Automatic baselining is disabled.
The existing schema must be compared with V1 and backed up before the explicit baseline operation.
The following PowerShell procedure assumes the MySQL 8 client tools are installed at the shown
path. `mysql_config_editor` prompts for the password; do not put it in a command argument or print
environment variables.

```powershell
$mysqlBin = 'C:\Program Files\MySQL\MySQL Server 8.0\bin'
& "$mysqlBin\mysql_config_editor.exe" set `
  --login-path=seaoftales-dev --host=127.0.0.1 --port=3306 `
  --user=seaoftales_app --password
if ($LASTEXITCODE -ne 0) { throw 'Could not configure the local MySQL login path.' }
```

### 1. Compare the database schema with V1

Run from the `backend` directory. Stop if the normalized DDL differs; investigate the difference
and prepare an explicit migration or revise the baseline snapshot before proceeding.

```powershell
$schemaDump = Join-Path $env:TEMP 'seaoftales-current-schema.sql'
& "$mysqlBin\mysqldump.exe" --login-path=seaoftales-dev --no-data `
  --no-tablespaces --skip-comments --skip-dump-date `
  --result-file=$schemaDump seaoftales
if ($LASTEXITCODE -ne 0) { throw 'Could not capture the current schema.' }

$actual = [IO.File]::ReadAllText($schemaDump)
$actual = [regex]::Replace($actual, '(?m)^/\*!.*?\*/;\s*\r?\n?', '')
$actual = [regex]::Replace($actual, '(?m)^DROP TABLE IF EXISTS `[^`]+`;\s*\r?\n?', '')
$actual = [regex]::Replace($actual, ' AUTO_INCREMENT=\d+', '')
$actual = $actual.Trim()

$expectedPath = 'src\main\resources\db\migration\V1__Initial_schema.sql'
$expected = [IO.File]::ReadAllText((Resolve-Path $expectedPath))
$expected = [regex]::Replace($expected, '(?m)^--.*(?:\r?\n|$)', '').Trim()
if ($actual -cne $expected) {
    throw 'Schema differs from V1. Do not baseline or migrate until reviewed.'
}

$dbDefaults = & "$mysqlBin\mysql.exe" --login-path=seaoftales-dev `
  --database=seaoftales --batch --skip-column-names `
  --execute="SELECT DEFAULT_CHARACTER_SET_NAME, DEFAULT_COLLATION_NAME FROM information_schema.SCHEMATA WHERE SCHEMA_NAME = DATABASE()"
if ($LASTEXITCODE -ne 0 -or $dbDefaults -ne 'utf8mb4	utf8mb4_unicode_ci') {
    throw 'Database character-set/collation defaults differ from the V1 source schema.'
}
```

This comparison intentionally ignores only dump session directives, `DROP TABLE IF EXISTS`
statements emitted by `mysqldump`, and current auto-increment counters. All table DDL remains part
of the comparison.

### 2. Back up the database

Use the approved backup destination and retention policy. Restrict access to the resulting file;
it contains application data.

```powershell
$backup = Join-Path $env:USERPROFILE `
  ("seaoftales-pre-flyway-{0}.sql" -f (Get-Date -Format 'yyyyMMdd-HHmmss'))
& "$mysqlBin\mysqldump.exe" --login-path=seaoftales-dev --single-transaction `
  --no-tablespaces --databases seaoftales --result-file=$backup
if ($LASTEXITCODE -ne 0) { throw 'Database backup failed; do not baseline.' }
```

This dump is made **before** baselining, so it does not contain `flyway_schema_history` or the
later version-1 baseline record. A nonempty file alone is not proof of a complete or restorable
backup: it may be truncated or contain SQL that cannot be restored.

Verify that the file exists, has content, and record its SHA-256 checksum in the approved backup
record. Keep the dump access-controlled because it contains application data:

```powershell
if (-not (Test-Path -LiteralPath $backup -PathType Leaf)) { throw 'Backup file is missing.' }
if ((Get-Item -LiteralPath $backup).Length -le 0) { throw 'Backup file is empty.' }
Get-FileHash -LiteralPath $backup -Algorithm SHA256
```

Verify restorability by restoring the dump into a separate, isolated, disposable MySQL 8 instance
that is not the development or production server. Confirm the restore completes, expected tables
exist, and restored schema matches the source schema/V1 comparison above. Record the restore result
and checksum. Do not use the live `seaoftales` schema as a restore target. A successful dump command
and nonzero file size alone do not establish restorability.

If this pre-baseline backup is restored later, it will not restore Flyway history or the baseline
record. Repeat schema parity comparison against V1, perform the history preflight below, explicitly
baseline at version 1, verify that baseline record, and only then continue to migration. Do not
proceed directly from restore to `flyway:migrate`.

### 3. Preflight existing Flyway history

Before baselining, check whether the history table exists. This read-only query works even when it
does not:

```powershell
$historyTable = & "$mysqlBin\mysql.exe" --login-path=seaoftales-dev `
  --database=seaoftales --batch --skip-column-names `
  --execute="SELECT COUNT(*) FROM information_schema.TABLES WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'flyway_schema_history'"
if ($LASTEXITCODE -ne 0) { throw 'Could not inspect Flyway history-table existence.' }
if ($historyTable -ne '0') {
    & "$mysqlBin\mysql.exe" --login-path=seaoftales-dev --database=seaoftales `
      --execute="SELECT installed_rank, version, description, type, script, success FROM flyway_schema_history ORDER BY installed_rank"
    throw 'Flyway history already exists. Stop and inspect it; do not baseline, overwrite, drop, or recreate it automatically.'
}
```

The expected pre-baseline result is that the table does not exist. If it exists, even if it appears
empty, or if it contains entries, stop and inspect it with the database owner. Do not baseline over
existing history and never drop, recreate, or overwrite it automatically. Resolve any history/schema
discrepancy through a reviewed recovery plan before continuing.

### 4. Establish baseline version 1

Set the connection values in the current PowerShell process. The password is read from the
existing environment variable and is not included in the Maven command line.

```powershell
$env:FLYWAY_URL = 'jdbc:mysql://127.0.0.1:3306/seaoftales'
$env:FLYWAY_USER = 'seaoftales_app'
$env:FLYWAY_PASSWORD = $env:SEAOFTALES_DB_PASSWORD
.\mvnw.cmd flyway:baseline "-Dflyway.baselineVersion=1"
if ($LASTEXITCODE -ne 0) { throw 'Flyway baseline failed.' }
```

Baseline is an explicit operator action, not `baseline-on-migrate`. It records the existing schema
as version 1 and does not execute V1. Do not run migration until the baseline is verified below.

### 5. Mandatory baseline verification (before migration)

Use the same environment variables and Maven Flyway plugin configuration shown above. `flyway:info`
is read-only. It must show version `1` in the baseline state before V2 is run:

```powershell
.\mvnw.cmd flyway:info
if ($LASTEXITCODE -ne 0) { throw 'Could not verify Flyway baseline status.' }

& "$mysqlBin\mysql.exe" --login-path=seaoftales-dev --database=seaoftales `
  --batch --raw `
  --execute="SELECT installed_rank, version, description, type, script, success FROM flyway_schema_history ORDER BY installed_rank"
if ($LASTEXITCODE -ne 0) { throw 'Could not read Flyway baseline history.' }
```

The direct query must return exactly the expected baseline record: version `1`, type `BASELINE`,
and `success = 1` (with description/script values generated by the installed Flyway version). At
this point there must be no V2 or unrelated entries. Compare both outputs. **STOP** if history is
missing, the baseline row is absent or unsuccessful, its version/type differs, extra/unrelated
entries exist, or `flyway:info` and the query disagree. Do not apply V2 until the discrepancy is
understood and reviewed.

### 6. Apply V2

Only after verifying the baseline history row and backup, run:

```powershell
.\mvnw.cmd flyway:migrate
if ($LASTEXITCODE -ne 0) { throw 'Flyway migration failed.' }
```

#### V2 failure or uncertain outcome

MySQL DDL can implicitly commit. Thus V2's `ALTER TABLE` may have changed the schema even if
Flyway failed to record migration success; actual schema and `flyway_schema_history` can temporarily
disagree. If V2 fails or its connection is lost, stop other migration attempts and **do not blindly
rerun V2, run `flyway:repair`, or manually mark V2 successful**. Inspect actual schema and history:

```powershell
.\mvnw.cmd flyway:info
if ($LASTEXITCODE -ne 0) { throw 'Could not inspect Flyway status after V2 failure.' }

& "$mysqlBin\mysql.exe" --login-path=seaoftales-dev --database=seaoftales `
  --execute="SHOW CREATE TABLE wallet_ledger_entries; SHOW CREATE TABLE wallet_accounts; SELECT tc.TABLE_NAME, tc.CONSTRAINT_NAME, tc.CONSTRAINT_TYPE, cc.CHECK_CLAUSE FROM information_schema.TABLE_CONSTRAINTS tc LEFT JOIN information_schema.CHECK_CONSTRAINTS cc ON cc.CONSTRAINT_SCHEMA = tc.CONSTRAINT_SCHEMA AND cc.CONSTRAINT_NAME = tc.CONSTRAINT_NAME WHERE tc.CONSTRAINT_SCHEMA = DATABASE() AND tc.TABLE_NAME IN ('wallet_ledger_entries','wallet_accounts') AND tc.CONSTRAINT_TYPE = 'CHECK' ORDER BY tc.TABLE_NAME, tc.CONSTRAINT_NAME; SELECT installed_rank, version, description, type, script, success FROM flyway_schema_history ORDER BY installed_rank"
if ($LASTEXITCODE -ne 0) { throw 'Could not inspect wallet constraints and Flyway history.' }
```

Verify the exact `ck_wallet_ledger_amount_sign` definition, the unchanged
`ck_wallet_balance_nonnegative` constraint, whether the original V1 amount-sign constraint remains
or has been replaced, and V2's Flyway history status. Preserve the output and take a fresh backup
before recovery. If the original constraint remains and the V2 definition is absent, diagnose the
cause and verify the preflight conditions before retrying from a fresh migration connection. If the
V2 definition exists and the original is absent while history does not show successful V2, stop for
a DBA-reviewed Flyway recovery decision. Do not re-execute the non-idempotent `DROP CHECK` blindly.
A history repair or success reconciliation is allowed only after the actual schema is verified to
match V2 exactly, data checks pass, and the recovery is reviewed and recorded; history editing is
not a substitute for schema verification.

#### V2 preflight failure and temporary table

V2 uses `_flyway_wallet_ledger_sign_preflight` as a temporary, connection-local table. If the
validation insert fails, execution stops before the explicit drop and before altering the original
constraint. MySQL temporary tables belong to their connection and may remain on the failed
connection until it closes; they are not permanent schema objects. Do not drop or alter the original
constraint in response to this failure.

Inspect incompatible ledger rows and verify the original `ck_wallet_ledger_amount_sign` definition
remains intact. Resolve data issues only through a separately reviewed correction. Establish a
fresh migration connection, verify again that the original constraint remains intact and the wallet
balance check is present, and only then retry V2. The new connection will not inherit the old
temporary table; V2 also starts by dropping any same-named temporary table in its current connection.

For a fresh, empty database, create the schema with
`CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci` and run `flyway:migrate` without baselining;
Flyway then executes V1 and V2.

### 7. Verify after migration

```powershell
.\mvnw.cmd flyway:info
if ($LASTEXITCODE -ne 0) { throw 'Could not read Flyway migration status.' }

& "$mysqlBin\mysql.exe" --login-path=seaoftales-dev --database=seaoftales `
  --execute="SHOW CREATE TABLE wallet_ledger_entries; SELECT COUNT(*) AS incompatible_rows FROM wallet_ledger_entries WHERE NOT ((transaction_type IN ('ADMINISTRATIVE_CREDIT','DEVELOPMENT_PROVISIONING_CREDIT','CHAPTER_PRICE_DECREASE_CREDIT') AND amount > 0) OR (transaction_type IN ('INTERNAL_DEBIT','CHAPTER_PURCHASE_DEBIT') AND amount < 0)); SELECT version, description, type, success FROM flyway_schema_history ORDER BY installed_rank"
if ($LASTEXITCODE -ne 0) { throw 'Schema verification failed.' }
```

Expect Flyway version 2 to be successful, `incompatible_rows` to be zero, and both wallet checks
to remain present. Do not use `flyway:clean` on a shared database. Prefer forward fixes; restoring
a backup is the only general rollback that also restores matching Flyway history.
