import { BackHandler, Linking, NativeModules } from 'react-native'
import { Directory, File, Paths } from 'expo-file-system'
import * as DocumentPicker from 'expo-document-picker'
import * as Sharing from 'expo-sharing'

function ensurePostersDir() {
  const dir = new Directory(Paths.document, 'posters')
  if (!dir.exists) {
    dir.create()
  }
  return dir
}

function parseCalVerToCode(versionName) {
  const m = String(versionName || '').trim().match(/^v?(\d{4})\.(\d{2})\.(\d{2})-(\d{2})(\d{2})Z$/i)
  if (!m) return 0
  const utcMs = Date.UTC(Number(m[1]), Number(m[2]) - 1, Number(m[3]), Number(m[4]), Number(m[5]))
  return Math.floor(utcMs / 60000)
}

function normalizeGitHubRelease(data) {
  if (!data || typeof data !== 'object') return null
  const rawTag = typeof data.tag_name === 'string' ? data.tag_name.trim() : ''
  const versionName = rawTag.replace(/^v/i, '')
  const versionCode = parseCalVerToCode(versionName)
  if (!versionName || !Number.isInteger(versionCode) || versionCode <= 0) return null
  const assets = Array.isArray(data.assets) ? data.assets : []
  const apkAsset = assets.find(
    (a) => a && typeof a.name === 'string' && /arm64-v8a\.apk$/i.test(a.name) && typeof a.browser_download_url === 'string'
  )
  const releaseUrl = typeof data.html_url === 'string' ? data.html_url.trim() : ''
  const apkUrl = apkAsset ? apkAsset.browser_download_url.trim() : ''
  const notes = typeof data.body === 'string' ? data.body.trim().slice(0, 600) : ''
  return {
    versionCode,
    versionName,
    notes,
    releaseUrl: releaseUrl || 'https://github.com/DE5DES/just-seen/releases/latest',
    apkUrl,
  }
}

export function registerMovieHost(services) {
  services.add('movieHost', {
    addListener(event, run) {
      if (event === 'hardwareBack') {
        const sub = BackHandler.addEventListener('hardwareBackPress', () => {
          run('back')
          return true
        })
        return { remove: () => sub.remove() }
      }
      return { remove: () => {} }
    },

    async exportReportImage(payloadJson) {
      const mod = NativeModules.ReportExporter
      if (!mod || typeof mod.exportReportImage !== 'function') {
        throw new Error('ReportExporter 原生模块未就绪')
      }
      return await mod.exportReportImage(payloadJson)
    },

    async cachePoster(url, tmdbId) {
      if (!url || !tmdbId) return ''
      const dir = ensurePostersDir()
      const safeId = String(tmdbId).replace(/[^0-9a-zA-Z_-]/g, '')
      // Name the file after the poster itself so a re-picked poster never reuses a stale image.
      const base = String(url).split('/').pop().replace(/\.[a-z]+$/i, '').replace(/[^0-9a-zA-Z_-]/g, '')
      const dest = new File(dir, `poster_${safeId}_${base}.jpg`)
      if (dest.exists && dest.size > 0) {
        return dest.uri
      }
      const downloaded = await File.downloadFileAsync(url, dest, { idempotent: true })
      return downloaded.uri
    },

    async exportBackup(jsonText, filename) {
      const name = filename || 'just-seen-backup.json'
      const cacheFile = new File(Paths.cache, name)
      cacheFile.writeSync(jsonText)
      const docCopy = new File(Paths.document, 'just-seen-latest-backup.json')
      docCopy.writeSync(jsonText)
      const canShare = await Sharing.isAvailableAsync()
      if (canShare) {
        await Sharing.shareAsync(cacheFile.uri, {
          mimeType: 'application/json',
          dialogTitle: '导出观影记录备份 (JSON)',
          UTI: 'public.json',
        })
      }
      return cacheFile.uri
    },

    async importBackup() {
      const picked = await DocumentPicker.getDocumentAsync({
        type: ['application/json', 'text/plain', '*/*'],
        copyToCacheDirectory: true,
        multiple: false,
      })
      if (picked.canceled || !picked.assets || picked.assets.length === 0) {
        return ''
      }
      const uri = picked.assets[0].uri
      const file = new File(uri)
      return file.textSync()
    },

    async checkAppUpdate(manual) {
      const isManual = manual === true || manual === '1' || manual === 'true'
      const sources = [
        { type: 'json', url: 'https://de5des.github.io/just-seen/latest.json' },
        { type: 'json', url: 'https://cdn.jsdelivr.net/gh/DE5DES/just-seen@gh-pages/latest.json' },
        { type: 'github', url: 'https://api.github.com/repos/DE5DES/just-seen/releases/latest' },
      ]

      for (const src of sources) {
        const url = isManual ? `${src.url}?t=${Date.now()}` : src.url
        const controller = typeof AbortController === 'function' ? new AbortController() : null
        const timer = controller ? setTimeout(() => controller.abort(), 5000) : null
        try {
          const headers = {}
          if (isManual) headers['Cache-Control'] = 'no-cache'
          if (src.type === 'github') {
            headers['Accept'] = 'application/vnd.github+json'
            headers['User-Agent'] = 'JustSeen'
          }
          const opts = { headers }
          if (controller) opts.signal = controller.signal
          const res = await fetch(url, opts)
          if (!res || !res.ok) continue
          const data = await res.json()
          if (src.type === 'github') {
            const parsed = normalizeGitHubRelease(data)
            if (!parsed) continue
            return JSON.stringify(parsed)
          }
          if (!data || typeof data !== 'object') continue
          const code = Number(data.versionCode)
          const name = typeof data.versionName === 'string' ? data.versionName.trim() : ''
          if (!Number.isInteger(code) || code <= 0 || !name) continue
          return JSON.stringify({
            versionCode: code,
            versionName: name,
            notes: typeof data.notes === 'string' ? data.notes : '',
            releaseUrl: typeof data.releaseUrl === 'string' ? data.releaseUrl.trim() : '',
            apkUrl: typeof data.apkUrl === 'string' ? data.apkUrl.trim() : '',
          })
        } catch {
          // Silently fall back to next source
        } finally {
          if (timer) clearTimeout(timer)
        }
      }
      return ''
    },

    async openExternalUrl(url) {
      if (typeof url !== 'string') return ''
      const trimmed = url.trim()
      if (!/^https?:\/\//i.test(trimmed)) return ''
      try {
        await Linking.openURL(trimmed)
      } catch {
        return ''
      }
      return 'ok'
    },
  })
}
