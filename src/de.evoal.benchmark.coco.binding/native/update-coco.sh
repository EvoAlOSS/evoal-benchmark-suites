#!/bin/bash
#
# Replaces the C sources of the binding with those of a COCO release of numbbo/coco-experiment: the
#   amalgamation of COCO's C code (coco.c, coco.h) as COCO's own build (scripts/fabricate, release
#   mode: without #line directives) creates it for its Java example, but without COCO's runtime
#   (coco_runtime_c.c), which the binding replaces with evoal_coco_runtime.c, and COCO's JNI code
#   (build/java/CocoJNI.c) with the function names of the binding's package. VERSION and REVISION
#   record the release. The binding's own files (evoal_*) stay as they are. Afterwards,
#   build-native.sh builds the native library.
#
# fabricate writes every binding when it runs and needs the package colorama, so the script does
#   not run it as a program. It loads fabricate's definitions without its main part instead
#   (Python's ast: the imports except colorama, the functions, classes and assignments before the
#   line 'parser = argparse.ArgumentParser(...)', with its own info function), and calls them as
#   fabricate's Java step does: write_version_to_c_file (src/coco_version.c, which COCO's repository
#   does not contain), amalgamate for coco.c and coco.h, write_version_file, and git_revision. Any
#   other statement before the main part (e.g. an if, a try or 'CORE_FILES += [...]') fails the
#   script, apart from the harmless ones that it knows (colorama_init()), as it could change what
#   the definitions do. The script also fails if fabricate lacks one of these names or the start of
#   its main part, or if COCO's version is not the one of the tag. So fabricate's code of the tag runs
#   (its imports, assignments and definitions, and the functions the script calls), only its main
#   part is left out. The clone lies in its own folder, and Python runs isolated (-I), which keeps the
#   clone's folder off sys.path.
#
# Needs bash, git and python3 (3.9 or newer).
#
# Usage: update-coco.sh <COCO release tag, e.g. v2.8.4>
#          COCO_REPOSITORY=<local clone or git URL> update-coco.sh <tag> clones COCO from a local
#            clone or another URL instead of numbbo/coco-experiment
#
set -euo pipefail

if [ $# -ne 1 ]; then
    echo "Usage: $0 <COCO release tag, e.g. v2.8.4>" >&2
    exit 1
fi

TAG=$1
REPOSITORY=${COCO_REPOSITORY:-https://github.com/numbbo/coco-experiment.git}
HERE=$(cd "$(dirname "$0")" && pwd)
TARGET="$HERE/../src/main/c"

WORK=$(mktemp -d)
trap 'rm -rf "$WORK"' EXIT
mkdir "$WORK/output"

if ! git ls-remote --exit-code --tags "$REPOSITORY" "refs/tags/$TAG" > /dev/null; then
    echo "$REPOSITORY has no tag $TAG (the tags of COCO's releases look like v2.8.4)" >&2
    exit 1
fi
# a tag checks out a detached HEAD, which git would explain at length
git -c advice.detachedHead=false clone --quiet --branch "$TAG" --depth 1 "$REPOSITORY" "$WORK/coco"

# in the clone, as fabricate calls git there
cd "$WORK/coco"
python3 -I - "$WORK/coco/scripts/fabricate" "$WORK/output" "$TAG" <<'EOF'
import ast
import pathlib
import sys

fabricate = pathlib.Path(sys.argv[1])
output = pathlib.Path(sys.argv[2])
tag = sys.argv[3]


def fail(message):
    print(f"update-coco.sh: {message}", file=sys.stderr)
    sys.exit(1)


def info(step, message):
    """fabricate's info without colorama"""
    print(f"{step.upper()}\t{message}", file=sys.stderr)


def is_colorama(node):
    if isinstance(node, ast.ImportFrom):
        return (node.module or "").split(".")[0] == "colorama"
    return any(alias.name.split(".")[0] == "colorama" for alias in node.names)


def is_harmless(node):
    """the statements before the main part that fabricate of v2.8.4 has besides imports, definitions
    and assignments, and that the script leaves out: colorama_init(), as the script does not import
    colorama"""
    return (isinstance(node, ast.Expr)
            and isinstance(node.value, ast.Call)
            and isinstance(node.value.func, ast.Name)
            and node.value.func.id == "colorama_init"
            and not node.value.args
            and not node.value.keywords)


def is_main_part(node):
    """the line 'parser = argparse.ArgumentParser(...)', where fabricate's main part starts"""
    return (isinstance(node, ast.Assign)
            and any(isinstance(target, ast.Name) and target.id == "parser" for target in node.targets))


if not fabricate.is_file():
    fail(f"COCO's build script scripts/fabricate is missing in {tag}")

tree = ast.parse(fabricate.read_text(encoding="utf-8"), str(fabricate))
definitions = []
for node in tree.body:
    if is_main_part(node):
        break
    if isinstance(node, (ast.Import, ast.ImportFrom)):
        if not is_colorama(node):
            definitions.append(node)
    elif isinstance(node, (ast.FunctionDef, ast.ClassDef)):
        if node.name != "info":
            definitions.append(node)
    elif isinstance(node, (ast.Assign, ast.AnnAssign)):
        definitions.append(node)
    elif not is_harmless(node):
        # e.g. an if, a try or 'CORE_FILES += [...]', which could change the definitions
        fail(f"fabricate has an unknown statement before its main part in line {node.lineno}"
             f" ({type(node).__name__}): check it and add it to is_harmless if it is harmless")
else:
    fail("the start of fabricate's main part (parser = argparse.ArgumentParser(...)) is missing")

names = {"__file__": str(fabricate), "__name__": "fabricate", "info": info}
exec(compile(ast.Module(body=definitions, type_ignores=[]), str(fabricate), "exec"), names)

required = ["CORE_FILES", "amalgamate", "git_revision", "git_version", "write_version_file",
            "write_version_to_c_file"]
missing = [name for name in required if name not in names]
if missing:
    fail(f"fabricate lacks {', '.join(missing)} before its main part")

version = names["git_version"]()
if version != tag.removeprefix("v"):
    fail(f"COCO's version is {version}, not the one of the tag {tag}")

# fabricate's Java step in release mode, without COCO's runtime src/coco_runtime_c.c
names["write_version_to_c_file"]("src/coco_version.c", version)
names["write_version_file"](output / "VERSION", version)
names["amalgamate"](names["CORE_FILES"], output / "coco.c", True)
names["amalgamate"]("src/coco.h", output / "coco.h", True)
(output / "REVISION").write_text(names["git_revision"](), encoding="utf-8")
EOF

PREFIX=de_evoal_benchmark_coco_binding_CocoJNI
JNI_CODE="$WORK/coco/build/java/CocoJNI.c"
if [ ! -f "$JNI_CODE" ]; then
    echo "COCO's JNI code build/java/CocoJNI.c is missing in $TAG" >&2
    exit 1
fi

cp "$WORK/output/coco.c" "$WORK/output/coco.h" "$WORK/output/VERSION" "$WORK/output/REVISION" "$TARGET/"
sed -e "s/Java_CocoJNI_/Java_${PREFIX}_/g" \
    -e "s/#include \"CocoJNI.h\"/#include \"${PREFIX}.h\"/" \
    "$JNI_CODE" > "$TARGET/${PREFIX}.c"

echo "Updated the C sources to COCO $(cat "$TARGET/VERSION") ($(cat "$TARGET/REVISION"))"
