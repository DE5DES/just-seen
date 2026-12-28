#!/usr/bin/env node
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const appRoot = path.resolve(__dirname, '..')

const TARGETS = [
  path.join(appRoot, 'node_modules', 'blood-native', 'blood', 'native', 'controls.blood'),
  path.join(appRoot, '.blood-native', 'native', 'controls.blood'),
]

const OLD_BLOCK = `pub fn View.list<Msg>(mut v: View<Msg>, key: str, count: u64, row: f32, s: Style, body: |mut View<Msg>, u64| -> ()) {
    let id = v.id(key)
    let s = v.between_bars(s)
    let i = v.open_scroll(key, s, ScrollOptions {}, false)`

const NEW_BLOCK = `pub fn View.list<Msg>(mut v: View<Msg>, key: str, count: u64, row: f32, s: Style, body: |mut View<Msg>, u64| -> ()) {
    v.list_with(key, count, row, s, ScrollOptions {}, body)
}

pub fn View.list_with<Msg>(mut v: View<Msg>, key: str, count: u64, row: f32, s: Style, o: ScrollOptions, body: |mut View<Msg>, u64| -> ()) {
    let id = v.id(key)
    let s = v.between_bars(s)
    let i = v.open_scroll(key, s, o, false)`

let patchedCount = 0
for (const filePath of TARGETS) {
  if (!fs.existsSync(filePath)) continue
  const content = fs.readFileSync(filePath, 'utf8')
  if (content.includes('pub fn View.list_with<Msg>')) {
    continue
  }
  if (!content.includes(OLD_BLOCK)) {
    console.warn(`[patch-blood-native] Pattern not found in ${path.relative(appRoot, filePath)}; skipping.`)
    continue
  }
  fs.writeFileSync(filePath, content.replace(OLD_BLOCK, NEW_BLOCK), 'utf8')
  patchedCount += 1
  console.log(`[patch-blood-native] Added View.list_with to ${path.relative(appRoot, filePath)}`)
}

if (patchedCount === 0) {
  console.log('[patch-blood-native] blood-native already up to date.')
}
