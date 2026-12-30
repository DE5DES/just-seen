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
    file: 'controls.blood',
    name: 'View.scroll_with register scroll metrics',
    marker: 'let si = v.known_scroll(sid)',
    oldText: `pub fn View.scroll_with<Msg>(mut v: View<Msg>, key: str, s: Style, o: ScrollOptions, body: |mut View<Msg>| -> ()) {
    let inside = v.between_bars(s)
    let _ = v.open_scroll(key, s, o, false)`,
    newText: `pub fn View.scroll_with<Msg>(mut v: View<Msg>, key: str, s: Style, o: ScrollOptions, body: |mut View<Msg>| -> ()) {
    let sid = v.id(key)
    let si = v.known_scroll(sid)
    if v.probe.kind == P_NONE && si < v.scrolls.len() { v.scrolls[si].turn = v.turn }
    let inside = v.between_bars(s)
    let _ = v.open_scroll(key, s, o, false)`,
  },
  {
    file: 'view.blood',
    name: 'View.scroll_metrics helper',
    marker: 'pub fn View.scroll_metrics<Msg>',
    oldText: `pub fn View.font<Msg>(mut v: View<Msg>, family: str) -> Font { .Named(v.name(family) - NAME_COUNT) }`,
    newText: `pub fn View.font<Msg>(mut v: View<Msg>, family: str) -> Font { .Named(v.name(family) - NAME_COUNT) }

pub fn View.scroll_metrics<Msg>(v: View<Msg>, path: str) -> (f32, f32, f32) {
    let i = v.scroll_at(Id.of(path))
    if i >= v.scrolls.len() { return (0.0, 0.0, 0.0) }
    (v.scrolls[i].y, v.scrolls[i].long, v.scrolls[i].height)
}`,
  },
  {
    file: 'cmds.blood',
    name: 'Cmds.scroll_to_instant',
    marker: 'pub fn Cmds.scroll_to_instant<Msg>',
    oldText: `pub fn Cmds.scroll_to<Msg>(mut c: Cmds<Msg>, path: str, y: f32) {
    c.list.push(.ScrollTo { id: Id.of(path), x: 0.0, y, animated: true, row: 0 })
}`,
    newText: `pub fn Cmds.scroll_to<Msg>(mut c: Cmds<Msg>, path: str, y: f32) {
    c.list.push(.ScrollTo { id: Id.of(path), x: 0.0, y, animated: true, row: 0 })
}

pub fn Cmds.scroll_to_instant<Msg>(mut c: Cmds<Msg>, path: str, y: f32) {
    c.list.push(.ScrollTo { id: Id.of(path), x: 0.0, y, animated: false, row: 0 })
}`,
  },
  {
    file: 'runtime.blood',
    name: 'Runtime.scrolled dirty sync for regular scroll views',
    marker: 'r.view.scrolls[i].count == 0',
    oldText: `            if r.view.scrolls[i].moved() { r.dirty = true }
            return`,
    newText: `            if r.view.scrolls[i].moved() || r.view.scrolls[i].count == 0 { r.dirty = true }
            return`,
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
