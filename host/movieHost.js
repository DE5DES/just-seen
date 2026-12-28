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

const GITHUB_REPO = 'DE5DES/just-seen'
const RELEASES_LATEST_WEB = `https://github.com/${GITHUB_REPO}/releases/latest`
const RELEASES_LATEST_API = `https://api.github.com/repos/${GITHUB_REPO}/releases/latest`

function parseCalVerToCode(versionName) {
  const m = String(versionName || '').trim().match(/^v?(\d{4})\.(\d{2})\.(\d{2})-(\d{2})(\d{2})Z$/i)
  if (!m) return 0
  const utcMs = Date.UTC(Number(m[1]), Number(m[2]) - 1, Number(m[3]), Number(m[4]), Number(m[5]))
  return Math.floor(utcMs / 60000)
}

function buildFromTag(rawTag) {
  const tag = String(rawTag || '').trim()
  const versionName = tag.replace(/^v/i, '')
  const versionCode = parseCalVerToCode(versionName)
  if (!tag || !versionName || !Number.isInteger(versionCode) || versionCode <= 0) return null
  return {
    versionCode,
    versionName,
    notes: '',
    releaseUrl: `https://github.com/${GITHUB_REPO}/releases/tag/${tag}`,
    apkUrl: `https://github.com/${GITHUB_REPO}/releases/download/${tag}/JustSeen-${versionName}-arm64-v8a.apk`,
  }
}

function normalizeGitHubRelease(data) {
  if (!data || typeof data !== 'object') return null
  const rawTag = typeof data.tag_name === 'string' ? data.tag_name.trim() : ''
  const base = buildFromTag(rawTag)
  if (!base) return null
  const assets = Array.isArray(data.assets) ? data.assets : []
  const apkAsset = assets.find(
    (a) => a && typeof a.name === 'string' && /arm64-v8a\.apk$/i.test(a.name) && typeof a.browser_download_url === 'string'
  )
  const releaseUrl = typeof data.html_url === 'string' ? data.html_url.trim() : ''
  const apkUrl = apkAsset ? apkAsset.browser_download_url.trim() : ''
  const notes = typeof data.body === 'string' ? data.body.trim().slice(0, 600) : ''
  return {
    versionCode: base.versionCode,
    versionName: base.versionName,
    notes,
    releaseUrl: releaseUrl || base.releaseUrl,
    apkUrl: apkUrl || base.apkUrl,
  }
}

async function fetchWithTimeout(url, opts, timeoutMs) {
  const controller = typeof AbortController === 'function' ? new AbortController() : null
  const timer = controller ? setTimeout(() => controller.abort(), timeoutMs) : null
  try {
    const reqOpts = controller ? { ...opts, signal: controller.signal } : opts
    return await fetch(url, reqOpts)
  } finally {
    if (timer) clearTimeout(timer)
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
      const noCacheHeaders = isManual ? { 'Cache-Control': 'no-cache' } : {}

      // 1. Primary: HEAD /releases/latest (follows 302 redirect to /releases/tag/<tag>, zero API rate limit).
      let resolved = null
      try {
        const res = await fetchWithTimeout(
          RELEASES_LATEST_WEB,
          { method: 'HEAD', redirect: 'follow', headers: noCacheHeaders },
          4000
        )
        const finalUrl = res && typeof res.url === 'string' ? res.url : ''
        const m = finalUrl.match(/\/releases\/tag\/([^/?#]+)/i)
        if (m && m[1]) {
          resolved = buildFromTag(decodeURIComponent(m[1]))
        }
      } catch {
        // Fall through to GitHub API fallback
      }

      // 2. Enrich notes & exact asset URL via GitHub Releases API (or act as fallback if HEAD was blocked).
      try {
        const apiUrl = isManual ? `${RELEASES_LATEST_API}?t=${Date.now()}` : RELEASES_LATEST_API
        const res = await fetchWithTimeout(
          apiUrl,
          {
            headers: {
              Accept: 'application/vnd.github+json',
              'User-Agent': 'JustSeen',
              ...noCacheHeaders,
            },
          },
          resolved ? 2500 : 4000
        )
        if (res && res.ok) {
          const data = await res.json()
          const parsed = normalizeGitHubRelease(data)
          if (parsed && (!resolved || parsed.versionCode >= resolved.versionCode)) {
            resolved = parsed
          }
        }
      } catch {
        // Silently keep HEAD-resolved result if API is rate-limited or unreachable
      }

      return resolved ? JSON.stringify(resolved) : ''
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
