# EvoAl Benchmark Suites

Plugins that make established benchmark suites for black-box optimisation available in
[EvoAl](https://www.evoal.de), so that EvoAl's optimisers can be compared with published
results:

- **COCO / BBOB:** the noiseless single-objective functions of the
  [COCO platform](https://github.com/numbbo/coco-experiment). Results are written in COCO's format, so that
  COCO's post-processing (`cocopp`) can compare them with other algorithms.
- **CEC 2013 LSGO:** the 15 functions of the CEC 2013 special session on large-scale global
  optimisation. Most of them consist of groups of interacting variables, which makes them a
  benchmark for linkage learning.

## Releases and issues

The plugins are released together with EvoAl, with the same version: the release `2027.4.0` of the
benchmark suites is for EvoAl 2027.4.0. The first release comes with EvoAl 2027.4.0. A release on
[GitHub](https://github.com/EvoAlOSS/evoal-benchmark-suites/releases) holds the archive
`evoal-benchmark-suites-<version>.zip` with the folder `evoal/`. Copy its content into the installation
of the same EvoAl version and update its licence files:

```shell
unzip evoal-benchmark-suites-2027.4.0.zip
cp -r evoal/* "$EVOAL_HOME"/
bash "$EVOAL_HOME"/bin/evoal-credits.sh release-files "$EVOAL_HOME"
```

Report bugs and questions as [issues on GitHub](https://github.com/EvoAlOSS/evoal-benchmark-suites/issues).
The repository on GitHub is a copy of the branches `develop` (the current development) and `release`
(the state the next release is made from) of the EvoAl team's internal project. The issue and merge
request numbers in the commit messages are those of the internal project. `CONTRIBUTING.md` describes
how pull requests are taken over.

## Repository layout

| Folder | Content |
| --- | --- |
| `src/pom.xml` | Builds all modules. Its version is the version of EvoAl the plugins are built against (`${revision}`, see `.mvn/maven.config`). |
| `src/de.evoal.benchmark.lsgo` | Plugin with the CEC 2013 LSGO functions (see its [README](src/de.evoal.benchmark.lsgo/README.md)). |
| `src/de.evoal.benchmark.coco` | Plugin with the BBOB functions of COCO and the COCO experiment (see its [README](src/de.evoal.benchmark.coco/README.md)). |
| `src/de.evoal.benchmark.coco.binding` | Java binding of COCO with COCO's C code and the native library for Linux x86_64, Linux arm64 and macOS arm64 (see its [README](src/de.evoal.benchmark.coco.binding/README.md)). |
| `ci/create-release.sh` | Assembles the plugins in the layout of an EvoAl release. |
| `ci/` | The scripts of the pipeline: release archive with checked file modes (`create-archive.sh`), smoke test, GitHub release, Git LFS copy, version of a tag, merge of `develop` into `release`. |

## How to build

The build needs Java 25, Maven and [Git LFS](https://git-lfs.com), which stores the data of the LSGO
plugin and the committed macOS library of the COCO binding. Install it before cloning, or run
`git lfs install` and `git lfs pull` in an existing clone.

The plugins are built against the EvoAl version in `.mvn/maven.config` (`-Drevision`, on `develop` the
snapshot of evoal-core's `develop`). Maven gets EvoAl, also its
snapshots, from the package registry of evoal-core on GitLab, which the poms name. The code of
[evoal-core](https://github.com/EvoAlOSS/evoal-core) is on GitHub.
To build against changes of EvoAl that are not in the registry yet, install EvoAl into the local Maven
repository with the following command in a clone of evoal-core.
`flatten:flatten` replaces the version variables in the installed poms. Without it, the plugins cannot
resolve them. `-DskipTests` leaves out EvoAl's unit tests, which need `EVOAL_LANG_HOME` (see below) as
well. If evoal-core has another version than the plugins, add `-Drevision=` with the version of
`.mvn/maven.config` to the command.

```shell
(cd src/evoal && mvn -DskipTests flatten:flatten install)
```

Then build the plugins without `-U`, which would replace the installed snapshot with a newer one of
the registry. The
[developer documentation](https://evoal.de/docs/developer/documentation/getting-started/)
of EvoAl describes its build.

The COCO binding needs the native library of the platform, Linux x86_64, Linux arm64 or macOS arm64. On macOS
arm64, `use-prebuilt.sh` copies the committed library into place, without a compiler:

```shell
src/de.evoal.benchmark.coco.binding/native/use-prebuilt.sh
```

It refuses the committed library if the native sources changed since it was built. It also keeps a
library that is already in place, e.g. from an earlier `build-native.sh`. On Linux, and on macOS after
a change of the native sources, `build-native.sh` builds the library instead (needs a C compiler and a
JDK, on macOS the Xcode command line tools). `build-native.sh linux-aarch64` cross-compiles the
library for Linux arm64 on Linux x86_64 (see the binding's README):

```shell
src/de.evoal.benchmark.coco.binding/native/build-native.sh
```

The integration tests run EvoAl with the plugins, and a run reads its configuration through
`evoal-lang`, which EvoAl starts with Node.js. EvoAl's Maven artifacts have neither, so the
environment variable `EVOAL_LANG_HOME` names a folder with `node/` and `language-server/` (a relative
folder is resolved against the folder in which Maven is started).
For a build against the snapshot of evoal-core's `develop`, `ci/download-evoal-lang.sh <folder>`
downloads both as the pipeline does and prints the absolute path of the folder (its header says from
where, and which token it may need outside the pipeline). When EvoAl is built from source as above,
the variable names the folder `evoal/` that `ci/create-release.sh --with-node` writes in the clone of
evoal-core (its header names the files it needs). An installation of EvoAl for the same platform fits
only a build against its own version. Without the variable, or if its folder has no `node/bin/node`
or no `language-server/evoal-lang.cjs`, every integration test that runs EvoAl fails before EvoAl
starts, with a message that names the variable and its folder.

Then build and test the plugins:

```shell
export EVOAL_LANG_HOME=/absolute/path/to/evoal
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
Docker), Linux arm64 (`binding:native-linux-aarch64`, cross-compiled in Docker) and macOS arm64
(`binding:native-macos`, on a Mac runner, which may fail, and then the library committed in the binding
is used, see its README). `binding:test-linux-aarch64` runs the tests of the binding with the arm64
library on the arm64 group runner (tag `arm64`, protected refs only, runs only at times as it is
started by hand): automatically on tags, by hand on `develop` and `release`, and allowed to fail. It
compiles the modules and runs their tests and the integration tests (`benchmarks:verify`), checks
that COCO's post-processing reads the data of the COCO experiment of the tests (`benchmarks:cocopp`),
assembles the plugins and packs them as the archive of a release (`benchmarks:package`). It runs on
pushes, merge requests, manual runs and tags, and every night (pipeline schedule on `develop`) against
the snapshot of evoal-core's `develop` deployed last, so that a change in EvoAl that breaks the plugins
shows up by the next morning. Maven checks for newer snapshots of EvoAl in every run (`-U`). Before
Maven, `benchmarks:verify` downloads Node.js and `evoal-lang` for the integration tests into the
folder `evoal-lang/` (not kept as an artefact) and sets `EVOAL_LANG_HOME` to it
(`ci/download-evoal-lang.sh`). On `release`, merge requests into it and tags, both come from EvoAl's
package that `benchmarks:smoke-test` also uses (`ci/evoal-package.sh`). Otherwise `evoal-lang` comes
from `evoal-develop/develop/evoal-lang.zip` in evoal-core's package registry and Node.js from
evoal-core's nightly package, so until evoal-core's next nightly merge Node.js can be older than the
version that evoal-core's `develop` pins. evoal-core's `evoal:release` uploads the zip on every push to
`develop` right after the deploy of the snapshot (evoal-core's `ci/upload-evoal-lang.sh`), so `evoal-lang` and
the snapshot normally come from the same state. A deploy of evoal-core between the download and
Maven's resolution of the snapshot can mix two states. The suites depend on this path: if evoal-core
stops the upload or moves the zip, `benchmarks:verify` fails. The job log shows the source, the
commit, version and pipeline of evoal-core that the zip comes from (its `evoal-develop.txt`) and the
version of Node.js (`node --version`). After Maven, also when it fails,
`ci/compare-evoal-lang-commit.sh` compares the commit of the snapshot (`git.commit.id` of the
core.main jar) with that of the zip and warns in the job log if they differ, naming both: a rerun of
the job usually helps then. The warning does not change the result of the job. Before the download,
`ci/download-evoal-lang-test.sh` tests the script with a stub `curl`. As in evoal-core, the nightly
schedule with `AUTOMATIC_MERGE` merges `develop` into `release` through a merge request (`auto merge`,
`ci/auto-merge-branches.sh`).

`release`, merge requests into it and test tags build against evoal-core's `release` (its registry path
`release`, `ci/change-version-number.sh --registry release`), the branch that evoal-core's nightly
package comes from. This path does not compare the nightly package with the snapshot of evoal-core's
`release`, so a package and a snapshot from two states of evoal-core's `release` go unnoticed. On
`release` and tags, `benchmarks:smoke-test` installs the plugins from the archive into EvoAl's Linux
package (of the tag, otherwise evoal-core's nightly package), as described
in "Releases and issues", checks that the scripts in `bin/` and `examples/` are executable, and runs
`lsgo-linkage-crossover` and a COCO experiment from the installation by their paths
(`ci/smoke-test.sh`). A tag builds against EvoAl's release of the same version and
publishes the release on GitHub (`release:archive`, `release:github`, see "Making a release"). Two
push mirrors of GitLab copy the code of `develop`, `release` and the tags to GitHub over SSH, one to
the public copy and one to the scratch repository (see "Making a release"). `github:lfs` copies their
Git LFS objects, which the mirrors do not transfer and without which GitHub refuses the mirrors' push:
those of `develop`, `release` and release tags to both repositories, those of a test tag to the
scratch repository. GitLab retries a mirror whose push GitHub refused, and "Update now" (Settings, Repository,
Mirroring repositories) updates it at once after the job has pushed the objects. `benchmarks:verify`
tests the script of `github:lfs` with a stub `git` (`ci/push-lfs-to-github-test.sh`), as the job runs
only on `develop`, `release` and tags.

Only `benchmarks:verify` caches the local Maven repository, `binding:test-linux-aarch64` runs Maven for
the binding only. Both require the native library of the COCO binding
(`-Devoal.coco.library.required=true`): without it, the tests of the binding fail and name the missing
library.

`benchmarks:cocopp` installs `cocopp`, its packages and the tools that build it at the versions of
`ci/cocopp-requirements.txt`, so that a new release of `cocopp`, `matplotlib`, `numpy` or `setuptools` does
not change the job unnoticed. The image
follows Python 3.12. The file says how to update the versions, e.g. after a new COCO version.

`benchmarks:package` packs the archive in every pipeline (`ci/create-archive.sh`), named after the tag
or the branch, so that a wrong file mode shows before a tag. `jar` stores no file modes, so the job
installs `zip` and packs with fixed modes: folders and executables 755, other files 644. It fails if a
script (`*.sh`) is not `-rwxr-xr-x` or an entry is writable for group or others, e.g. a script that
lost its execute bit in git. The check follows the one of evoal-core's packages
(`ci/create-and-upload-release.sh`). The examples call EvoAl's launchers directly, so that their
shebang chooses bash, and need the executable scripts of EvoAl 2027.4.0 or later.

The artefacts expire after 30 days, also the folder `evoal/` and the archive of `benchmarks:package`.
GitLab keeps the artefacts of the latest successful pipeline of every branch longer (project setting
"Keep artifacts from most recent successful jobs"), so the newest `evoal/` of `develop` stays
available. The archive of a release does not expire (`release:archive`).

## Updating COCO, LSGO and EvoAl

The steps are in order, each with what to check before the next one. The commands run in the root
of the repository. The READMEs of the modules have the details.

### A new COCO release

1. **C sources.** `src/de.evoal.benchmark.coco.binding/native/update-coco.sh <tag>` (e.g. `v2.8.4`)
   replaces COCO's files in `src/main/c` of the binding completely with those of
   [numbbo/coco-experiment](https://github.com/numbbo/coco-experiment) (`coco.c` without COCO's runtime
   `coco_runtime_c.c`). It bundles them with the definitions of COCO's build script
   `scripts/fabricate` and fails if fabricate no longer has the names it calls (then adapt the script
   to fabricate) or if COCO's version is not the tag's. Run it twice: the second run changes nothing.
   The files `evoal_*` are the binding's own code and stay, so `src/main/c` must
   not hold changes of COCO's files: a fix of COCO's code goes upstream or into the binding's files.
   - **Runtime.** Compare `src/coco_runtime_c.c` of the release with the version that
     `evoal_coco_runtime.c` names and take its changes over (the binding's runtime replaces it).
   - **JNI functions.** Check the diff of `de_evoal_benchmark_coco_binding_CocoJNI.c` for new,
     removed or changed JNI functions and compare them with the natives of `CocoJNI.java` and
     `evoal_jni_extensions.c`. Every JNI function of COCO needs its rename and `#undef` in
     `evoal_jni.c` and exactly one guard, in `evoal_jni.c` or, where the binding has its own version,
     in `evoal_jni_extensions.c` (`build-native.sh` fails otherwise). A new native needs its
     declaration in `CocoJNI.java` (the export check of `build-native.sh` fails otherwise). COCO's JNI
     code must not hold `Get*Critical` regions around calls to COCO, as a COCO error would leave them
     open.
   - **Extensions.** They hold the string-releasing `evoalGetSuite`, `evoalGetObserver` and
     `evoalSetLogLevel` (if COCO's versions change, these follow) and `JNI_OnLoad` (fails to link if
     COCO's JNI code gets its own).
   - **Suite.** The guard of `cocoSuiteGetNextProblem` in `evoal_jni.c` clears
     `suite->current_problem` after an error: check that `coco_suite_get_next_problem` still frees
     the current problem before it creates the next one.
2. **Java classes of the binding.** The script does not update them. They come from COCO's Java
   example (`build/java` of the release) but are changed: package, loader with
   `evoal.coco.library`, `CocoPlatform`, the null check of `Suite`, the order in
   `Benchmark.finalizeBenchmark`, the ownership and closing of `Suite`, `Problem` and `Observer`, the
   `evoal` natives, no `Timing`, and they follow EvoAl's coding guideline (formatting, members
   sorted by name, Javadoc). Merge the changes of the release into them method by method instead of
   copying over them: a line diff against COCO's classes does not show them. A new class that
   `CocoJNI.java` needs goes into the `META-INF/native-sources` includes of the binding's `pom.xml`,
   and into `native/sources-sha256.sh` if it has natives.
3. **Input checks.** `CocoSuites` and `CocoObservers` of the COCO plugin reject the inputs on which
   COCO would fail or write beyond its buffers. They mirror COCO's internals, so check them against
   the new `coco.c`: the suites and their dimensions, the year rule of `bbob`, the option keys of the
   suite and the observer (also the keys of the observer `bbob`), the buffer sizes, the length limit of
   the option strings (`coco_strdupf` in `coco_option_keys`), `COCO_MAX_INSTANCES` and the suffixes
   `-0001` to `-9998` of `coco_create_unique_directory`. The run numbers of the experiment (`CocoRunNumbers`) parse the
   problem id `bbob_f<function>_i<instance>_d<dimension>` of the suite `bbob` (`problem_id_template`
   in `coco.c`): check the format, and that the years of `suite_bbob_get_instances_by_year` stay at
   instance numbers up to 999.
4. **Build and tests.** `src/de.evoal.benchmark.coco.binding/native/build-native.sh` (it checks the
   library: file format, exports, no fused multiply-add on arm64, and it prints the glibc version that a
   Linux library needs, which the binding's README names) and `native/check-library-test.sh` (it tests
   these checks and the guard check `native/check-guards.sh`), then
   `mvn -f src/pom.xml clean verify -Devoal.coco.library.required=true` (as in the pipeline, the tests
   of the binding then fail instead of skipping without the library). All tests pass, among them
   `CocoBindingTest`, `CocoExceptionTest`, `BbobValuesTest`, `CocoFunctionIT`, `CocoExperimentIT`,
   `CocoExperimentLocaleIT`, `CocoRunNumbersTest` and `CocoExperimentRunNumbersIT` (the problem ids).
   If COCO changed the BBOB functions, regenerate the values of `BbobValuesTest` on Linux x86_64
   (`BbobValues`, see the binding's README).
5. **Version and licence.** The COCO version in `src/main/resources/META-INF/evoal/credits.json` of
   the COCO plugin, in the binding's README, in the comment of `evoal_coco_runtime.c`, in the header
   of `bbob-values.txt` and in the usage line of `update-coco.sh`. If COCO's
   licence or its exceptions changed, the binding's `LICENSE` and the credits as well.
6. **Post-processing.** The `cocopp` of the release in `ci/cocopp-requirements.txt` (a new data format
   needs it), resolved as the file describes, and its version in the README of the COCO plugin.
   `cocopp` reads the data of the integration tests.
7. **Pipeline.** `binding:native-linux` and `binding:native-linux-aarch64` build the Linux libraries
   (the jobs print the glibc version they need), `benchmarks:verify` is green and `benchmarks:cocopp`
   post-processes the data.
8. **arm64.** The tests of the binding with the library of `binding:native-linux-aarch64` on Linux
   arm64: start `binding:test-linux-aarch64` on the arm64 group runner, or run them in a `linux/arm64`
   container (on a Mac with Apple silicon, Docker runs it natively) with the library from the job's
   artefact:

   ```shell
   docker run --rm --platform linux/arm64 -v "$PWD:/w" -w /w maven:3.9.12-eclipse-temurin-25 \
       mvn -f src/de.evoal.benchmark.coco.binding/pom.xml -Devoal.coco.library.required=true verify
   ```

   The binding alone needs no package of EvoAl's registry. `BbobValuesTest` then compares the arm64
   library with the values of the Linux x86_64 library.
9. **macOS library.** `src/de.evoal.benchmark.coco.binding/native/update-prebuilt.sh` on a Mac as the
   last step, after every other change of `src/main/c`, `CocoJNI.java` or `build-native.sh` (also after
   review fixes): `benchmarks:verify` uses the committed library only if its hash fits the sources.
   Commit `libCocoJNI.dylib` (Git LFS), `SOURCES.sha256` and `LIBRARY.sha256` together with the
   sources.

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
   passes. The command also runs the integration tests, which need `EVOAL_LANG_HOME` (see "How to
   build").

   ```shell
   src/de.evoal.benchmark.lsgo/reference/create-reference-values.sh lsgo_2013_benchmarks.zip \
       src/de.evoal.benchmark.lsgo/src/test/resources/de/evoal/benchmark/lsgo/reference-values.csv
   mvn -f src/pom.xml verify -pl de.evoal.benchmark.lsgo -am
   ```

### A new EvoAl version

A release of EvoAl does not change `develop`: its tag builds against the release (see "Making a
release"). These steps are for a new snapshot of evoal-core's `develop`, e.g. after a release.

1. **Version.** `ci/change-version-number.sh <version>` with the new snapshot version sets it in
   `.mvn/maven.config` and in the parent `de.evoal:core.plugin` of the COCO and LSGO plugins, which
   Maven cannot take from a property. `git grep` of the old version finds no place left.
2. **Model namespace.** If EvoAl's model namespace changed (`de.evoal.models.v<year><month>`), the
   imports in the Java files that use it.
3. **Changed outputs.** If EvoAl changed its outputs (e.g. the ids of individuals), the regression
   references of the LSGO examples change:
   `mvn -U -f src/pom.xml verify -pl de.evoal.benchmark.lsgo -am -Devoal.regressions.update=true`
   with `EVOAL_LANG_HOME` set to Node.js and `evoal-lang` of the new snapshot (see "How to build"), as
   the references come from the integration tests. Check the diff of
   `src/de.evoal.benchmark.lsgo/src/main/examples/*/expected/` and commit it.
4. **Build and pipeline.** `mvn -U -f src/pom.xml clean verify` with `EVOAL_LANG_HOME` set to Node.js
   and `evoal-lang` of the new snapshot (see "How to build") and the pipeline pass.

## Making a release

The benchmark suites are released in EvoAl's release train: all packages of EvoAl at once, with the
same version, twice a year. There are no releases of the suites alone. A fix between two releases comes
with the next one, or with a patch release of the whole train (e.g. `2027.4.1`).

1. **Before.** `release` holds the state to release (the nightly merge of `develop`, or a merge request
   by hand), and its pipeline, with the smoke test, is green. On a Mac (the Mac runners fail, so no
   pipeline loads the committed macOS library): in a checkout of `release` with Git LFS, remove the
   binding's library folder (`src/main/resources/de/evoal/benchmark/coco/binding/lib`), run
   `native/use-prebuilt.sh` of the binding, then
   `mvn -f src/pom.xml verify -Devoal.coco.library.required=true`. The binding's tests, among them
   `BbobValuesTest` (the values of the macOS library against those of the Linux library), must run and
   pass.
2. **EvoAl.** evoal-core is tagged `<version>` (e.g. `2027.4.0`), and its tag pipeline has deployed
   EvoAl to the registry path of the tag and published its packages.
3. **Tag.** Tag the head of `release` with the same `<version>`. The tag must be protected (the
   protected CI variables of the release are visible only to protected tags, the rule `20*` covers
   them). Its pipeline sets the version and the registry path of the tag (`ci/change-version-number.sh`),
   builds and tests against EvoAl's release, runs the smoke test with EvoAl's package of the tag, packs
   the archive and publishes the GitHub release (`ci/github-release.py`): a draft with the release notes
   of GitLab's changelog API (the `Changelog:` trailers since the previous tag), the archive, then
   published.
4. **Check.** The GitHub release has the archive and the notes, the tag on GitHub points to the
   tag's commit, and the archive installs as described in "Releases and issues". A failed release job
   can be retried: it updates the release and replaces the archive.
5. **After.** When evoal-core's `develop` moves to its next snapshot, `develop` follows (see "A new
   EvoAl version").

To build the sources of a release, run `ci/change-version-number.sh <version>` in a checkout of its
tag (the tag keeps the snapshot of `develop` in its files), then build as described in "How to build".

A test tag `<version>-test.<n>` (e.g. `2027.4.0-test.1`) runs the release path before EvoAl's release
exists, against evoal-core's `release` and its nightly package, and publishes a pre-release to the
private scratch repository `GITHUB_TEST_REPOSITORY`, not to the public copy. Both push mirrors copy the
test tag, so it reaches the public copy as well. Delete it on GitLab (the API, a protected tag cannot be
deleted by a push) and on both GitHub repositories afterwards. The scratch repository also gets
`develop` and `release` with their Git LFS objects, so its mirror works between test tags.

The pipeline needs these CI variables of the project: `GITHUB_REPOSITORY` and `GITHUB_TEST_REPOSITORY`
(the public copy and the scratch repository), `GITHUB_TOKEN` (a fine-grained token with contents read
and write on these two repositories only, masked and protected) for the Git LFS objects and the
releases, and `PROJECT_ACCESS_TOKEN` (scope `api`, role Maintainer) for the release notes and the
nightly merge of `develop` into `release`.

## Licences

The plugins are licensed under the Apache License 2.0 (see `LICENSE.md`), like EvoAl. The binding
contains the C code of COCO, which is distributed under the 3-clause BSD licence (see
`src/de.evoal.benchmark.coco.binding/LICENSE`), except for two parts inside it: SciPy's `brentq`
(3-clause BSD licence) and libavl (GNU Lesser General Public License 3.0 or later). The LSGO plugin contains the data of the benchmark
and a port of its code, which are distributed under the Simplified BSD License (see
`src/de.evoal.benchmark.lsgo/src/main/resources/META-INF/LICENSE-CEC2013-LSGO.txt`). Every plugin lists the libraries it ships
and the papers to cite in its credits files (`src/main/resources/META-INF/evoal/`). Once a plugin
is installed, `bin/evoal-credits.sh` shows them.
