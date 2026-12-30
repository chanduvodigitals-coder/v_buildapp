'use strict';

// Generates original clean-room placeholder SVG cards/icons in backend/media/
// Replace these with final Lottie JSON / MP4 / WebP assets anytime without changing DB URLs.

const fs = require('fs');
const path = require('path');
const {
  FOCUS_AREAS,
  EXERCISES,
  WORKOUTS,
  PLANS,
  ACHIEVEMENTS,
} = require('../db/catalogData');

const MEDIA_ROOT = path.join(__dirname, '..', 'media');

const FOCUS_COLORS = {
  abs: ['#1F6FEB', '#0EA5E9'],
  chest: ['#FF5722', '#F97316'],
  arm: ['#7C3AED', '#A855F7'],
  leg: ['#059669', '#10B981'],
  'shoulder-back': ['#0F766E', '#14B8A6'],
  'full-body': ['#DC2626', '#FB7185'],
};

function ensureDir(dir) {
  fs.mkdirSync(dir, { recursive: true });
}

function escapeXml(text) {
  return String(text)
    .replace(/&/g, '&amp;')
    .replace(/</g, '&lt;')
    .replace(/>/g, '&gt;')
    .replace(/"/g, '&quot;');
}

function poseSvg(slug, focusSlug, name, muscle, mode, value, difficulty) {
  const [c1, c2] = FOCUS_COLORS[focusSlug] || ['#1F6FEB', '#4C8DFF'];
  const badge = mode === 'TIME' ? `${value}s` : `x${value}`;
  const bolts = '⚡'.repeat(difficulty);
  // Subtle pulsing silhouette so cards feel alive as animated SVGs
  const torsoY = focusSlug === 'chest' || focusSlug === 'abs' ? 128 : 98;
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 360 220" width="360" height="220">
  <defs>
    <linearGradient id="bg-${slug}" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="${c1}" stop-opacity="0.14"/>
      <stop offset="100%" stop-color="${c2}" stop-opacity="0.28"/>
    </linearGradient>
    <linearGradient id="acc-${slug}" x1="0" y1="0" x2="1" y2="0">
      <stop offset="0%" stop-color="${c1}"/>
      <stop offset="100%" stop-color="${c2}"/>
    </linearGradient>
  </defs>
  <rect width="360" height="220" rx="20" fill="url(#bg-${slug})"/>
  <circle cx="290" cy="48" r="68" fill="${c2}" fill-opacity="0.12"/>
  <rect x="20" y="18" rx="10" width="66" height="24" fill="url(#acc-${slug})"/>
  <text x="53" y="34" text-anchor="middle" fill="#fff" font-family="system-ui,sans-serif" font-size="12" font-weight="700">${escapeXml(badge)}</text>
  <text x="340" y="34" text-anchor="end" fill="${c1}" font-family="system-ui,sans-serif" font-size="13" font-weight="700">${escapeXml(bolts)}</text>
  <g transform="translate(180, ${torsoY})" stroke="${c1}" stroke-width="10" stroke-linecap="round" fill="none">
    <circle cx="0" cy="-42" r="14" fill="${c1}" stroke="none"/>
    <line x1="0" y1="-26" x2="0" y2="18">
      <animateTransform attributeName="transform" type="rotate" values="-4 0 0;4 0 0;-4 0 0" dur="1.8s" repeatCount="indefinite"/>
    </line>
    <line x1="-26" y1="-12" x2="26" y2="-12"/>
    <line x1="0" y1="18" x2="-18" y2="48"/>
    <line x1="0" y1="18" x2="18" y2="48"/>
  </g>
  <text x="20" y="186" fill="#0F172A" font-family="system-ui,sans-serif" font-size="16" font-weight="700">${escapeXml(name)}</text>
  <text x="20" y="206" fill="#475569" font-family="system-ui,sans-serif" font-size="12">${escapeXml(muscle)} • No Equipment</text>
</svg>`;
}

function coverSvg(title, subtitle, c1, c2, tag) {
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 640 300" width="640" height="300">
  <defs>
    <linearGradient id="g" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="${c1}"/>
      <stop offset="100%" stop-color="${c2}"/>
    </linearGradient>
  </defs>
  <rect width="640" height="300" rx="24" fill="url(#g)"/>
  <circle cx="560" cy="40" r="140" fill="#fff" fill-opacity="0.10"/>
  <circle cx="60" cy="270" r="95" fill="#000" fill-opacity="0.10"/>
  <rect x="34" y="34" rx="14" width="136" height="30" fill="#fff" fill-opacity="0.22"/>
  <text x="102" y="54" text-anchor="middle" fill="#fff" font-family="system-ui,sans-serif" font-size="13" font-weight="700">${escapeXml(tag)}</text>
  <text x="34" y="190" fill="#fff" font-family="system-ui,sans-serif" font-size="34" font-weight="800">${escapeXml(title)}</text>
  <text x="34" y="226" fill="#fff" fill-opacity="0.9" font-family="system-ui,sans-serif" font-size="17">${escapeXml(subtitle)}</text>
</svg>`;
}

function iconSvg(label, c1, c2) {
  return `<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 96 96" width="96" height="96">
  <defs>
    <linearGradient id="ig" x1="0" y1="0" x2="1" y2="1">
      <stop offset="0%" stop-color="${c1}"/>
      <stop offset="100%" stop-color="${c2}"/>
    </linearGradient>
  </defs>
  <rect width="96" height="96" rx="24" fill="url(#ig)"/>
  <text x="48" y="56" text-anchor="middle" fill="#fff" font-family="system-ui,sans-serif" font-size="28" font-weight="800">${escapeXml(label)}</text>
</svg>`;
}

function main() {
  ensureDir(path.join(MEDIA_ROOT, 'focus'));
  ensureDir(path.join(MEDIA_ROOT, 'exercises'));
  ensureDir(path.join(MEDIA_ROOT, 'workouts'));
  ensureDir(path.join(MEDIA_ROOT, 'plans'));
  ensureDir(path.join(MEDIA_ROOT, 'badges'));

  for (const f of FOCUS_AREAS) {
    const [c1, c2] = FOCUS_COLORS[f.slug] || ['#1F6FEB', '#4C8DFF'];
    const abbr = f.name.slice(0, 2).toUpperCase();
    fs.writeFileSync(path.join(MEDIA_ROOT, 'focus', `${f.slug}.svg`), iconSvg(abbr, c1, c2));
  }

  for (const ex of EXERCISES) {
    fs.writeFileSync(
      path.join(MEDIA_ROOT, 'exercises', `${ex.slug}.svg`),
      poseSvg(ex.slug, ex.focusSlug, ex.name, ex.primaryMuscle, ex.defaultMode, ex.defaultValue, ex.difficulty)
    );
  }

  for (const w of WORKOUTS) {
    const [c1, c2] = FOCUS_COLORS[w.focusSlug] || ['#1F6FEB', '#4C8DFF'];
    const levelTag = w.difficulty === 1 ? 'BEGINNER' : w.difficulty === 2 ? 'INTERMEDIATE' : 'ADVANCED';
    fs.writeFileSync(
      path.join(MEDIA_ROOT, 'workouts', `${w.slug}.svg`),
      coverSvg(w.title, w.subtitle, c1, c2, levelTag)
    );
  }

  for (const p of PLANS) {
    fs.writeFileSync(
      path.join(MEDIA_ROOT, 'plans', `${p.slug}.svg`),
      coverSvg(p.title, '4 Weeks • 28 Structured Days', '#0F172A', '#1F6FEB', '28-DAY PLAN')
    );
  }

  for (const a of ACHIEVEMENTS) {
    fs.writeFileSync(
      path.join(MEDIA_ROOT, 'badges', `${a.slug}.svg`),
      iconSvg(String(a.threshold), '#F59E0B', '#FF5722')
    );
  }

  console.log(
    `[media] Generated SVGs: ${FOCUS_AREAS.length} focus, ${EXERCISES.length} exercises, ` +
      `${WORKOUTS.length} workouts, ${PLANS.length} plans, ${ACHIEVEMENTS.length} badges.`
  );
}

main();
