import express from 'express';
import cors from 'cors';
import multer from 'multer';
import AdmZip from 'adm-zip';
import { createHash } from 'node:crypto';
import { mkdir, readFile, writeFile, unlink } from 'node:fs/promises';
import path from 'node:path';

const app = express();
const PORT = Number(process.env.PORT || 3001);
const STORE = path.resolve('storage');
await mkdir(path.join(STORE, 'tmp'), { recursive: true });
app.use(cors());
app.use(express.json());
app.use('/api/files', express.static(STORE));
const upload = multer({ dest: path.join(STORE, 'tmp'), limits: { fileSize: 700 * 1024 * 1024 } });

type ApkReport = { file: string; bytes: number; sha256: string; entries: number; dexFiles: string[]; nativeLibraries: string[]; modLoaderAssets: string[]; manifestPresent: boolean; warnings: string[] };
const reports = new Map<string, ApkReport>();

app.get('/api/health', (_req, res) => res.json({ ok: true, app: 'Phantom Patcher', runtime: 'TypeScript' }));
app.post('/api/analyze', upload.single('apk'), async (req, res) => {
  if (!req.file) return res.status(400).json({ error: 'Choose an APK first.' });
  try {
    const bytes = await readFile(req.file.path);
    if (bytes.subarray(0, 2).toString() !== 'PK') throw new Error('This file is not a valid ZIP-based APK.');
    const zip = new AdmZip(bytes);
    const entries = zip.getEntries().map(e => e.entryName);
    if (!entries.includes('AndroidManifest.xml')) throw new Error('AndroidManifest.xml is missing.');
    const dexFiles = entries.filter(n => /^classes(\d*)\.dex$/.test(n));
    const nativeLibraries = entries.filter(n => /^lib\/[^/]+\/[^/]+\.so$/.test(n));
    const modLoaderAssets = entries.filter(n => /^assets\/.*(modloader|libmain|loader).*\.so$/i.test(n));
    const sha256 = createHash('sha256').update(bytes).digest('hex');
    const id = `${Date.now()}-${sha256.slice(0, 8)}`;
    const safeName = path.basename(req.file.originalname).replace(/[^a-zA-Z0-9._-]/g, '_');
    const stored = `${id}-${safeName}`;
    await writeFile(path.join(STORE, stored), bytes);
    const warnings: string[] = [];
    if (!nativeLibraries.length) warnings.push('No standard lib/<abi> native libraries were found. Some Quest apps store native binaries in assets instead.');
    if (bytes.length > 500 * 1024 * 1024) warnings.push('Large APK: allow extra time for later processing.');
    const report: ApkReport = { file: stored, bytes: bytes.length, sha256, entries: entries.length, dexFiles, nativeLibraries, modLoaderAssets, manifestPresent: true, warnings };
    reports.set(id, report);
    await unlink(req.file.path).catch(() => undefined);
    res.json({ id, report, contents: entries.slice(0, 500) });
  } catch (e) {
    await unlink(req.file.path).catch(() => undefined);
    res.status(400).json({ error: e instanceof Error ? e.message : 'APK analysis failed.' });
  }
});
app.get('/api/report/:id', (req, res) => {
  const report = reports.get(req.params.id);
  if (!report) return res.status(404).json({ error: 'Analysis not found. Upload the APK again.' });
  res.json(report);
});
app.get('/api/download/:id', (req, res) => {
  const report = reports.get(req.params.id);
  if (!report) return res.status(404).json({ error: 'File not found.' });
  res.download(path.join(STORE, report.file));
});
const clientBuild = path.resolve('dist/client');
app.use(express.static(clientBuild));
app.get('*', (_req, res) => res.sendFile(path.join(clientBuild, 'index.html')));
app.listen(PORT, () => console.log(`Phantom Patcher API listening on http://localhost:${PORT}`));
