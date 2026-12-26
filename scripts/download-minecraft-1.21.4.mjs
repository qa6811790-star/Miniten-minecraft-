#!/usr/bin/env node
/**
 * Automated Official Minecraft Java Edition 1.21.4 Downloader & Verifier
 * Sources strictly from official Mojang HTTPS endpoints — zero unofficial mirrors, zero fake files.
 *
 * Usage:
 *   node scripts/download-minecraft-1.21.4.mjs              # Downloads metadata, logging XML, client JAR, server JAR, Android-compatible libraries
 *   node scripts/download-minecraft-1.21.4.mjs --with-assets # Also downloads all 4,041 asset objects (~406 MB)
 */

import crypto from 'node:crypto';
import fs from 'node:fs';
import path from 'node:path';

const MANIFEST_URL = 'https://piston-meta.mojang.com/mc/game/version_manifest_v2.json';
const RESOURCES_BASE = 'https://resources.download.minecraft.net';
const TARGET_VERSION = '1.21.4';
const WITH_ASSETS = process.argv.includes('--with-assets');
const ROOT = path.resolve(process.cwd(), 'minecraft');

const OFFICIAL_HOSTS = new Set([
  'piston-meta.mojang.com',
  'piston-data.mojang.com',
  'launchermeta.mojang.com',
  'launcher.mojang.com',
  'libraries.minecraft.net',
  'resources.download.minecraft.net',
]);

function assertOfficialUrl(rawUrl) {
  const u = new URL(rawUrl);
  if (u.protocol !== 'https:' || !OFFICIAL_HOSTS.has(u.hostname.toLowerCase())) {
    throw new Error(`Refusing non-official or non-HTTPS URL: ${rawUrl}`);
  }
}

function isDesktopOnlyArtifact(fileName) {
  const lower = fileName.toLowerCase();
  if (
    lower.includes('natives-windows') ||
    lower.includes('natives-macos') ||
    lower.includes('natives-osx') ||
    lower.includes('natives-linux-x86_64') ||
    lower.includes('natives-linux-arm32')
  ) {
    return true;
  }
  if (lower.includes('natives-linux') && !lower.includes('arm64') && !lower.includes('aarch64')) {
    return true;
  }
  return false;
}

function isAllowedOnLinuxAndroid(rules) {
  if (!Array.isArray(rules) || rules.length === 0) return true;
  let allowed = false;
  for (const rule of rules) {
    const matchesOs = !rule.os || rule.os.name === 'linux';
    if (matchesOs) allowed = rule.action === 'allow';
  }
  return allowed;
}

function sha1File(filePath) {
  const hash = crypto.createHash('sha1');
  hash.update(fs.readFileSync(filePath));
  return hash.digest('hex');
}

function hasZipMagic(filePath) {
  const fd = fs.openSync(filePath, 'r');
  try {
    const buf = Buffer.alloc(4);
    const read = fs.readSync(fd, buf, 0, 4, 0);
    return read === 4 && buf[0] === 0x50 && buf[1] === 0x4b && (buf[2] === 0x03 || buf[2] === 0x05);
  } finally {
    fs.closeSync(fd);
  }
}

async function downloadVerified(url, dest, expectedSha1, expectedSize, checkZip = false) {
  assertOfficialUrl(url);
  fs.mkdirSync(path.dirname(dest), { recursive: true });

  if (fs.existsSync(dest)) {
    const actualSha1 = sha1File(dest);
    const size = fs.statSync(dest).size;
    if ((!expectedSha1 || actualSha1 === expectedSha1.toLowerCase()) && (!expectedSize || size === expectedSize)) {
      if (!checkZip || hasZipMagic(dest)) {
        return { status: 'skipped_verified', path: path.relative(process.cwd(), dest), size, sha1: actualSha1 };
      }
    }
  }

  let lastErr;
  for (let attempt = 1; attempt <= 3; attempt++) {
    try {
      const res = await fetch(url);
      if (!res.ok) throw new Error(`HTTP ${res.status}`);
      const arrayBuf = await res.arrayBuffer();
      const buf = Buffer.from(arrayBuf);
      const actualSha1 = crypto.createHash('sha1').update(buf).digest('hex');
      if (expectedSha1 && actualSha1 !== expectedSha1.toLowerCase()) {
        throw new Error(`SHA-1 mismatch: expected ${expectedSha1}, got ${actualSha1}`);
      }
      if (expectedSize && buf.length !== expectedSize) {
        throw new Error(`Size mismatch: expected ${expectedSize}, got ${buf.length}`);
      }
      const part = `${dest}.part`;
      fs.writeFileSync(part, buf);
      if (checkZip && !hasZipMagic(part)) {
        fs.unlinkSync(part);
        throw new Error('Downloaded archive failed ZIP/JAR magic header check');
      }
      fs.renameSync(part, dest);
      return { status: 'downloaded_verified', path: path.relative(process.cwd(), dest), size: buf.length, sha1: actualSha1 };
    } catch (err) {
      lastErr = err;
      if (attempt < 3) await new Promise((r) => setTimeout(r, 600 * attempt));
    }
  }
  throw new Error(`${url} failed after 3 attempts: ${lastErr?.message}`);
}

async function runPool(items, concurrency, worker) {
  const results = [];
  let idx = 0;
  async function next() {
    while (idx < items.length) {
      const current = idx++;
      results[current] = await worker(items[current], current);
    }
  }
  await Promise.all(Array.from({ length: Math.min(concurrency, items.length) }, () => next()));
  return results;
}

async function main() {
  // Ensure required workspace directory structure exists
  [
    'versions/1.21.4',
    'libraries',
    'assets/indexes',
    'assets/objects',
    'assets/log_configs',
    'runtime',
    'natives',
    'server',
  ].forEach((sub) => fs.mkdirSync(path.join(ROOT, sub), { recursive: true }));

  console.log('Fetching official Mojang version_manifest_v2.json...');
  assertOfficialUrl(MANIFEST_URL);
  const manifest = await fetch(MANIFEST_URL).then((r) => {
    if (!r.ok) throw new Error(`Manifest HTTP ${r.status}`);
    return r.json();
  });

  const entry = manifest.versions.find((v) => v.id === TARGET_VERSION);
  if (!entry) throw new Error(`Exact version ${TARGET_VERSION} not found in official manifest`);

  const report = {
    generatedAt: new Date().toISOString(),
    version: TARGET_VERSION,
    withAssets: WITH_ASSETS,
    downloaded: [],
    skippedVerified: [],
    excludedDesktopLibraries: [],
    failed: [],
    missingExternalDependencies: [
      'libpojavexec.so (AngelAuraMC/Amethyst-Android, LGPL-3.0, arm64-v8a)',
      'ARM64 OpenJDK 21 runtime (libjli.so, libjvm.so from PojavLauncherTeam/android-openjdk-build-multiarch)',
      'libgl4es_114.so (ptitSeb/gl4es, MIT — compiled via GitHub Actions)',
      'jre_lwjgl3glfw Android LWJGL3 bridge JARs (compiled via GitHub Actions)',
    ],
  };

  function record(r) {
    if (r.status === 'downloaded_verified') report.downloaded.push(r);
    else report.skippedVerified.push(r);
  }

  // 1. Version JSON
  const versionJsonPath = path.join(ROOT, 'versions', TARGET_VERSION, `${TARGET_VERSION}.json`);
  record(await downloadVerified(entry.url, versionJsonPath, entry.sha1, undefined, false));
  const versionJson = JSON.parse(fs.readFileSync(versionJsonPath, 'utf8'));

  // 2. Client JAR
  const client = versionJson.downloads.client;
  record(
    await downloadVerified(
      client.url,
      path.join(ROOT, 'versions', TARGET_VERSION, `${TARGET_VERSION}.jar`),
      client.sha1,
      client.size,
      true
    )
  );

  // 3. Dedicated Server JAR (stored separately — NOT used as game client)
  const server = versionJson.downloads.server;
  record(
    await downloadVerified(
      server.url,
      path.join(ROOT, 'server', `minecraft_server.${TARGET_VERSION}.jar`),
      server.sha1,
      server.size,
      true
    )
  );

  // 4. Asset Index JSON
  const assetIndex = versionJson.assetIndex;
  const assetIndexPath = path.join(ROOT, 'assets', 'indexes', `${assetIndex.id}.json`);
  record(await downloadVerified(assetIndex.url, assetIndexPath, assetIndex.sha1, assetIndex.size, false));
  const assetIndexJson = JSON.parse(fs.readFileSync(assetIndexPath, 'utf8'));

  // 5. Logging configuration XML
  const logFile = versionJson.logging?.client?.file;
  if (logFile) {
    record(
      await downloadVerified(
        logFile.url,
        path.join(ROOT, 'assets', 'log_configs', logFile.id),
        logFile.sha1,
        logFile.size,
        false
      )
    );
  }

  // 6. Android-compatible libraries
  const libsToFetch = [];
  for (const lib of versionJson.libraries) {
    if (!isAllowedOnLinuxAndroid(lib.rules)) continue;
    const artifact = lib.downloads?.artifact;
    if (!artifact) continue;
    const fileName = path.basename(artifact.path);
    if (isDesktopOnlyArtifact(fileName)) {
      report.excludedDesktopLibraries.push(artifact.path);
      continue;
    }
    libsToFetch.push(artifact);
  }

  console.log(`Downloading & verifying ${libsToFetch.length} Android-compatible library JARs...`);
  await runPool(libsToFetch, 8, async (art) => {
    try {
      const dest = path.join(ROOT, 'libraries', art.path);
      record(await downloadVerified(art.url, dest, art.sha1, art.size, true));
    } catch (err) {
      report.failed.push({ path: art.path, url: art.url, error: err.message });
    }
  });

  // 7. Asset objects (optional full download)
  const uniqueAssets = new Map();
  for (const obj of Object.values(assetIndexJson.objects || {})) {
    if (obj?.hash && obj.hash.length >= 4) uniqueAssets.set(obj.hash, obj.size);
  }
  report.assetObjectsCataloged = uniqueAssets.size;
  if (WITH_ASSETS) {
    const assetList = [...uniqueAssets.entries()].map(([hash, size]) => ({ hash, size }));
    console.log(`Downloading & verifying ${assetList.length} asset objects...`);
    await runPool(assetList, 16, async ({ hash, size }) => {
      const prefix = hash.slice(0, 2);
      const url = `${RESOURCES_BASE}/${prefix}/${hash}`;
      const dest = path.join(ROOT, 'assets', 'objects', prefix, hash);
      try {
        record(await downloadVerified(url, dest, hash, size, false));
      } catch (err) {
        report.failed.push({ path: `assets/objects/${prefix}/${hash}`, url, error: err.message });
      }
    });
  } else {
    report.assetsNote = `Skipped ${uniqueAssets.size} audio/texture objects (~406 MB). Re-run with --with-assets to download them locally.`;
  }

  const reportPath = path.join(ROOT, 'DOWNLOAD_REPORT.json');
  fs.writeFileSync(reportPath, JSON.stringify(report, null, 2));

  console.log(
    JSON.stringify(
      {
        downloadedCount: report.downloaded.length,
        skippedVerifiedCount: report.skippedVerified.length,
        excludedDesktopLibraries: report.excludedDesktopLibraries.length,
        failedCount: report.failed.length,
        assetObjectsCataloged: report.assetObjectsCataloged,
        withAssets: WITH_ASSETS,
        reportPath: path.relative(process.cwd(), reportPath),
      },
      null,
      2
    )
  );
  if (report.failed.length > 0) process.exitCode = 1;
}

main().catch((err) => {
  console.error('DOWNLOAD FAILED:', err.message);
  process.exit(1);
});
