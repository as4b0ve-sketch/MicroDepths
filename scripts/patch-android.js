// Run after "npx cap add android": adds the icon, updater, permission, version and signing.
const fs = require('fs');
const repo = process.env.GITHUB_REPOSITORY, version = process.env.VERSION, code = process.env.BUILD_NUMBER;
if (!repo || !version || !code) throw new Error('GITHUB_REPOSITORY, VERSION and BUILD_NUMBER are required');

function edit(file, find, replace) {
  const text = fs.readFileSync(file, 'utf8');
  if (!find.test(text)) throw new Error(`Could not patch ${file}: ${find}`);
  fs.writeFileSync(file, text.replace(find, replace));
}
const main = 'android/app/src/main';
fs.cpSync('android-patch/res', `${main}/res`, { recursive: true });
fs.writeFileSync(`${main}/java/com/microdepths/app/MainActivity.java`,
  fs.readFileSync('android-patch/MainActivity.java', 'utf8').replace('__REPO__', repo));
edit(`${main}/AndroidManifest.xml`, /<\/manifest>/, '    <uses-permission android:name="android.permission.REQUEST_INSTALL_PACKAGES" />\n</manifest>');
if (!fs.readFileSync(`${main}/res/xml/file_paths.xml`, 'utf8').includes('cache-path'))
  edit(`${main}/res/xml/file_paths.xml`, /<\/paths>/, '    <cache-path name="updates" path="." />\n</paths>');

const gradle = 'android/app/build.gradle';
edit(gradle, /versionCode \d+/, `versionCode ${code}`);
edit(gradle, /versionName "[^"]*"/, `versionName "${version}"`);
fs.appendFileSync(gradle, `
android {
    signingConfigs {
        release {
            storeFile file(System.getenv("KEYSTORE_FILE"))
            storeType "pkcs12"
            storePassword System.getenv("KEYSTORE_PASSWORD")
            keyAlias "microdepths"
            keyPassword System.getenv("KEYSTORE_PASSWORD")
        }
    }
    buildTypes { release { signingConfig signingConfigs.release } }
}
`);
console.log(`Android project patched for ${repo} ${version}`);
