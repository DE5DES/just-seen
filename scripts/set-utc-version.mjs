#!/usr/bin/env node
import fs from 'node:fs'
import path from 'node:path'

const now = new Date()
const pad = (n) => String(n).padStart(2, '0')
const versionName = `${now.getUTCFullYear()}.${pad(now.getUTCMonth() + 1)}.${pad(now.getUTCDate())}-${pad(now.getUTCHours())}${pad(now.getUTCMinutes())}Z`
const versionCode = Math.floor(now.getTime() / 60000)

const target = path.resolve(import.meta.dirname, '..', 'version.properties')
fs.writeFileSync(target, `VERSION_NAME=${versionName}\nVERSION_CODE=${versionCode}\n`, 'utf8')
console.log(`Updated ${target}: ${versionName} (${versionCode})`)
