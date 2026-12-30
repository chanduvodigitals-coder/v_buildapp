'use strict';

const fs = require('fs');
const path = require('path');
const mysql = require('mysql2/promise');
const { env } = require('../src/config/env');

const MIGRATIONS_DIR = path.join(__dirname, 'migrations');

async function runMigrations() {
  const safeDbName = env.db.database.replace(/[^a-zA-Z0-9_]/g, '');
  if (!safeDbName) {
    throw new Error('Invalid DB_NAME');
  }

  const baseConnOpts = {
    host: env.db.host,
    port: env.db.port,
    user: env.db.user,
    password: env.db.password,
    ...(env.db.ssl ? { ssl: { rejectUnauthorized: false } } : {}),
    multipleStatements: true,
    charset: 'utf8mb4',
  };

  let adminConn;
  try {
    // Cloud providers (Railway MySQL) already provision the database and may restrict CREATE DATABASE.
    adminConn = await mysql.createConnection({ ...baseConnOpts, database: env.db.database });
  } catch (err) {
    if (err.code !== 'ER_BAD_DB_ERROR') throw err;
    adminConn = await mysql.createConnection(baseConnOpts);
    await adminConn.query(
      `CREATE DATABASE IF NOT EXISTS \`${safeDbName}\` CHARACTER SET utf8mb4 COLLATE utf8mb4_unicode_ci`
    );
    await adminConn.query(`USE \`${safeDbName}\``);
  }

  try {

    await adminConn.query(`
      CREATE TABLE IF NOT EXISTS schema_migrations (
        version VARCHAR(64) NOT NULL,
        applied_at DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
        PRIMARY KEY (version)
      ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci
    `);

    const [appliedRows] = await adminConn.query('SELECT version FROM schema_migrations');
    const applied = new Set(appliedRows.map((r) => r.version));

    const files = fs
      .readdirSync(MIGRATIONS_DIR)
      .filter((f) => f.endsWith('.sql'))
      .sort();

    let count = 0;
    for (const file of files) {
      if (applied.has(file)) {
        continue;
      }
      const sql = fs.readFileSync(path.join(MIGRATIONS_DIR, file), 'utf8');
      await adminConn.query(sql);
      await adminConn.query('INSERT INTO schema_migrations (version) VALUES (?)', [file]);
      console.log(`[migrate] Applied ${file}`);
      count += 1;
    }

    await adminConn.query(
      `INSERT INTO content_versions (id, catalog_version) VALUES (1, 1)
       ON DUPLICATE KEY UPDATE id = VALUES(id)`
    );

    console.log(`[migrate] Done. Newly applied migrations: ${count}`);
  } finally {
    await adminConn.end();
  }
}

if (require.main === module) {
  runMigrations().catch((err) => {
    console.error('[migrate] Failed:', err.message);
    if (err.code === 'ER_ACCESS_DENIED_ERROR') {
      console.error('[migrate] Hint: Set DB_USER / DB_PASSWORD in backend/.env to match your XAMPP MySQL credentials.');
    }
    process.exit(1);
  });
}

module.exports = { runMigrations };
