#!/usr/bin/env python3
"""Build with an official Android SDK and JDK 17+, without third-party libraries."""
import argparse
import hashlib
import os
from pathlib import Path
import shutil
import subprocess
import sys
import zipfile

ROOT = Path(__file__).resolve().parent


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('--test', action='store_true', help='Run URL policy tests; no Android SDK required')
    parser.add_argument('--debug', action='store_true', help='Sign a test APK with a locally generated development key')
    args = parser.parse_args()
    java_home = os.environ.get('JAVA_HOME')
    if not java_home:
        parser.error('Set JAVA_HOME to a JDK 17 or newer')
    jdk = Path(java_home)
    suffix = '.exe' if os.name == 'nt' else ''
    env = dict(os.environ, PATH=str(jdk / 'bin') + os.pathsep + os.environ.get('PATH', ''))

    def run(*command):
        subprocess.run([str(x) for x in command], cwd=ROOT, env=env, check=True)

    if args.test:
        target = ROOT / 'build/tests'
        target.mkdir(parents=True, exist_ok=True)
        run(jdk / ('bin/javac' + suffix), '-encoding', 'UTF-8', '-d', target,
            ROOT / 'src/org/example/kumaviewer/ServerAddress.java', ROOT / 'tests/ServerAddressTest.java')
        run(jdk / ('bin/java' + suffix), '-cp', target, 'org.example.kumaviewer.ServerAddressTest')
        return

    sdk_location = os.environ.get('ANDROID_SDK_ROOT') or os.environ.get('ANDROID_HOME')
    if not sdk_location:
        parser.error('Set ANDROID_SDK_ROOT to your Android SDK directory')
    sdk = Path(sdk_location)
    tools = sdk / 'build-tools/36.1.0'
    android = sdk / 'platforms/android-36/android.jar'

    def tool(name):
        ending = ('.bat' if name in ('d8', 'apksigner') else '.exe') if os.name == 'nt' else ''
        return tools / (name + ending)

    for required in [android, tool('aapt2'), tool('d8'), tool('zipalign')]:
        if not required.exists():
            parser.error('Install platforms;android-36 and build-tools;36.1.0 using sdkmanager')
    out, dist = ROOT / 'build/app', ROOT / 'dist'
    if out.exists():
        shutil.rmtree(out)
    for folder in [out / 'generated', out / 'classes', out / 'dex', dist]:
        folder.mkdir(parents=True, exist_ok=True)
    run(tool('aapt2'), 'compile', '--dir', ROOT / 'res', '-o', out / 'resources.zip')
    run(tool('aapt2'), 'link', '-o', out / 'unsigned.apk', '--manifest', ROOT / 'AndroidManifest.xml',
        '-I', android, '--java', out / 'generated', out / 'resources.zip')
    sources = sorted((ROOT / 'src').rglob('*.java')) + sorted((out / 'generated').rglob('*.java'))
    run(jdk / ('bin/javac' + suffix), '-encoding', 'UTF-8', '-source', '8', '-target', '8',
        '-bootclasspath', str(android) + os.pathsep + str(tools / 'core-lambda-stubs.jar'),
        '-d', out / 'classes', *sources)
    run(tool('d8'), '--lib', android, '--min-api', '26', '--output', out / 'dex',
        *sorted((out / 'classes').rglob('*.class')))
    with zipfile.ZipFile(out / 'unsigned.apk', 'a', zipfile.ZIP_DEFLATED) as archive:
        for path in (out / 'dex').glob('*.dex'):
            archive.write(path, path.name)
    apk = dist / 'Kuma-Viewer-unsigned.apk'
    run(tool('zipalign'), '-f', '4', out / 'unsigned.apk', apk)
    if args.debug:
        signing = ROOT / '.signing'
        signing.mkdir(mode=0o700, exist_ok=True)
        key = signing / 'development.jks'
        if not key.exists():
            # Public development-key password, never a deployment credential.
            run(jdk / ('bin/keytool' + suffix), '-genkeypair', '-keystore', key, '-storepass', 'android',
                '-keypass', 'android', '-alias', 'development', '-keyalg', 'RSA', '-keysize', '2048',
                '-validity', '10000', '-dname', 'CN=Kuma Viewer Development', '-storetype', 'JKS')
            key.chmod(0o600)
        signed = dist / 'Kuma-Viewer-debug.apk'
        run(tool('apksigner'), 'sign', '--ks', key, '--ks-key-alias', 'development',
            '--ks-pass', 'pass:android', '--key-pass', 'pass:android', '--out', signed, apk)
        run(tool('apksigner'), 'verify', '--verbose', signed)
        apk = signed
    run(tool('aapt2'), 'dump', 'badging', apk)
    (dist / (apk.name + '.sha256')).write_text(hashlib.sha256(apk.read_bytes()).hexdigest() + '  ' + apk.name + '\n')
    print('Built:', apk)


if __name__ == '__main__':
    main()
