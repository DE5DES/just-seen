import { BackHandler, NativeModules } from 'react-native'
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
  })
}
