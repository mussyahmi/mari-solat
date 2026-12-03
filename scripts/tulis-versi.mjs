// Writes public/version.json before every dev/build (predev/prebuild).
// `build` changes on every build, even when the version does not: releases on
// the same day share one version, so the version alone cannot tell a phone
// that a newer deploy exists. next.config.ts reads it back as
// NEXT_PUBLIC_BUILD_ID, and UpdatePrompt compares the two.
import { readFileSync, writeFileSync } from 'fs';
import { resolve, dirname } from 'path';
import { fileURLToPath } from 'url';

const root = resolve(dirname(fileURLToPath(import.meta.url)), '..');
const pkg = JSON.parse(readFileSync(resolve(root, 'package.json'), 'utf8'));
const build = Date.now().toString(36);
writeFileSync(resolve(root, 'public/version.json'), JSON.stringify({ version: pkg.version, build }));
console.log(`tulis-versi: public/version.json (v${pkg.version}, build ${build})`);
