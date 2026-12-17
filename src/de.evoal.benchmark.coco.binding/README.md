# COCO binding

The Java binding of the COCO platform, built from COCO 2.8.4 of
[numbbo/coco-experiment](https://github.com/numbbo/coco-experiment): COCO's Java example classes
(`Suite`, `Problem`, `Observer`, `Benchmark`, `CocoJNI`) and a native library with COCO's C code
and its JNI code. The plugin `benchmark.coco` ships it.

## COCO's sources

`src/main/c` contains COCO's C code as one file (`coco.c`, `coco.h`, the amalgamation that COCO's build
creates for its Java example, but without COCO's runtime `coco_runtime_c.c`) and COCO's JNI code
(`de_evoal_benchmark_coco_binding_CocoJNI.c`, COCO's `CocoJNI.c` with the function names of this
package). `VERSION` and `REVISION` name the COCO release and its commit (currently 2.8.4: `VERSION` holds
the version as COCO's build writes it, without the `v` of the tag). The files `evoal_*` are the
binding's own C code:

- `evoal_coco_runtime.c`: the binding's COCO runtime, derived from COCO's `coco_runtime_c.c` (see
  "COCO's errors").
- `evoal_jni.c`: the exported JNI functions of COCO's JNI code, each behind a guard, except
  `cocoRecommendSolution`, which `evoal_jni_extensions.c` replaces. It includes COCO's JNI code (which
  includes `coco.c`) and the runtime, so `build-native.sh` compiles it instead of COCO's JNI code.
- `evoal_guard.h`: the guard of the JNI functions.
- `evoal_jni_extensions.c`:
  - `cocoProblemFree`, which COCO's JNI code lacks,
  - `cocoRecommendSolution`, which releases the array also after a COCO error and handles a failed
    `GetDoubleArrayElements`, unlike COCO's (which stays unused),
  - `evoalGetSuite`, `evoalGetObserver` and `evoalSetLogLevel`, COCO's `cocoGetSuite`,
    `cocoGetObserver` and `cocoSetLogLevel` with the Java strings released after the call (COCO's
    versions never release them and stay unused),
  - `JNI_OnLoad`, which sets the C library's `LC_NUMERIC` to `"C"` when the JVM loads the library (see
    "Native library").

`update-coco.sh` replaces COCO's files only, so the binding's code needs no patch of COCO's code.

`native/update-coco.sh <tag>` replaces COCO's files with those of another release of
`numbbo/coco-experiment` (needs bash, git and Python 3.9 or newer):

```shell
native/update-coco.sh v2.8.4
```

COCO bundles its C code with its build script `scripts/fabricate`, which writes all bindings at once
and needs the package `colorama`. `update-coco.sh` loads only fabricate's definitions (its imports,
functions, classes and settings before the main part) and calls them as fabricate's Java step does,
but without COCO's runtime. So fabricate's code of the tag runs, only its main part is left out. The
script fails on any other statement before the main part (e.g. an `if` or `CORE_FILES += [...]`)
except the known harmless `colorama_init()`, if fabricate lacks a name it calls or the start of its
main part, or if COCO's version is not the tag's. The clone of COCO lies in its own folder, and Python
runs isolated (`-I`), which keeps the clone's folder off `sys.path`. `COCO_REPOSITORY` names a local
clone or another URL to clone COCO from.

## Native library

`CocoJNI` loads the library of the platform from the jar
(`de/evoal/benchmark/coco/binding/lib/<platform>/libCocoJNI.<so|dylib>`). The supported platforms are:

| Platform | Folder | Needs |
| --- | --- | --- |
| Linux x86_64 | `linux-x86_64` | glibc 2.33 or newer, e.g. Debian 12, Ubuntu 22.04, RHEL 9 |
| Linux arm64 | `linux-aarch64` | glibc 2.33 or newer, e.g. Debian 12, Ubuntu 22.04, RHEL 9 |
| macOS arm64 | `macos-aarch64` | macOS 11 or newer |

On other platforms, loading fails with a message that names the platform. `CocoJNI` copies the library into `java.io.tmpdir` before loading it,
because the JVM loads libraries from files only.

The system property `evoal.coco.library` names a library file instead, as an absolute path. `CocoJNI`
loads it as it is, without a copy and without the library of the jar, and logs its path. This uses a
library built with `native/build-native.sh` on another platform, or avoids the copy if `java.io.tmpdir`
does not allow executable files (`noexec`). EvoAl's scripts pass JVM options from `EVOAL_VM`:

```shell
EVOAL_VM="-Devoal.coco.library=$PWD/libCocoJNI.so" bin/evoal-coco-experiment.sh ...
```

`native/build-native.sh` builds the library for the platform it runs on (needs bash, a C compiler and a
JDK). With the argument `linux-aarch64` on Linux x86_64 it cross-compiles the library for Linux arm64
with `aarch64-linux-gnu-gcc` (Debian and Ubuntu: the packages `gcc-aarch64-linux-gnu` and
`binutils-aarch64-linux-gnu`). The pipeline builds the three libraries (`binding:native-linux` and
`binding:native-linux-aarch64` on Ubuntu 22.04, `binding:native-macos` on a Mac runner) for its build.
**Run the script before a local build**, otherwise the jar has no library for your platform:

```shell
native/build-native.sh
mvn -f ../pom.xml verify
```

Before it compiles, `build-native.sh` checks the guards with `native/check-guards.sh` (see "COCO's
errors"). After it, it checks the library with `native/check-library.sh` and replaces the library in
the folder only if the library passes:

- the file format: an ELF shared object for x86-64 or aarch64, or a Mach-O library for arm64,
- the exports: the exported `Java_de_evoal_benchmark_coco_binding_CocoJNI_*` functions are exactly the
  native methods of `CocoJNI.java` (`nm`). JNI binds a native method only when Java calls it, and no
  job of the pipeline loads the arm64 library, so a missing function would show only in a run,
- on arm64, no fused multiply-add instructions (see below),
- on Linux, it prints the newest glibc version that the library needs (the table above).

`native/check-library-test.sh` tests both checks without building the binding: `check-library.sh` with
tiny libraries (a correct one, a missing export, an extra export, the wrong architecture and, on
arm64, a fused multiply-add instruction) and the guard check `native/check-guards.sh` with changed
copies of the C sources (a function without a guard, one with two guards). The cases of
`linux-aarch64` need the cross compiler on Linux x86_64 and skip without it, `--require-cross` makes
them fail instead. `binding:native-linux` runs the test with `gcc`, `binding:native-linux-aarch64` with
the cross compiler and `--require-cross`.

Without a library of the platform, the tests of the binding that load it skip (`CocoBindingTest`,
`CocoExceptionTest`, `CocoJNITest`). With the system property `evoal.coco.library.required=true` they
fail instead, so that a build without the library does not pass unnoticed. The pipeline sets it in
`benchmarks:verify`.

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
commit the three files, as the last step before a merge request and again after review fixes:

```shell
native/update-prebuilt.sh
```

The JVM has to allow the binding native access (`--enable-native-access=de.evoal.benchmark.coco.binding`).
The plugin `benchmark.coco` passes it to EvoAl.

### The same values on all platforms

`build-native.sh` compiles with `-ffp-contract=off`: Apple clang and GCC for aarch64 would otherwise
contract `a*b+c` into fused multiply-add instructions on arm64, which GCC on x86_64 does not. For Linux
arm64 it also compiles with `-fsigned-char`, as `char` is unsigned there but signed on x86_64 and macOS
arm64. The libraries still use the maths functions of their platform's C library (`exp`, `log`, `pow`,
`sin`, `cos`), which can round differently in the last bit, and the rotated, ill-conditioned BBOB
functions amplify that. Measured at the points of `BbobValuesTest` (f1 to f24, dimensions 2 and 10,
instance 1) against Linux x86_64, macOS without the flag on 2026-12-02 with COCO 2.6.3, the others on
2026-12-17 with COCO 2.8.4 (whose values on Linux x86_64 are those of 2.6.3, bit for bit):

| | Functions with equal values | Largest relative difference |
|---|---|---|
| macOS without `-ffp-contract=off` | f1, f5, f21, f22 | 3.1e-12 (f19) |
| macOS with `-ffp-contract=off` | f1-f5, f8, f20, f21 | 9.2e-13 (f19), 2.7e-13 (f16), 3.2e-13 (f23), otherwise below 2e-14 |
| Linux arm64 (glibc 2.39) | all | 0 |

`BbobValuesTest` compares the library of the platform with values of the Linux x86_64 library
(`src/test/resources/.../bbob-values.txt`, written by `BbobValues`) up to a relative difference of
1e-11. The pipeline runs it on Linux x86_64 in every pipeline, and on Linux arm64 in
`binding:test-linux-aarch64` on the arm64 group runner (tag `arm64`, protected refs only, runs only at
times as it is started by hand), automatically on tags, by hand on `develop` and `release`, and allowed
to fail. Without the runner, run the tests of the binding in a `linux/arm64` container with the
library of `binding:native-linux-aarch64` (the root README, "A new COCO release"). The Mac runners fail, so run the test on a Mac before a release. The tolerance is above
the differences that fused multiply-add causes, so `check-library.sh` refuses an arm64 library with
fused multiply-add instructions (`otool -tv`, `objdump -d`).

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
- `Benchmark` is not `AutoCloseable`: several benchmarks can share an observer. A bbob observer
  observes one problem at a time, so the suites of its benchmarks run one after the other.

`Observer.signalRestart(Problem)` tells the observer that the algorithm restarted on the problem
(`coco_observer_signal_restart`). The bbob and bbob-biobj observers mark the next evaluation as a
restart in the problem's `.rdat` file, if the problem has been evaluated before. COCO's loggers take the
problem's data as their own without a check, so the method accepts only an open problem of a
`Benchmark` with this observer and throws an `IllegalArgumentException` otherwise (a closed observer
throws an `IllegalStateException`, as for every call).

The plugin's `'coco-function'` registers its suite and problem with a run-scoped bean, which closes
them at the end of the run.

## COCO's errors

COCO reports its errors through `coco_error`, e.g. a result folder that it cannot create, or a second
problem for a bbob observer while it observes another one. COCO's own runtime prints "COCO FATAL ERROR"
and ends the process, which would end the JVM. The binding's runtime (`evoal_coco_runtime.c`) jumps
back to the JNI function instead (`siglongjmp`), which throws a `CocoException` with COCO's message
and returns. Every exported JNI function is guarded for this: `evoal_jni.c` renames COCO's JNI
functions with `#define` before it includes COCO's JNI code and defines the exported functions as
guards around them, and the functions of `evoal_jni_extensions.c` guard their calls themselves
(`evoal_guard.h`). The guard is per thread, and between a JNI function and `coco_error` there is only
C code (COCO calls no Java code).

- The objects can be closed as usual after an error. What the failed call allocated in C (memory, an
  open file) stays allocated.
- Further calls work after errors that leave COCO's state as it was, e.g. the next problem of a second
  suite with a bbob observer that observes the problem of another suite. A problem whose observer failed should not be evaluated again: COCO
  leaves the observer's state half changed (e.g. the bbob logger initialises again and writes its
  entry twice), so its data could come out wrong.
- If `Benchmark.getNextProblem` fails, COCO has freed the previous problem already: its wrapper is
  closed, and the guard clears the suite's current problem, so closing the suite does not free it
  again. COCO moved on to the next problem before it failed, so the next call returns the problem
  after the failed one.
- What COCO wrote before the error stays on disk. The data of the problem that failed can be
  incomplete, so `cocopp` may not read them.
- A failed `assert` of COCO's code still ends the process (`abort`).
- The message is COCO's, with every byte that is not part of a valid modified UTF-8 sequence of at
  most 3 bytes replaced by `?` (the text of `strerror` follows the C library's locale).
- COCO detects some invalid options only after it wrote beyond its buffers (`coco_vstrdupf`,
  `sscanf("%s")`), so the plugin keeps checking the options before COCO gets them.

`build-native.sh` checks a rule before it compiles (`native/check-guards.sh`): every JNI function of COCO's JNI code is renamed and
renamed back in `evoal_jni.c`, and exactly one of `evoal_jni.c` and `evoal_jni_extensions.c` defines its
guard. So a new JNI function of a COCO release cannot stay unguarded or be defined twice. The calls of
the binding's own functions in `evoal_jni_extensions.c` are not checked: a new one needs its guard by
hand. `CocoExceptionTest` runs into COCO's errors.

## Licence

COCO's code is distributed under the 3-clause BSD licence (see `LICENSE`, COCO 2.8.4's), with the
exceptions that `LICENSE` lists. Two of them are part of `coco.c` and therefore of the native library: Brent's method
(`brentq`, from SciPy, 3-clause BSD licence) and the AVL tree of libavl (GNU Lesser General Public
License 3.0 or later). The plugin `benchmark.coco` names all three in its credits. The binding's
`evoal_coco_runtime.c` is derived from COCO's `coco_runtime_c.c` and keeps COCO's copyright and licence
notice.

## Rebuilding the native library with a changed libavl

libavl is compiled into the native library, so the jar carries what is needed to rebuild the library,
as the GNU LGPL 3.0 asks for: `META-INF/native-sources/` holds the sources of the library in the layout
of this module (`src/main/c`, `CocoJNI.java` and `CocoPlatform.java` for the JNI header,
`native/build-native.sh` with `native/check-library.sh`, `LICENSE` and this README). To use a changed libavl, extract the folder, change the AVL tree in `src/main/c/coco.c`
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

For Linux arm64, build on Linux arm64 or cross-compile on Linux x86_64 with
`bash native/build-native.sh linux-aarch64` (see "Native library").

The licence texts are part of an EvoAl release with the plugin (`licenses/LGPL-3.0-or-later.txt` holds
the LGPL 3.0 and the GPL 3.0).
