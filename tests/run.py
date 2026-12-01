"""Check material arithmetic and persistence using the cached target game libraries."""
import json
import os
from pathlib import Path
import subprocess
import tempfile

project = Path(__file__).resolve().parents[1]
gradle = Path(os.environ.get('GRADLE_USER_HOME', Path.home() / '.gradle'))
artifacts = gradle / 'caches/neoformruntime/artifacts'
manifest = json.loads((artifacts / 'minecraft_26.3_version_manifest.json').read_text())
libraries = []
for library in manifest['libraries']:
    artifact = library.get('downloads', {}).get('artifact')
    if artifact is None:
        continue
    group, name, version, *_ = library['name'].split(':')
    directory = gradle / 'caches/modules-2/files-2.1' / group / name / version
    libraries.extend(directory.rglob(Path(artifact['path']).name))
javac = next((gradle / 'jdks').glob('eclipse_adoptium-25-*/**/bin/javac'))
with tempfile.TemporaryDirectory(prefix='masterforge-check-') as output:
    classpath = os.pathsep.join(map(str, [output, project / 'build/classes/java/main', artifacts / 'minecraft_26.3_client.jar', *libraries]))
    for command in [
        [javac, '-cp', classpath, '-d', output, project / 'tests/MaterialCheck.java', project / 'tests/RecipeCodecCheck.java'],
        [javac.with_name('java'), '-cp', classpath, 'MaterialCheck'],
        [javac.with_name('java'), '-cp', classpath, 'RecipeCodecCheck'],
    ]:
        result = subprocess.run(command, cwd=output)
        if result.returncode:
            raise SystemExit(result.returncode)
