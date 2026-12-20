"""Builds the folder "submission" from the project: a clean copy of the source, the signed APK and the professor's README.
   python scripts/make-submission.py
Screenshots and video already in submission/ are kept. Only files on the lists below are copied. Stops if a secret is found."""
import re, shutil, sys
from pathlib import Path

ROOT = Path(__file__).resolve().parents[1]
OUT = ROOT / 'submission'
SOURCE = OUT / 'source'
COPY = ['START-GATHER.cmd', 'STOP-GATHER.cmd', 'OPEN-ANDROID-STUDIO.cmd', 'README.md', '.gitignore',
        'android/app/src', 'android/app/build.gradle', 'android/build.gradle', 'android/settings.gradle', 'android/gradle.properties',
        'android/gradle', 'android/gradlew', 'android/gradlew.bat',
        'backend/public', 'backend/src', 'backend/tests', 'backend/config.example.php',
        'database/schema.sql', 'database/seed.php', 'database/migrations',
        'scripts/apache-gather.conf', 'scripts/setup-database.ps1', 'scripts/start-everything.ps1', 'scripts/start-gather.ps1',
        'scripts/stop-gather.ps1', 'scripts/test-all.ps1',
        'docs/START-HERE.md', 'docs/TECHNICAL.md', 'docs/DATABASE.md', 'docs/API.md', 'docs/DEMO.md', 'docs/RUBRIC.md', 'docs/licenses']
TEXT = {'.java', '.xml', '.php', '.sql', '.ps1', '.cmd', '.conf', '.md', '.gradle', '.properties', '.py', '.txt', '.bat', ''}

if SOURCE.exists():
    shutil.rmtree(SOURCE)  # always a copy made by this script
for name in COPY:
    a, b = ROOT / name, SOURCE / name
    if not a.exists():
        sys.exit(f'Missing: {name}')
    b.parent.mkdir(parents=True, exist_ok=True)
    shutil.copytree(a, b) if a.is_dir() else shutil.copy2(a, b)
(SOURCE / 'backend/storage/images').mkdir(parents=True)
(SOURCE / 'backend/storage/images/.gitkeep').write_text('')

# The personal working documents stay out of the copy, and so do the links to them.
readme = SOURCE / 'README.md'
text = readme.read_text(encoding='utf-8')
text = re.sub(r'- \[Progress\].*\n', '- [Rubric checklist](docs/RUBRIC.md)\n', text)
text = re.sub(r'- Submission: .*\n', '', text)
text = re.sub(r'- \[Professor demo\].*\n(- .*\n)*', '- [Demonstration](docs/DEMO.md)\n', text)
readme.write_text(text, encoding='utf-8', newline='\n')
shutil.copy2(ROOT / 'docs/SUBMISSION-README.md', OUT / 'README.md')
apk = ROOT / 'android/app/build/outputs/apk/release/app-release.apk'
if not apk.exists():
    sys.exit('Build the APK first: android\\gradlew.bat assembleRelease')
shutil.copy2(apk, OUT / 'GATHER-1.0.apk')

# ---- Checks ----
problems = []
secrets = []
config = ROOT / 'backend/config.local.php'
if config.exists():
    secrets += re.findall(r"'db_password' => '([^']+)'", config.read_text(encoding='utf-8'))
key = ROOT / 'android/keystore/keystore.properties'
if key.exists():
    secrets += re.findall(r'password=(\S+)', key.read_text(encoding='utf-8'))
for f in OUT.rglob('*'):
    if not f.is_file():
        continue
    name = f.relative_to(OUT).as_posix()
    if re.search(r'config\.local|keystore|\.jks$|local\.properties|/build/|/\.gradle/|/\.idea/|backups|/logs/|\.env', '/' + name):
        problems.append(f'forbidden file: {name}')
    data = f.read_bytes()
    if any(s.encode() in data for s in secrets):
        problems.append(f'secret inside: {name}')
    if b'PRIVATE KEY-----' in data:
        problems.append(f'private key inside: {name}')
    if f.suffix in TEXT:
        t = data.decode('utf-8', 'replace')
        if re.search(r'Users[\\/](?!<you>|\$)\w+', t):
            problems.append(f'personal path inside: {name}')
        if f.suffix == '.md':
            for link in re.findall(r'\]\((?!http|#)([^)#]+)', t):
                if not (f.parent / link).exists():
                    problems.append(f'broken link in {name}: {link}')
files = [f for f in OUT.rglob('*') if f.is_file()]
print(f'{len(files)} files, {sum(f.stat().st_size for f in files) / 1e6:.1f} MB. Compared with {len(secrets)} known secrets.')
print('\n'.join(problems) if problems else 'No secret, no temporary file, no broken link.')
sys.exit(1 if problems else 0)
