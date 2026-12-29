const fs = require('fs')
const path = require('path')
const {
  withAndroidManifest,
  withAppBuildGradle,
  withDangerousMod,
  withGradleProperties,
  withMainApplication,
} = require('expo/config-plugins')

function setProperty(properties, key, value) {
  const found = properties.find((item) => item.type === 'property' && item.key === key)
  if (found) found.value = value
  else properties.push({ type: 'property', key, value })
}

const RELEASE_SIGNING_BLOCK = `
    signingConfigs {
        debug {
            storeFile file('debug.keystore')
            storePassword 'android'
            keyAlias 'androiddebugkey'
            keyPassword 'android'
        }
        release {
            def ksPropsFile = rootProject.file('keystore.properties')
            def ksProps = new Properties()
            if (ksPropsFile.exists()) {
                ksPropsFile.withReader('UTF-8') { ksProps.load(it) }
            }
            def storePath = System.getenv('JUST_SEEN_KEYSTORE_PATH') ?: ksProps.getProperty('storeFile')
            if (storePath) {
                storeFile file(storePath)
                storePassword System.getenv('JUST_SEEN_KEYSTORE_PASSWORD') ?: ksProps.getProperty('storePassword')
                keyAlias System.getenv('JUST_SEEN_KEY_ALIAS') ?: ksProps.getProperty('keyAlias')
                keyPassword System.getenv('JUST_SEEN_KEY_PASSWORD') ?: ksProps.getProperty('keyPassword')
            }
        }
    }`

const PROGUARD_KEEP = `
# Keep Just Seen native report exporter bridge methods for R8
-keep class com.de5des.justseen.ReportExporterModule { *; }
-keep class com.de5des.justseen.ReportExporterPackage { *; }
`

function withJustSeenAndroid(config) {
  const androidPackage = config.android?.package || 'com.de5des.justseen'
  const pkgRelDir = path.join(...androidPackage.split('.'))

  // 1. Copy ReportExporter Kotlin sources + keep ProGuard rules
  config = withDangerousMod(config, [
    'android',
    async (modConfig) => {
      const projectRoot = modConfig.modRequest.projectRoot
      const platformRoot = modConfig.modRequest.platformProjectRoot
      const srcDir = path.join(projectRoot, 'native', 'android')
      const dstDir = path.join(platformRoot, 'app', 'src', 'main', 'java', pkgRelDir)
      fs.mkdirSync(dstDir, { recursive: true })

      for (const fileName of ['ReportExporterModule.kt', 'ReportExporterPackage.kt']) {
        const raw = fs.readFileSync(path.join(srcDir, fileName), 'utf8')
        const patched = raw.replace(/^package\s+[\w.]+/m, `package ${androidPackage}`)
        fs.writeFileSync(path.join(dstDir, fileName), patched, 'utf8')
      }

      const wmSrc = path.join(projectRoot, 'assets', 'wordmark-d1.png')
      if (fs.existsSync(wmSrc)) {
        const androidAssetsDir = path.join(platformRoot, 'app', 'src', 'main', 'assets')
        fs.mkdirSync(androidAssetsDir, { recursive: true })
        fs.copyFileSync(wmSrc, path.join(androidAssetsDir, 'wordmark-d1.png'))
      }

      const proguardPath = path.join(platformRoot, 'app', 'proguard-rules.pro')
      if (fs.existsSync(proguardPath)) {
        const cur = fs.readFileSync(proguardPath, 'utf8')
        if (!cur.includes('ReportExporterModule')) {
          fs.writeFileSync(proguardPath, `${cur.trimEnd()}\n${PROGUARD_KEEP}`, 'utf8')
        }
      }
      return modConfig
    },
  ])

  // 2. Register ReportExporterPackage in MainApplication.kt
  config = withMainApplication(config, (modConfig) => {
    const src = modConfig.modResults.contents
    if (!src.includes('ReportExporterPackage()')) {
      modConfig.modResults.contents = src.replace(
        /PackageList\(this\)\.packages\.apply\s*\{/,
        'PackageList(this).packages.apply {\n              add(ReportExporterPackage())'
      )
    }
    return modConfig
  })

  // 3. Remove unnecessary SYSTEM_ALERT_WINDOW permission from main AndroidManifest
  config = withAndroidManifest(config, (modConfig) => {
    const perms = modConfig.modResults.manifest['uses-permission'] || []
    modConfig.modResults.manifest['uses-permission'] = perms.filter(
      (item) => item?.$?.['android:name'] !== 'android.permission.SYSTEM_ALERT_WINDOW'
    )
    return modConfig
  })

  // 4. Enable R8 minification & resource shrinking for release builds
  config = withGradleProperties(config, (modConfig) => {
    setProperty(modConfig.modResults, 'android.enableMinifyInReleaseBuilds', 'true')
    setProperty(modConfig.modResults, 'android.enableShrinkResourcesInReleaseBuilds', 'true')
    return modConfig
  })

  // 5. Configure optional release signing (falls back to debug only when no release keystore is configured)
  config = withAppBuildGradle(config, (modConfig) => {
    let contents = modConfig.modResults.contents
    if (!contents.includes('JUST_SEEN_KEYSTORE_PATH')) {
      contents = contents.replace(
        /\s*signingConfigs\s*\{\s*debug\s*\{[\s\S]*?\}\s*\}/,
        RELEASE_SIGNING_BLOCK
      )
      contents = contents.replace(
        /(buildTypes\s*\{[\s\S]*?release\s*\{[\s\S]*?)signingConfig\s+signingConfigs\.debug/,
        '$1signingConfig (signingConfigs.release.storeFile != null ? signingConfigs.release : signingConfigs.debug)'
      )
    }
    modConfig.modResults.contents = contents
    return modConfig
  })

  // 6. Ensure Gradle always re-bundles JS when any .blood source changes so native.hash === source.hash
  config = withAppBuildGradle(config, (modConfig) => {
    let contents = modConfig.modResults.contents
    if (!contents.includes('bloodSourceInputs')) {
      contents = `${contents.trimEnd()}

// Track Blood source files so createBundleReleaseJsAndAssets never serves a stale source.hash
tasks.matching { it.name == 'createBundleReleaseJsAndAssets' }.configureEach { task ->
    def bloodSourceInputs = fileTree(dir: file('../../src'), includes: ['**/*.blood'])
    def nativeBloodInputs = fileTree(dir: file('../../node_modules/blood-native/blood'), includes: ['**/*.blood'])
    task.inputs.files(bloodSourceInputs, nativeBloodInputs)
}
`
      modConfig.modResults.contents = contents
    }
    return modConfig
  })

  return config
}

module.exports = withJustSeenAndroid
