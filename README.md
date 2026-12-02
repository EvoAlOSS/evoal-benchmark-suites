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

## Status

The plugins are being ported to the current EvoAl in
[evoal-benchmark-suites#1](https://gitlab.informatik.uni-bremen.de/evoal/source/evoal-benchmark-suites/-/issues/1).
The build contains the CEC 2013 LSGO plugin (`de.evoal.benchmark.lsgo`), the COCO plugin
(`de.evoal.benchmark.coco`) and the Java binding of COCO (`de.evoal.benchmark.coco.binding`).

## Repository layout

| Folder | Content |
| --- | --- |
| `src/pom.xml` | Builds all modules. Its version is the version of EvoAl the plugins are built against. |
| `src/de.evoal.benchmark.lsgo` | Plugin with the CEC 2013 LSGO functions (see its [README](src/de.evoal.benchmark.lsgo/README.md)). |
| `src/de.evoal.benchmark.coco` | Plugin with the BBOB functions of COCO and the COCO experiment (see its [README](src/de.evoal.benchmark.coco/README.md)). |
| `src/de.evoal.benchmark.coco.binding` | Java binding of COCO with COCO's C code; builds the native library for Linux x86_64 and macOS arm64 (see its [README](src/de.evoal.benchmark.coco.binding/README.md)). |
| `ci/create-release.sh` | Assembles the plugins in the layout of an EvoAl release. |

## How to build

The build needs Java 25, Maven and [Git LFS](https://git-lfs.com), which stores the data of the LSGO
plugin: install it before cloning, or run `git lfs install` and `git lfs pull` in an existing clone.
The plugins are built against the EvoAl version of
`src/pom.xml`; if this is a snapshot version, build and install EvoAl first (see the
[evoal-core](https://gitlab.informatik.uni-bremen.de/evoal/source/evoal-core) repository).

The native library of the COCO binding is not part of the repository: build it for your platform
first (needs a C compiler; Linux x86_64 or macOS arm64):

```shell
src/de.evoal.benchmark.coco.binding/native/build-native.sh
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
Docker) and macOS arm64 (`binding:native-macos`, on a Mac runner; if it fails, the library committed in
the binding is used, see its README), compiles the modules and runs their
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

## Licences

The plugins are licensed under the Apache License 2.0 (see `LICENSE.md`), like EvoAl. The binding
contains the C code of COCO, which is distributed under the 3-clause BSD licence (see
`src/de.evoal.benchmark.coco.binding/LICENSE`), except for two parts inside it: SciPy's `brentq`
(3-clause BSD licence) and libavl (GNU Lesser General Public License 3.0 or later). The LSGO plugin contains the data of the benchmark
and a port of its code, which are distributed under the Simplified BSD License (see
`src/de.evoal.benchmark.lsgo/src/main/resources/META-INF/LICENSE-CEC2013-LSGO.txt`). Every plugin lists the libraries it ships
and the papers to cite in its credits files (`src/main/resources/META-INF/evoal/`); once a plugin
is installed, `bin/evoal-credits.sh` shows them.
