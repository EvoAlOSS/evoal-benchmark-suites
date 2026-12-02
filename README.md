# EvoAl Benchmark Suites

Plugins that make established benchmark suites for black-box optimisation available in
[EvoAl](https://www.evoal.de), so that EvoAl's optimisers can be compared with published
results:

- **COCO / BBOB:** the noiseless single-objective functions of the
  [COCO platform](https://github.com/numbbo/coco). Results are written in COCO's format, so that
  COCO's post-processing (`cocopp`) can compare them with other algorithms.
- **CEC 2013 LSGO:** the 15 functions of the CEC 2013 special session on large-scale global
  optimisation. Most of them consist of groups of interacting variables, which makes them a
  benchmark for linkage learning.

## Repository layout

| Folder | Content |
| --- | --- |
| `src/pom.xml` | Builds all modules. Its version is the version of EvoAl the plugins are built against. |
| `src/de.evoal.benchmark.lsgo` | Plugin with the CEC 2013 LSGO functions (see its [README](src/de.evoal.benchmark.lsgo/README.md)). |
| `src/de.evoal.benchmark.coco` | Plugin with the BBOB functions of COCO and the COCO experiment (see its [README](src/de.evoal.benchmark.coco/README.md)). |
| `src/de.evoal.benchmark.coco.binding` | Java binding of COCO with COCO's C code and the native library for Linux x86_64 and macOS arm64 (see its [README](src/de.evoal.benchmark.coco.binding/README.md)). |
| `ci/create-release.sh` | Assembles the plugins in the layout of an EvoAl release. |

## How to build

The build needs Java 25, Maven and [Git LFS](https://git-lfs.com), which stores the data of the LSGO
plugin and the committed macOS library of the COCO binding. Install it before cloning, or run
`git lfs install` and `git lfs pull` in an existing clone.

The plugins are built against the EvoAl version of `src/pom.xml`. Maven gets EvoAl, also its
snapshots, from the package registry of
[evoal-core](https://gitlab.informatik.uni-bremen.de/evoal/source/evoal-core), which the poms name.
To build against changes of EvoAl that are not in the registry yet, install EvoAl into the local Maven
repository. In a clone of evoal-core, install the languages (only if they changed) and the runtime.
`flatten:flatten` replaces the version variables in the installed poms. Without it, the plugins cannot
resolve them. If the runtime of evoal-core has another version than `src/pom.xml`, add `-Drevision=`
with the version of `src/pom.xml` to its command.

```shell
(cd src/languages && mvn flatten:flatten install)
(cd src/evoal && mvn flatten:flatten install)
```

Then build the plugins without `-U`, which would replace the installed snapshot with a newer one of
the registry. The
[developer documentation](https://gitlab.informatik.uni-bremen.de/evoal/source/evoal-core/-/wikis/Developer/Documentation/Getting-Started)
of EvoAl describes its build.

The COCO binding needs the native library of the platform, Linux x86_64 or macOS arm64. On macOS
arm64, `use-prebuilt.sh` copies the committed library into place, without a compiler:

```shell
src/de.evoal.benchmark.coco.binding/native/use-prebuilt.sh
```

It refuses the committed library if the native sources changed since it was built. It also keeps a
library that is already in place, e.g. from an earlier `build-native.sh`. On Linux x86_64, and on
macOS after a change of the native sources, `build-native.sh` builds the library instead (needs a C
compiler and a JDK, on macOS the Xcode command line tools):

```shell
src/de.evoal.benchmark.coco.binding/native/build-native.sh
```

Then build and test the plugins:

```shell
mvn -f src/pom.xml verify
```

`mvn verify` compiles all modules and runs their tests and the integration tests, which run EvoAl with
the plugins. To assemble the plugins for an EvoAl installation,
package them and run the release script:

```shell
mvn -f src/pom.xml package
ci/create-release.sh
```

The script writes the folder `evoal/` with the subfolders `plugins`, `bin`, `definitions`,
`examples` (see the READMEs of the plugins) and `licenses` (EvoAl's licence texts, among them those
of the plugins' third-party code). Copy them into
an EvoAl installation to use the plugins. Then update the installation's licence files, so that its
`NOTICE` (with the copyright notices of the plugins' third-party code), `licenses/` and `sbom.json`
cover the plugins as well:

```shell
cp -r evoal/* "$EVOAL_HOME"/
bash "$EVOAL_HOME"/bin/evoal-credits.sh release-files "$EVOAL_HOME"
```

## Continuous integration

The pipeline builds the native library of the COCO binding for Linux x86_64 (`binding:native-linux`,
Docker) and macOS arm64 (`binding:native-macos`, on a Mac runner, which may fail, and then the
library committed in the binding is used, see its README). It compiles the modules and runs their
tests and the integration tests (`benchmarks:verify`), checks that COCO's post-processing reads the
data of the COCO experiment of the tests (`benchmarks:cocopp`) and assembles the plugins
(`benchmarks:package`). It runs on pushes, merge requests and manual runs, and every night (pipeline
schedule on `main`) against the snapshot of evoal-core's `develop` deployed last, so that a change in
EvoAl that breaks the plugins shows up by the next morning. Maven checks for newer snapshots of EvoAl in
every run (`-U`).

Only `benchmarks:verify` runs Maven, so only it caches the local Maven repository. It requires the
native library of the COCO binding (`-Devoal.coco.library.required=true`): without it, the tests of the
binding fail and name the missing library.

`benchmarks:cocopp` installs `cocopp`, its packages and the tools that build it at the versions of
`ci/cocopp-requirements.txt`, so that a new release of `cocopp`, `matplotlib`, `numpy` or `setuptools` does
not change the job unnoticed. The image
follows Python 3.12. The file says how to update the versions, e.g. after a new COCO version.

The artefacts expire after 30 days, also the folder `evoal/` of `benchmarks:package`. GitLab keeps the
artefacts of the latest successful pipeline of every branch longer (project setting "Keep artifacts
from most recent successful jobs"), so the newest `evoal/` of `main` stays available.

## Updating COCO, LSGO and EvoAl

The steps are in order, each with what to check before the next one. The commands run in the root
of the repository. The READMEs of the modules have the details.

### A new COCO release

1. **C sources.** `src/de.evoal.benchmark.coco.binding/native/update-coco.sh <tag>` (e.g. `v2.6.3`)
   replaces COCO's files in `src/main/c` of the binding completely. Only `evoal_jni_extensions.c` is
   the binding's own code, so `src/main/c` must not hold changes of COCO's files: a fix of COCO's
   code goes upstream or into `evoal_jni_extensions.c`. Check the diff of
   `de_evoal_benchmark_coco_binding_CocoJNI.c` for new, removed or changed JNI functions and compare
   them with the natives of `CocoJNI.java` and `evoal_jni_extensions.c`.
2. **Java classes of the binding.** The script does not update them. They come from COCO's Java
   example (`code-experiments/build/java` of the release) but are changed: package, loader with
   `evoal.coco.library`, `CocoPlatform`, the null check of `Suite`, the order in
   `Benchmark.finalizeBenchmark`, no `Timing`. Merge the changes of the release into them instead of
   copying over them. A new class that `CocoJNI.java` needs goes into the `META-INF/native-sources`
   includes of the binding's `pom.xml`, and into `native/sources-sha256.sh` if it has natives.
3. **Input checks.** `CocoSuites` and `CocoObservers` of the COCO plugin reject the inputs on which
   COCO would end the JVM. They mirror COCO's internals, so check them against the new `coco.c`: the
   suites and their dimensions, the year rule of `bbob`, the option keys of the suite and the
   observer, the buffer sizes, `COCO_MAX_INSTANCES` and the suffixes `-001` to `-998` of
   `coco_create_unique_directory`.
4. **Build and tests.** `src/de.evoal.benchmark.coco.binding/native/build-native.sh`, then
   `mvn -f src/pom.xml clean verify -Devoal.coco.library.required=true` (as in the pipeline, the tests
   of the binding then fail instead of skipping without the library). All tests pass, among them
   `CocoBindingTest`, `CocoFunctionIT` and `CocoExperimentIT`.
5. **Version and licence.** The COCO version in `src/main/resources/META-INF/evoal/credits.json` of
   the COCO plugin, in the binding's README and in the usage line of `update-coco.sh`. If COCO's
   licence or its exceptions changed, the binding's `LICENSE` and the credits as well.
6. **Post-processing.** The `cocopp` of the release in `ci/cocopp-requirements.txt` (a new data format
   needs it), resolved as the file describes, and its version in the README of the COCO plugin.
   `cocopp` reads the data of the integration tests.
7. **macOS library.** `src/de.evoal.benchmark.coco.binding/native/update-prebuilt.sh` on a Mac. Commit `libCocoJNI.dylib` (Git LFS) and
   `SOURCES.sha256` together with the sources.
8. **Pipeline.** `binding:native-linux` builds the Linux library, `benchmarks:verify` is green (it
   uses the committed macOS library only if its hash fits the sources) and `benchmarks:cocopp`
   post-processes the data.

### The LSGO data

The data of the CEC 2013 benchmark does not change. These steps check or redo it, with the official
package `lsgo_2013_benchmarks.zip` in the root of the repository (source and SHA-256 in the README
of the LSGO plugin).

1. **Data.** Convert the data again. The diff of the data is empty.

   ```shell
   src/de.evoal.benchmark.lsgo/conversion/convert-lsgo-data.py lsgo_2013_benchmarks.zip \
       src/de.evoal.benchmark.lsgo/src/main/resources/de/evoal/benchmark/lsgo/data
   ```
2. **Reference values.** Compute them again, then run the tests of the plugin. `LsgoFunctionTest`
   passes.

   ```shell
   src/de.evoal.benchmark.lsgo/reference/create-reference-values.sh lsgo_2013_benchmarks.zip \
       src/de.evoal.benchmark.lsgo/src/test/resources/de/evoal/benchmark/lsgo/reference-values.csv
   mvn -f src/pom.xml verify -pl de.evoal.benchmark.lsgo -am
   ```

### A new EvoAl version

1. **Version.** It is in six places, which `git grep` of the old version finds: `src/pom.xml`, the
   parent of the binding, and in the poms of the COCO and LSGO plugins the parent
   `de.evoal:core.plugin` (the EvoAl version the plugins use) and their own version.
2. **Release instead of a snapshot.** The registry path `…/packages/maven/develop/` in `src/pom.xml`
   and in the poms of the COCO and LSGO plugins becomes `…/packages/maven/<version>/`. The comments
   next to it and the comment of the nightly schedule in `.gitlab-ci.yml` name the `develop` branch.
3. **Model namespace.** If EvoAl's model namespace changed (`de.evoal.models.v<year><month>`), the
   imports in the Java files that use it.
4. **Changed outputs.** If EvoAl changed its outputs (e.g. the ids of individuals), the regression
   references of the LSGO examples change:
   `mvn -U -f src/pom.xml verify -pl de.evoal.benchmark.lsgo -am -Devoal.regressions.update=true`.
   Check the diff of `src/de.evoal.benchmark.lsgo/src/main/examples/*/expected/` and commit it.
5. **Build and pipeline.** `mvn -U -f src/pom.xml clean verify` and the pipeline pass.

## Licences

The plugins are licensed under the Apache License 2.0 (see `LICENSE.md`), like EvoAl. The binding
contains the C code of COCO, which is distributed under the 3-clause BSD licence (see
`src/de.evoal.benchmark.coco.binding/LICENSE`), except for two parts inside it: SciPy's `brentq`
(3-clause BSD licence) and libavl (GNU Lesser General Public License 3.0 or later). The LSGO plugin contains the data of the benchmark
and a port of its code, which are distributed under the Simplified BSD License (see
`src/de.evoal.benchmark.lsgo/src/main/resources/META-INF/LICENSE-CEC2013-LSGO.txt`). Every plugin lists the libraries it ships
and the papers to cite in its credits files (`src/main/resources/META-INF/evoal/`). Once a plugin
is installed, `bin/evoal-credits.sh` shows them.
