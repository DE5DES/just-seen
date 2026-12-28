#!/usr/bin/env node
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const appRoot = path.resolve(__dirname, '..')

const pad = (n) => String(n).padStart(2, '0')
const now = new Date()

let yyyy = now.getUTCFullYear()
let mm = pad(now.getUTCMonth() + 1)
let dd = pad(now.getUTCDate())
let hh = pad(now.getUTCHours())
let min = pad(now.getUTCMinutes())

// CalVer UTC format: YYYY.MM.DD-HHMMZ
const custom = process.argv[2]
if (custom) {
  const m = custom.match(/^(\d{4})\.(\d{2})\.(\d{2})-(\d{2})(\d{2})Z$/)
  if (!m) {
    console.error('Expected format: YYYY.MM.DD-HHMMZ (e.g. 2026.12.28-0545Z)')
    process.exit(1)
  }
  ;[, yyyy, mm, dd, hh, min] = [null, Number(m[1]), m[2], m[3], m[4], m[5]]
}

const versionName = `${yyyy}.${mm}.${dd}-${hh}${min}Z`
// Android versionCode must fit signed 32-bit int (<= 2,147,483,647).
// UTC Unix epoch minutes strictly increases every minute and stays valid past year 6000.
const utcMs = Date.UTC(Number(yyyy), Number(mm) - 1, Number(dd), Number(hh), Number(min))
const versionCode = Math.floor(utcMs / 60000)

// Lowercase z suffix satisfies strict SemVer 2.0 prerelease identifier rules in package.json
const npmVersion = versionName.toLowerCase()

// 1. Update app.json
const appJsonPath = path.join(appRoot, 'app.json')
const appJson = JSON.parse(fs.readFileSync(appJsonPath, 'utf8'))
appJson.expo.version = versionName
appJson.expo.android = appJson.expo.android || {}
appJson.expo.android.versionCode = versionCode
fs.writeFileSync(appJsonPath, `${JSON.stringify(appJson, null, 2)}\n`, 'utf8')

// 2. Update package.json
const pkgPath = path.join(appRoot, 'package.json')
const pkg = JSON.parse(fs.readFileSync(pkgPath, 'utf8'))
pkg.version = npmVersion
fs.writeFileSync(pkgPath, `${JSON.stringify(pkg, null, 2)}\n`, 'utf8')

// 3. Update src/version.blood
const verBloodPath = path.join(appRoot, 'src', 'version.blood')
fs.writeFileSync(
  verBloodPath,
  `namespace app\n\npub const APP_VERSION: str = "${versionName}"\npub const APP_VERSION_CODE: i64 = ${versionCode}\n`,
  'utf8'
)

// 4. Sync android/app/build.gradle if present (so direct Gradle builds stay in sync without prebuild)
const gradlePath = path.join(appRoot, 'android', 'app', 'build.gradle')
if (fs.existsSync(gradlePath)) {
  const gradle = fs.readFileSync(gradlePath, 'utf8')
  const updated = gradle
    .replace(/(\bversionCode\s+)\d+/, `$1${versionCode}`)
    .replace(/(\bversionName\s+)"[^"]*"/, `$1"${versionName}"`)
  if (updated !== gradle) {
    fs.writeFileSync(gradlePath, updated, 'utf8')
  }
}

console.log(JSON.stringify({ versionName, versionCode, npmVersion }, null, 2))
