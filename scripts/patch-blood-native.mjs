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
    marker: ['r.view.scrolls[i].count == 0', 'priv fn Runtime.wake_scroll_bar<'],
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
  {
    file: 'view.blood',
    name: 'Scroll auto-hide visibility state fields',
    marker: 'last_scroll_ms: i64 = 0',
    oldText: `    jump: Jump = Jump {}
    heights: Heights = Heights {}
}`,
    newText: `    jump: Jump = Jump {}
    heights: Heights = Heights {}
    shown: bool = false
    hide_timer: u32 = 0
    last_scroll_ms: i64 = 0
}`,
  },
  {
    file: 'view.blood',
    name: 'View.scroll_info helper with live content height and auto-hide state',
    marker: 'pub fn View.scroll_info<Msg>',
    oldText: `pub fn View.scroll_metrics<Msg>(v: View<Msg>, path: str) -> (f32, f32, f32) {
    let i = v.scroll_at(Id.of(path))
    if i >= v.scrolls.len() { return (0.0, 0.0, 0.0) }
    (v.scrolls[i].y, v.scrolls[i].long, v.scrolls[i].height)
}`,
    newText: `pub fn View.scroll_metrics<Msg>(v: View<Msg>, path: str) -> (f32, f32, f32) {
    let i = v.scroll_at(Id.of(path))
    if i >= v.scrolls.len() { return (0.0, 0.0, 0.0) }
    let eff_long = if v.scrolls[i].count > 0 && v.scrolls[i].whole > 0.0 { v.scrolls[i].whole } else { v.scrolls[i].long }
    (v.scrolls[i].y, eff_long, v.scrolls[i].height)
}

pub fn View.scroll_info<Msg>(v: View<Msg>, path: str) -> (f32, f32, f32, bool) {
    let i = v.scroll_at(Id.of(path))
    if i >= v.scrolls.len() { return (0.0, 0.0, 0.0, false) }
    let eff_long = if v.scrolls[i].count > 0 && v.scrolls[i].whole > 0.0 { v.scrolls[i].whole } else { v.scrolls[i].long }
    (v.scrolls[i].y, eff_long, v.scrolls[i].height, v.scrolls[i].shown)
}`,
  },
  {
    file: 'controls.blood',
    name: 'View.scroll_with layout measurement for viewport and content',
    marker: 'v.set_bool(c, K_ON_LAYOUT, true)',
    oldText: `    let _ = v.open_scroll(key, s, o, false)
    defer v.close()
    let _ = v.open_content(inside, false)
    defer v.close()`,
    newText: `    let sc = v.open_scroll(key, s, o, false)
    v.needs |= N_LAYOUT
    v.set_bool(sc, K_ON_LAYOUT, true)
    defer v.close()
    let c = v.open_content(inside, false)
    v.set_bool(c, K_ON_LAYOUT, true)
    defer v.close()`,
  },
  {
    file: 'controls.blood',
    name: 'View.list_with viewport layout measurement',
    marker: 'v.set_bool(i, K_ON_LAYOUT, true)\n    v.tree.nodes[i.to_u64()].flags |= F_LIST',
    oldText: `    let i = v.open_scroll(key, s, o, false)
    v.tree.nodes[i.to_u64()].flags |= F_LIST`,
    newText: `    let i = v.open_scroll(key, s, o, false)
    v.needs |= N_LAYOUT
    v.set_bool(i, K_ON_LAYOUT, true)
    v.tree.nodes[i.to_u64()].flags |= F_LIST`,
  },
  {
    file: 'controls.blood',
    name: 'View.window hide scrollbar when list shrinks to non-scrollable',
    marker: ['v.scrolls[i].long = v.scrolls[i].whole', 'v.scrolls[i].y > list_max_y'],
    oldText: `        v.scrolls[i].whole = top + count.to_f32() * row + bottom
        if !v.scrolls[i].jump.on { v.scrolls[i].follow() }`,
    newText: `        v.scrolls[i].whole = top + count.to_f32() * row + bottom
        v.scrolls[i].long = v.scrolls[i].whole
        if v.scrolls[i].height > 0.0 {
            let list_max_y = if v.scrolls[i].whole > v.scrolls[i].height { v.scrolls[i].whole - v.scrolls[i].height } else { 0.0 }
            if v.scrolls[i].y > list_max_y { v.scrolls[i].y = list_max_y }
            if list_max_y <= 24.0 { v.scrolls[i].shown = false }
        }
        if !v.scrolls[i].jump.on { v.scrolls[i].follow() }`,
  },
  {
    file: 'controls.blood',
    name: 'View.window clamp y when list shrinks',
    marker: 'if v.scrolls[i].y > list_max_y',
    oldText: `        v.scrolls[i].long = v.scrolls[i].whole
        if v.scrolls[i].height > 0.0 && v.scrolls[i].whole <= v.scrolls[i].height + 24.0 {
            v.scrolls[i].shown = false
        }`,
    newText: `        v.scrolls[i].long = v.scrolls[i].whole
        if v.scrolls[i].height > 0.0 {
            let list_max_y = if v.scrolls[i].whole > v.scrolls[i].height { v.scrolls[i].whole - v.scrolls[i].height } else { 0.0 }
            if v.scrolls[i].y > list_max_y { v.scrolls[i].y = list_max_y }
            if list_max_y <= 24.0 { v.scrolls[i].shown = false }
        }`,
  },
  {
    file: 'feed.blood',
    name: 'Runtime.resized track both scroll viewport and content height',
    marker: 'let pi = r.view.scroll_at(r.view.tree.nodes[p.to_u64()].id)',
    oldText: `fn Runtime.resized<S: std.Storable, Msg: std.Clone + std.Storable>(mut r: Runtime<S, Msg>, e: Native) {
    let at = r.view.tree.find_slot(e.slot)
    if at == NONE || e.n[3] <= 0.0 { return }
    let i = r.view.scroll_at(r.view.tree.nodes[at.to_u64()].id)
    if i == r.view.scrolls.len() { return }
    let known = r.view.scrolls[i].heights.width
    if known != 0.0 && known != e.n[2] { r.again = true }
    r.view.scrolls[i].heights.width = e.n[2]
    r.view.scrolls[i].height = e.n[3]
    if r.again || r.view.scrolls[i].moved() { r.dirty = true }
}`,
    newText: `fn Runtime.resized<S: std.Storable, Msg: std.Clone + std.Storable>(mut r: Runtime<S, Msg>, e: Native) {
    let at = r.view.tree.find_slot(e.slot)
    if at == NONE || e.n[3] <= 0.0 { return }
    let i = r.view.scroll_at(r.view.tree.nodes[at.to_u64()].id)
    if i < r.view.scrolls.len() {
        let old_h = r.view.scrolls[i].height
        let known = r.view.scrolls[i].heights.width
        if known != 0.0 && known != e.n[2] { r.again = true }
        r.view.scrolls[i].heights.width = e.n[2]
        r.view.scrolls[i].width = e.n[2]
        r.view.scrolls[i].height = e.n[3]
        let eff_long = if r.view.scrolls[i].count > 0 && r.view.scrolls[i].whole > 0.0 { r.view.scrolls[i].whole } else { r.view.scrolls[i].long }
        if eff_long > 0.0 {
            let max_y = std.f32.max(eff_long - e.n[3], 0.0)
            if r.view.scrolls[i].y > max_y { r.view.scrolls[i].y = max_y }
            if max_y <= 24.0 { r.view.scrolls[i].shown = false }
        }
        if r.again || apart(old_h, e.n[3]) > 0.5 || r.view.scrolls[i].moved() { r.dirty = true }
        return
    }
    let p = r.view.tree.nodes[at.to_u64()].parent
    if p == NONE { return }
    let pi = r.view.scroll_at(r.view.tree.nodes[p.to_u64()].id)
    if pi == r.view.scrolls.len() || r.view.scrolls[pi].count > 0 { return }
    let old_l = r.view.scrolls[pi].long
    r.view.scrolls[pi].long = e.n[3]
    if r.view.scrolls[pi].height > 0.0 {
        let max_y = std.f32.max(e.n[3] - r.view.scrolls[pi].height, 0.0)
        if r.view.scrolls[pi].y > max_y { r.view.scrolls[pi].y = max_y }
        if max_y <= 24.0 { r.view.scrolls[pi].shown = false }
    }
    if apart(old_l, e.n[3]) > 0.5 { r.dirty = true }
}`,
  },
  {
    file: 'runtime.blood',
    name: 'Runtime.timer auto-hide scrollbar after idle',
    marker: 'if r.view.scrolls[i].hide_timer == token',
    oldText: `    for i in 0..r.timers.len() {`,
    newText: `    for i in 0..r.view.scrolls.len() {
        if r.view.scrolls[i].hide_timer == token {
            r.view.scrolls[i].hide_timer = 0
            if r.grab.live {
                r.view.scrolls[i].last_scroll_ms = r.now
                r.view.scrolls[i].hide_timer = r.set_timer(850.0)
                return
            }
            let elapsed = r.now - r.view.scrolls[i].last_scroll_ms
            if elapsed < 1050 {
                let rem = std.f32.max((1100 - elapsed).to_f32(), 120.0)
                r.view.scrolls[i].hide_timer = r.set_timer(rem)
                return
            }
            if r.view.scrolls[i].shown {
                r.view.scrolls[i].shown = false
                r.dirty = true
            }
            return
        }
    }
    for i in 0..r.timers.len() {`,
  },
  {
    file: 'runtime.blood',
    name: 'Runtime.scrolled and dragged wake auto-hide scrollbar',
    marker: 'priv fn Runtime.wake_scroll_bar<',
    oldText: `priv fn Runtime.scrolled<S: std.Storable, Msg: std.Clone + std.Storable>(mut r: Runtime<S, Msg>, e: Native) {
    let at = r.view.tree.find_slot(e.slot)
    if at == NONE { return }
    let id = r.view.tree.nodes[at.to_u64()].id
    for i in 0..r.view.scrolls.len() {
        if r.view.scrolls[i].id == id {
            r.view.scrolls[i].x = e.n[0]
            r.view.scrolls[i].y = e.n[1] + r.view.scrolls[i].late(e.n[4], e.n[5] - e.n[2])
            if e.n[3] > 0.0 {
                r.view.scrolls[i].width = e.n[2]
                r.view.scrolls[i].height = e.n[3]
            }
            if e.n[4] != UNSET { r.view.scrolls[i].long = e.n[4] }
            let over = e.n[1] < 0.0
            if r.view.scrolls[i].page && over != r.view.scrolls[i].over { r.dirty = true }
            r.view.scrolls[i].over = over
            if r.view.scrolls[i].moved() || r.view.scrolls[i].count == 0 { r.dirty = true }
            return
        }
    }
}

priv fn Runtime.dragged<S: std.Storable, Msg: std.Clone + std.Storable>(mut r: Runtime<S, Msg>, slot: u32) {
    let at = r.view.tree.find_slot(slot)
    if at == NONE { return }
    let i = r.view.scroll_at(r.view.tree.nodes[at.to_u64()].id)
    if i == r.view.scrolls.len() || !r.view.scrolls[i].jump.on { return }
    r.view.scrolls[i].jump.on = false
    r.dirty = true
}`,
    newText: `priv fn Runtime.wake_scroll_bar<S: std.Storable, Msg: std.Clone + std.Storable>(mut r: Runtime<S, Msg>, i: u64) {
    let eff_long = if r.view.scrolls[i].count > 0 && r.view.scrolls[i].whole > 0.0 { r.view.scrolls[i].whole } else { r.view.scrolls[i].long }
    let vh = r.view.scrolls[i].height
    if eff_long <= 0.0 || vh <= 0.0 || eff_long - vh <= 24.0 {
        if r.view.scrolls[i].shown {
            r.view.scrolls[i].shown = false
            r.dirty = true
        }
        return
    }
    r.view.scrolls[i].last_scroll_ms = r.now
    if !r.view.scrolls[i].shown {
        r.view.scrolls[i].shown = true
        r.dirty = true
    }
    if r.view.scrolls[i].hide_timer == 0 {
        r.view.scrolls[i].hide_timer = r.set_timer(1100.0)
    }
}

priv fn Runtime.scrolled<S: std.Storable, Msg: std.Clone + std.Storable>(mut r: Runtime<S, Msg>, e: Native) {
    let at = r.view.tree.find_slot(e.slot)
    if at == NONE { return }
    let id = r.view.tree.nodes[at.to_u64()].id
    for i in 0..r.view.scrolls.len() {
        if r.view.scrolls[i].id == id {
            let old_y = r.view.scrolls[i].y
            r.view.scrolls[i].x = e.n[0]
            r.view.scrolls[i].y = e.n[1] + r.view.scrolls[i].late(e.n[4], e.n[5] - e.n[2])
            if e.n[3] > 0.0 {
                r.view.scrolls[i].width = e.n[2]
                r.view.scrolls[i].height = e.n[3]
            }
            if e.n[4] != UNSET { r.view.scrolls[i].long = e.n[4] }
            let over = e.n[1] < 0.0
            if r.view.scrolls[i].page && over != r.view.scrolls[i].over { r.dirty = true }
            r.view.scrolls[i].over = over
            let y_moved = apart(old_y, r.view.scrolls[i].y) > 0.5
            if y_moved {
                r.wake_scroll_bar(i)
                r.dirty = true
            } else if r.view.scrolls[i].moved() {
                r.dirty = true
            }
            return
        }
    }
}

priv fn Runtime.dragged<S: std.Storable, Msg: std.Clone + std.Storable>(mut r: Runtime<S, Msg>, slot: u32) {
    let at = r.view.tree.find_slot(slot)
    if at == NONE { return }
    let i = r.view.scroll_at(r.view.tree.nodes[at.to_u64()].id)
    if i == r.view.scrolls.len() { return }
    r.wake_scroll_bar(i)
    if !r.view.scrolls[i].jump.on { return }
    r.view.scrolls[i].jump.on = false
    r.dirty = true
}`,
  },
  {
    file: 'testing.blood',
    name: 'Test.layout and Test.scroll_begin_drag helpers',
    marker: 'pub fn Test.layout<',
    oldText: `pub fn Test.scroll_in<S: std.Storable, Msg: std.Clone + std.Storable>(mut t: Test<S, Msg>, path: str, y: f32, long: f32) {`,
    newText: `pub fn Test.layout<S: std.Storable, Msg: std.Clone + std.Storable>(mut t: Test<S, Msg>, path: str, width: f32, height: f32) {
    let slot = t.slot(path)
    assert slot != NONE
    t.numbers(slot, E_LAYOUT, [0.0, 0.0, width, height])
}

pub fn Test.scroll_begin_drag<S: std.Storable, Msg: std.Clone + std.Storable>(mut t: Test<S, Msg>, path: str) {
    t.event(path, E_SCROLL_BEGIN_DRAG)
}

pub fn Test.scroll_in<S: std.Storable, Msg: std.Clone + std.Storable>(mut t: Test<S, Msg>, path: str, y: f32, long: f32) {`,
  },
]

let patchedCount = 0
for (const root of ROOTS) {
  for (const patch of PATCHES) {
    const filePath = path.join(root, patch.file)
    if (!fs.existsSync(filePath)) continue
    const content = fs.readFileSync(filePath, 'utf8')
    const markers = Array.isArray(patch.marker) ? patch.marker : [patch.marker]
    if (markers.some((m) => content.includes(m))) continue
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
