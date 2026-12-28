#!/usr/bin/env node
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const appRoot = path.resolve(__dirname, '..')

function parseArgs(argv) {
  const args = {}
  for (let i = 0; i < argv.length; i++) {
    const key = argv[i]
    if (!key.startsWith('--')) continue
    const name = key.slice(2)
    const next = argv[i + 1]
    if (next !== undefined && !next.startsWith('--')) {
      args[name] = next
      i++
    } else {
      args[name] = true
    }
  }
  return args
}

const args = parseArgs(process.argv.slice(2))
const appJsonPath = path.join(appRoot, 'app.json')
const appJson = JSON.parse(fs.readFileSync(appJsonPath, 'utf8'))

const versionName = String(args['version-name'] || appJson.expo?.version || '').trim()
const versionCode = Number(args['version-code'] ?? appJson.expo?.android?.versionCode ?? 0)

if (!versionName || !Number.isInteger(versionCode) || versionCode <= 0) {
  console.error('Invalid versionName or versionCode in app.json or CLI arguments.')
  process.exit(1)
}

const repo = String(args.repo || 'DE5DES/just-seen').trim()
const releaseUrl = String(
  args['release-url'] || `https://github.com/${repo}/releases/tag/${versionName}`
).trim()
const apkUrl = String(
  args['apk-url'] ||
    `https://github.com/${repo}/releases/download/${versionName}/JustSeen-${versionName}-arm64-v8a.apk`
).trim()
const notes = typeof args.notes === 'string' ? args.notes : ''

const payload = {
  versionCode,
  versionName,
  notes,
  releaseUrl,
  apkUrl,
}

if (typeof args.sha256 === 'string' && args.sha256.trim()) {
  payload.sha256 = args.sha256.trim()
}

const json = `${JSON.stringify(payload, null, 2)}\n`

if (typeof args.out === 'string' && args.out.trim()) {
  const outPath = path.resolve(process.cwd(), args.out.trim())
  fs.mkdirSync(path.dirname(outPath), { recursive: true })
  fs.writeFileSync(outPath, json, 'utf8')
  console.log(`Wrote ${outPath}`)
} else {
  process.stdout.write(json)
}
