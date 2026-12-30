#!/bin/bash
set -euo pipefail
cd "$(dirname "$0")/.."
JAVAC="$HOME/workspace/ironchest-reforged/tools/jdk-25.0.5.1+2/bin/javac"
JAR="$HOME/workspace/ironchest-reforged/tools/jdk-25.0.5.1+2/bin/jar"
CP="$HOME/workspace/ironchest-reforged/tools/libs/minecraft-client-26.3-widened.jar:$HOME/workspace/ironchest-reforged/tools/libs/*:$HOME/workspace/ironchest-reforged/tools/neoforge-26.3.0.119-universal.jar"
rm -rf build-manual/classes build-manual/jar
mkdir -p build-manual/classes build-manual/jar dist
find src/main/java -name '*.java' > /tmp/parasite-sources.txt
"$JAVAC" -cp "$CP" -d build-manual/classes @/tmp/parasite-sources.txt
cp -r build-manual/classes/* build-manual/jar/
cp -r src/main/resources/* build-manual/jar/
"$JAR" --create --file dist/ParasiteTools-1.0.5-neoforge-26.3.jar -C build-manual/jar .
mkdir -p "$HOME/workspace/your_files"
python3 - <<'PY'
import zipfile, pathlib
jar=pathlib.Path('dist/ParasiteTools-1.0.5-neoforge-26.3.jar')
out=pathlib.Path.home()/'workspace/your_files/ParasiteTools.zip'
with zipfile.ZipFile(out,'w',zipfile.ZIP_DEFLATED) as z:
    z.write(jar,'dist/'+jar.name)
print(out)
PY
