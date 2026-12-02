# COCO binding

The Java binding of the [COCO platform](https://github.com/numbbo/coco): COCO's Java example classes
(`Suite`, `Problem`, `Observer`, `Benchmark`, `CocoJNI`) and a native library with COCO's C code
and its JNI code. The plugin `benchmark.coco` ships it.

## COCO's sources

`src/main/c` contains COCO's C code as one file (`coco.c`, `coco.h`, the amalgamation that COCO's build
creates for its Java example) and COCO's JNI code (`de_evoal_benchmark_coco_binding_CocoJNI.c`, COCO's
`CocoJNI.c` with the function names of this package). `VERSION` and `REVISION` name the COCO release
(currently 2.6.3). `evoal_jni_extensions.c` is the binding's own C code:

- the JNI functions that COCO's JNI code lacks (`cocoSuiteGetNumberOfProblems`,
  `cocoSuiteGetProblemByFuncDimInst`, `cocoRecommendSolution`, `cocoProblemFree`),
- `evoalGetSuite`, `evoalGetObserver` and `evoalSetLogLevel`, COCO's `cocoGetSuite`,
  `cocoGetObserver` and `cocoSetLogLevel` with the Java strings released after the call (COCO's
  versions never release them and stay unused),
- `JNI_OnLoad`, which sets the C library's `LC_NUMERIC` to `"C"` when the JVM loads the library (see
  "Native library").

`update-coco.sh` replaces COCO's files only, so these functions need no patch of COCO's code.

`native/update-coco.sh <tag>` replaces COCO's files with those of another release (needs bash, git and
Python 3):

```shell
native/update-coco.sh v2.6.3
```

## Native library

`CocoJNI` loads the library of the platform from the jar
(`de/evoal/benchmark/coco/binding/lib/<platform>/libCocoJNI.<so|dylib>`). The supported platforms are
Linux x86_64 (`linux-x86_64`: the library needs glibc 2.33 or newer, e.g. Debian 12, Ubuntu 22.04,
RHEL 9) and macOS arm64 (`macos-aarch64`, macOS 11 or newer). On other platforms, loading fails with a
message that names the platform. `CocoJNI` copies the library into `java.io.tmpdir` before loading it,
because the JVM loads libraries from files only.

The system property `evoal.coco.library` names a library file instead, as an absolute path. `CocoJNI`
loads it as it is, without a copy and without the library of the jar, and logs its path. This uses a
library built with `native/build-native.sh` on another platform, or avoids the copy if `java.io.tmpdir`
does not allow executable files (`noexec`). EvoAl's scripts pass JVM options from `EVOAL_VM`:

```shell
EVOAL_VM="-Devoal.coco.library=$PWD/libCocoJNI.so" bin/evoal-coco-experiment.sh ...
```

`native/build-native.sh` builds the library for the platform it runs on (needs bash, a C compiler and a
JDK). The pipeline builds both libraries (`binding:native-linux` on Ubuntu 22.04,
`binding:native-macos` on a Mac runner) for its build. **Run the script before a local build**,
otherwise the jar has no library for your platform:

```shell
native/build-native.sh
mvn -f ../pom.xml verify
```

Without a library of the platform, the tests of the binding that load it skip (`CocoBindingTest`,
`CocoJNITest`). With the system property `evoal.coco.library.required=true` they fail instead, so that
a build without the library does not pass unnoticed. The pipeline sets it in `benchmarks:verify`.

The Mac runners may fail, so `binding:native-macos` is allowed to fail. The repository therefore
contains a macOS library built on a Mac, `native/prebuilt/macos-aarch64/libCocoJNI.dylib` (Git LFS),
with the SHA-256 of the sources it was built from (`SOURCES.sha256`, computed by
`native/sources-sha256.sh` over `src/main/c`, `CocoJNI.java` and `native/build-native.sh`) and of the
library itself (`LIBRARY.sha256`). If the job delivers no library, `benchmarks:verify` uses the
committed one (`native/use-prebuilt.sh`), but only if its hash is the one of the current sources.
Otherwise the pipeline fails. As no pipeline loads the committed library, `use-prebuilt.sh` first
checks it in every pipeline: it must not be a Git LFS pointer, must be a 64-bit Mach-O library for
arm64 (its header, read with `od`) and must match `LIBRARY.sha256`. `native/use-prebuilt-test.sh`
tests these checks. After every change of the sources, rebuild the committed library on a Mac and
commit the three files:

```shell
native/update-prebuilt.sh
```

The JVM has to allow the binding native access (`--enable-native-access=de.evoal.benchmark.coco.binding`).
The plugin `benchmark.coco` passes it to EvoAl.

### The same values on Linux and macOS

`build-native.sh` compiles with `-ffp-contract=off`: Apple clang would otherwise contract `a*b+c` into
fused multiply-add instructions on arm64, which GCC on x86_64 does not. The libraries still use the
maths functions of their platform's C library (`exp`, `log`, `pow`, `sin`, `cos`), which can round
differently in the last bit, and the rotated, ill-conditioned BBOB functions amplify that. Measured on
2026-12-02 at the points of `BbobValuesTest` (f1 to f24, dimensions 2 and 10, instance 1):

| | Functions with equal values | Largest relative difference |
|---|---|---|
| macOS without `-ffp-contract=off` against Linux | f1, f5, f21, f22 | 3.1e-12 (f19) |
| macOS with `-ffp-contract=off` against Linux | f1-f5, f8, f20, f21 | 9.2e-13 (f19), 2.7e-13 (f16), 3.2e-13 (f23), otherwise below 2e-14 |

`BbobValuesTest` compares the library of the platform with values of the Linux library
(`src/test/resources/.../bbob-values.txt`, written by `BbobValues`) up to a relative difference of
1e-11. The pipeline runs it on Linux only (the Mac runners fail), run it on a Mac before a release.
The tolerance is above the differences that fused multiply-add causes, so `update-prebuilt.sh`
refuses a macOS library with fused multiply-add instructions (`otool -tv`).

### Decimal point

COCO writes the numbers of its data with `printf` and reads its options with `sscanf`, both in the C
library's locale, which the JVM takes from the environment. Under e.g. `de_DE` COCO would write decimal
commas, which `cocopp` cannot read. `JNI_OnLoad` therefore sets `LC_NUMERIC` to `"C"` for the whole
process when the library is loaded. The other categories stay as the environment sets them, and Java's
formatting does not use the C locale. `setlocale` is not thread-safe against locale-dependent C calls
of other threads while the class `CocoJNI` is loaded, a short window at the first use of the binding.
`CocoExperimentLocaleIT` of the plugin runs an experiment under `de_DE.UTF-8`.

## Native objects

COCO's suites, problems and observers live in native memory. `Suite`, `Problem` and `Observer` are
`AutoCloseable` and free them with `close()` (`finalizeSuite()`, `finalizeObserver()` and
`Benchmark.finalizeBenchmark()` remain and close). Closing twice does nothing. A closed object rejects
every call that would go to COCO with an `IllegalStateException`, so no freed pointer reaches the C
code. The values a problem read at its creation (id, name, dimension, bounds, index) stay readable.

- A problem of `Suite.getProblemByFuncDimInst` belongs to the caller, who closes it.
- A problem of `Benchmark.getNextProblem` belongs to the suite: COCO frees it when the next problem is
  fetched or when the suite is closed, and its wrapper is closed then. At the end of the suite
  (`getNextProblem` returns `null`), the last problem stays open until the suite is closed.
- Closing order: the caller's problems, then the suite (a problem refers to its suite in COCO), then
  the observer (freeing a suite frees its last observed problem, which writes into the observer's
  data). An observer whose benchmarks still have an open suite refuses to close.
- `Benchmark` is not `AutoCloseable`: several benchmarks can share an observer.

The plugin's `'coco-function'` registers its suite and problem with a run-scoped bean, which closes
them at the end of the run.

## Licence

COCO's code is distributed under the 3-clause BSD licence (see `LICENSE`), with the exceptions that
`LICENSE` lists. Two of them are part of `coco.c` and therefore of the native library: Brent's method
(`brentq`, from SciPy, 3-clause BSD licence) and the AVL tree of libavl (GNU Lesser General Public
License 3.0 or later). The plugin `benchmark.coco` names all three in its credits.

## Rebuilding the native library with a changed libavl

libavl is compiled into the native library, so the jar carries what is needed to rebuild the library,
as the GNU LGPL 3.0 asks for: `META-INF/native-sources/` holds the sources of the library in the layout
of this module (`src/main/c`, `CocoJNI.java` and `CocoPlatform.java` for the JNI header,
`native/build-native.sh`, `LICENSE` and this README). To use a changed libavl, extract the folder, change the AVL tree in `src/main/c/coco.c`
(the section "avl.c - Source code for libavl") and rebuild the library. The simpler way to use it is
the system property `evoal.coco.library` (see "Native library"). Alternatively, replace the library in
the jar:

```shell
mkdir sources && cd sources
unzip ../coco.binding-<version>.jar 'META-INF/native-sources/*'
cd META-INF/native-sources
# change src/main/c/coco.c
bash native/build-native.sh
cd src/main/resources && jar uf <path>/coco.binding-<version>.jar de/evoal/benchmark/coco/binding/lib
```

The licence texts are part of an EvoAl release with the plugin (`licenses/LGPL-3.0-or-later.txt` holds
the LGPL 3.0 and the GPL 3.0).
