#!/usr/bin/env node
import fs from 'fs'
import path from 'path'
import { fileURLToPath } from 'url'

const __dirname = path.dirname(fileURLToPath(import.meta.url))
const appRoot = path.resolve(__dirname, '..')

const ROOTS = [
  path.join(appRoot, 'node_modules', 'blood-native', 'blood', 'native'),
  path.join(appRoot, '.blood-native', 'native'),
]

const PATCHES = [
  {
    file: 'controls.blood',
    name: 'View.list_with',
    marker: 'pub fn View.list_with<Msg>',
    oldText: `pub fn View.list<Msg>(mut v: View<Msg>, key: str, count: u64, row: f32, s: Style, body: |mut View<Msg>, u64| -> ()) {
    let id = v.id(key)
    let s = v.between_bars(s)
    let i = v.open_scroll(key, s, ScrollOptions {}, false)`,
    newText: `pub fn View.list<Msg>(mut v: View<Msg>, key: str, count: u64, row: f32, s: Style, body: |mut View<Msg>, u64| -> ()) {
    v.list_with(key, count, row, s, ScrollOptions {}, body)
}

pub fn View.list_with<Msg>(mut v: View<Msg>, key: str, count: u64, row: f32, s: Style, o: ScrollOptions, body: |mut View<Msg>, u64| -> ()) {
    let id = v.id(key)
    let s = v.between_bars(s)
    let i = v.open_scroll(key, s, o, false)`,
  },
  {
    file: 'tree.blood',
    name: 'F_FIELD_SYNC flag',
    marker: 'pub const F_FIELD_SYNC: u32 = 1024',
    oldText: `pub const F_DRAG: u32 = 512`,
    newText: `pub const F_DRAG: u32 = 512
pub const F_FIELD_SYNC: u32 = 1024`,
  },
  {
    file: 'tree.blood',
    name: 'diff_attrs programmatic field text sync',
    marker: 'flags & F_FIELD_SYNC == 0',
    oldText: `let once = prev != NONE && new.nodes[to.to_u64()].flags & F_FIELD != 0 && new.attrs[at.to_u64()].key == K_TEXT`,
    newText: `let once = prev != NONE && new.nodes[to.to_u64()].flags & F_FIELD != 0 && new.nodes[to.to_u64()].flags & F_FIELD_SYNC == 0 && new.attrs[at.to_u64()].key == K_TEXT`,
  },
  {
    file: 'controls.blood',
    name: 'View.field programmatic text sync',
    marker: 'if v.input_differs(id, value)',
    oldText: `    v.tree.nodes[i.to_u64()].flags |= F_FIELD
    v.set_str(i, K_TEXT, value)`,
    newText: `    v.tree.nodes[i.to_u64()].flags |= F_FIELD
    if v.input_differs(id, value) { v.tree.nodes[i.to_u64()].flags |= F_FIELD_SYNC }
    v.set_str(i, K_TEXT, value)`,
  },
  {
    file: 'controls.blood',
    name: 'View.input_differs helper',
    marker: 'priv fn View.input_differs<Msg>',
    oldText: `priv fn View.count_of<Msg>(v: View<Msg>, id: Id) -> u32 {
    for i in v.inputs {
        if i.id == id { return i.count }
    }
    0
}`,
    newText: `priv fn View.count_of<Msg>(v: View<Msg>, id: Id) -> u32 {
    for i in v.inputs {
        if i.id == id { return i.count }
    }
    0
}

priv fn View.input_differs<Msg>(v: View<Msg>, id: Id, value: str) -> bool {
    for i in v.inputs {
        if i.id == id { return i.text != value }
    }
    false
}`,
  },
  {
    file: 'runtime.blood',
    name: 'sync_inputs empty selection reset',
    marker: 'let sel: i32 = if want.len() == 0',
    oldText: `        if r.view.inputs[at].text != want {
            let q = quoted(want)
            r.command(id, C_SET_TEXT_AND_SELECTION, "[$count,$q,-1,-1]")
        }`,
    newText: `        if r.view.inputs[at].text != want {
            let q = quoted(want)
            let sel: i32 = if want.len() == 0 { 0 } else { -1 }
            r.command(id, C_SET_TEXT_AND_SELECTION, "[$count,$q,$sel,$sel]")
        }`,
  },
]

let patchedCount = 0
for (const root of ROOTS) {
  for (const patch of PATCHES) {
    const filePath = path.join(root, patch.file)
    if (!fs.existsSync(filePath)) continue
    const content = fs.readFileSync(filePath, 'utf8')
    if (content.includes(patch.marker)) continue
    if (!content.includes(patch.oldText)) {
      console.warn(`[patch-blood-native] Pattern "${patch.name}" not found in ${path.relative(appRoot, filePath)}; skipping.`)
      continue
    }
    fs.writeFileSync(filePath, content.replace(patch.oldText, patch.newText), 'utf8')
    patchedCount += 1
    console.log(`[patch-blood-native] Applied "${patch.name}" to ${path.relative(appRoot, filePath)}`)
  }
}

if (patchedCount === 0) {
  console.log('[patch-blood-native] blood-native already up to date.')
}
