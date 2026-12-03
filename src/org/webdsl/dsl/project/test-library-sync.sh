#!/bin/sh
set -eu

root=$(CDPATH= cd -- "$(dirname "$0")/../../../../.." && pwd)
tmp=$(mktemp -d "${TMPDIR:-/tmp}/webdsl-library-test.XXXXXXXX")
trap 'rm -rf "$tmp"' EXIT HUP INT TERM
project="$tmp/project"
template="$project/template-java-servlet"
mkdir -p "$tmp/classes" "$template/lib/target/dependency" "$template/lib-test/target/dependency" \
  "$template/bundled" "$template/bundled-test" "$tmp/install/lib" "$tmp/install/lib-test" \
  "$tmp/app/lib" "$tmp/app/module" "$tmp/external-lib" "$tmp/app/.servletapp/WEB-INF/lib"
cp "$root/src/org/webdsl/dsl/project/sync-libraries.xml" "$project/"
javac -source 8 -target 8 -d "$tmp/classes" "$root/java-runtime/src/org/webdsl/ant/LibrarySync.java"

touch "$template/lib/target/dependency/dependency-1.jar" "$template/lib-test/target/dependency/test.jar"
printf 'bundled' > "$template/bundled/shared.jar"
printf 'maven' > "$template/lib/target/dependency/shared.jar"
ant -q -f "$project/sync-libraries.xml" assemble
cmp "$template/bundled/shared.jar" "$template/generated/lib/shared.jar"
jar cf "$template/generated/lib/webdsl-support.jar" -C "$tmp/classes" .
touch "$template/generated/lib/webdsl-built-ins.jar"
touch "$template/lib/legacy.jar"
printf 'y\n' | ant -q -f "$project/sync-libraries.xml" clean-legacy
test ! -e "$template/lib/legacy.jar"
test -f "$template/lib/target/dependency/dependency-1.jar"
rm "$template/lib/target/dependency/dependency-1.jar"
touch "$template/lib/target/dependency/dependency-2.jar"
ant -q -f "$project/sync-libraries.xml" assemble
test ! -e "$template/generated/lib/dependency-1.jar"
test -f "$template/generated/lib/dependency-2.jar"
test -f "$template/generated/lib/webdsl-support.jar"
test -f "$template/generated/lib/webdsl-built-ins.jar"
cmp "$template/bundled/shared.jar" "$template/generated/lib/shared.jar"
printf 'updated' > "$template/lib/target/dependency/dependency-2.jar"
touch -t 200001010000 "$template/lib/target/dependency/dependency-2.jar"
ant -q -f "$project/sync-libraries.xml" assemble
cmp "$template/lib/target/dependency/dependency-2.jar" "$template/generated/lib/dependency-2.jar"

touch "$tmp/install/lib/retired.jar"
printf 'n\n' | ant -q -f "$project/sync-libraries.xml" -Ddestination="$tmp/install" install
test -f "$tmp/install/lib/retired.jar"
printf 'y\n' | ant -q -f "$project/sync-libraries.xml" -Ddestination="$tmp/install" install
test ! -e "$tmp/install/lib/retired.jar"
test -f "$tmp/install/lib/dependency-2.jar"
printf 'old' > "$tmp/install/lib/dependency-2.jar"
touch -t 200001010000 "$template/generated/lib/dependency-2.jar"
ant -q -f "$project/sync-libraries.xml" -Ddestination="$tmp/install" install
cmp "$template/generated/lib/dependency-2.jar" "$tmp/install/lib/dependency-2.jar"

touch "$tmp/app/lib/custom.jar" "$tmp/app/.servletapp/WEB-INF/lib/custom.jar"
ln -s custom.jar "$tmp/app/lib/linked.jar"
touch "$tmp/external-lib/external.jar" "$tmp/app/.servletapp/WEB-INF/lib/external.jar"
ln -s "$tmp/external-lib" "$tmp/app/module/lib"
touch "$tmp/app/.servletapp/WEB-INF/lib/linked.jar" "$tmp/app/.servletapp/WEB-INF/lib/retired.jar"
appsync() {
  java -cp "$tmp/classes" org.webdsl.ant.LibrarySync application \
    "$tmp/app/.servletapp/WEB-INF/lib" "$template/generated/lib" "$template/generated/lib-test" "$tmp/app"
}
printf 'n\n' | appsync
test -f "$tmp/app/.servletapp/WEB-INF/lib/retired.jar"
printf 'y\n' | appsync
test ! -e "$tmp/app/.servletapp/WEB-INF/lib/retired.jar"
test -f "$tmp/app/.servletapp/WEB-INF/lib/custom.jar"
test -f "$tmp/app/.servletapp/WEB-INF/lib/linked.jar"
test -f "$tmp/app/.servletapp/WEB-INF/lib/external.jar"
rm "$tmp/app/lib/custom.jar"
printf 'y\n' | appsync
test ! -e "$tmp/app/.servletapp/WEB-INF/lib/custom.jar"
test ! -e "$tmp/app/.servletapp/WEB-INF/lib/linked.jar"
touch "$tmp/app/.servletapp/WEB-INF/lib/retired.jar"
start=$(date +%s)
appsync </dev/null
elapsed=$(($(date +%s) - start))
test "$elapsed" -ge 15
test ! -e "$tmp/app/.servletapp/WEB-INF/lib/retired.jar"
echo "Library synchronization tests passed"
