'use strict';

const dotenv = require('dotenv');
const path = require('path');

dotenv.config({ path: path.resolve(__dirname, '..', '..', '.env') });

function parseMysqlUrl(rawUrl) {
  if (!rawUrl) return null;
  try {
    const u = new URL(rawUrl);
    return {
      host: u.hostname,
      port: Number(u.port || 3306),
      user: decodeURIComponent(u.username || 'root'),
      password: decodeURIComponent(u.password || ''),
      database: u.pathname.replace(/^\//, '') || 'railway',
    };
  } catch {
    return null;
  }
}

const urlDb = parseMysqlUrl(process.env.MYSQL_URL || process.env.DATABASE_URL);

const env = {
  nodeEnv: process.env.NODE_ENV || 'development',
  isTest: process.env.NODE_ENV === 'test',
  port: Number(process.env.PORT || 4000),
  logLevel: process.env.LOG_LEVEL || (process.env.NODE_ENV === 'test' ? 'silent' : 'info'),
  corsOrigins: (process.env.CORS_ORIGIN || '*')
    .split(',')
    .map((s) => s.trim())
    .filter(Boolean),
  db: {
    host: process.env.DB_HOST || process.env.MYSQLHOST || urlDb?.host || '127.0.0.1',
    port: Number(process.env.DB_PORT || process.env.MYSQLPORT || urlDb?.port || 3306),
    user: process.env.DB_USER || process.env.MYSQLUSER || urlDb?.user || 'root',
    password:
      process.env.DB_PASSWORD ??
      process.env.MYSQLPASSWORD ??
      urlDb?.password ??
      '',
    database: process.env.DB_NAME || process.env.MYSQLDATABASE || urlDb?.database || 'homeworkout_db',
    connectionLimit: Number(process.env.DB_POOL_SIZE || 10),
    ssl: process.env.DB_SSL === 'true',
  },
  jwt: {
    accessSecret: process.env.JWT_ACCESS_SECRET || '',
    refreshSecret: process.env.JWT_REFRESH_SECRET || '',
    accessTtl: process.env.JWT_ACCESS_TTL || '30m',
    refreshTtlDays: Number(process.env.JWT_REFRESH_TTL_DAYS || 30),
  },
  rateLimit: {
    windowMs: Number(process.env.RATE_LIMIT_WINDOW_MS || 60000),
    max: Number(process.env.RATE_LIMIT_MAX || 180),
    authMax: Number(process.env.AUTH_RATE_LIMIT_MAX || 30),
  },
  groq: {
    apiKey: process.env.GROQ_API_KEY || '',
    model: process.env.GROQ_MODEL || 'openai/gpt-oss-120b',
  },
};

function validateEnv() {
  const missing = [];
  if (!env.jwt.accessSecret || env.jwt.accessSecret.length < 16) {
    missing.push('JWT_ACCESS_SECRET (min 16 chars)');
  }
  if (!env.jwt.refreshSecret || env.jwt.refreshSecret.length < 16) {
    missing.push('JWT_REFRESH_SECRET (min 16 chars)');
  }
  if (missing.length > 0) {
    throw new Error(`Missing or invalid environment variables: ${missing.join(', ')}. Copy .env.example to .env and configure secrets.`);
  }
}

module.exports = { env, validateEnv };
