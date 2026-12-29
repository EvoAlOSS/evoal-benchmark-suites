# COCO (BBOB)

The plugin `benchmark.coco` makes the suites of the [COCO platform](https://github.com/numbbo/coco-experiment)
available in EvoAl, in particular the 24 noiseless functions of BBOB. COCO's own C code evaluates them
(through the binding `coco.binding`), and COCO's observer writes the data that COCO's post-processing
(`cocopp`) compares with the archived results of published algorithms.

Please cite N. Hansen, A. Auger, R. Ros, O. Mersmann, T. Tušar, D. Brockhoff: *COCO: a platform for
comparing continuous optimizers in a black-box setting*, Optimization Methods and Software 36(1), 2021,
and for BBOB N. Hansen, S. Finck, R. Ros, A. Auger: *Real-Parameter Black-Box Optimization Benchmarking
2009: Noiseless Functions Definitions*, INRIA RR-6829, 2009. `bin/evoal-credits.sh` lists both once the
plugin is installed.

## A single problem: 'coco-function'

`'coco-function'` evaluates one problem of a suite, given by its function and instance. Its dimension is
the number of search features, which are the variables x_1 to x_D in the order of `search for`. The
problem modules of the plugin declare the search space of every BBOB dimension
(`de.evoal.benchmark.coco.bbob.d<D>`, D = 2, 3, 5, 10, 20, 40: `'x:0'` to `'x:<D-1>'` in [-5, 5] and
`'y:0'`):

```
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.benchmark.coco.optimisation';

import "data" from 'de.evoal.benchmark.coco.bbob.d5';

module 'search' {
    specify problem 'bbob-f7-d5' {
        search for data 'x:0', data 'x:1', data 'x:2', data 'x:3', data 'x:4'

        map with 'coco-function' {
            function := 7;
            'instance' := 3;
        }

        and minimise data 'y:0'
    }
    ...
}
```

`function` is 1 to 24, the functions of `bbob`, which the validation of the configuration checks.
`'instance'` has no upper limit: the instance number seeds the shift and the rotation of the function.
`instance` is a keyword of EvoAl's languages, so the attribute is written in quotes. COCO's C code is not
known to be thread-safe, so EvoAl evaluates the problem one candidate after another. A single problem
writes no COCO data. That is what the experiment is for. Its COCO suite and problem live in native
memory, and the function frees them at the end of every run (e.g. of every repetition and target point
of `heuristic-search-evaluation`).

The suite has to be `bbob`, and the number of search features one of the BBOB dimensions. EvoAl checks
both before COCO gets them, so the message names the parameter. An error of COCO's C code during a run
fails the run with COCO's message (a `CocoException` of the binding).

## The COCO experiment

The experiment (`bin/evoal-coco-experiment.sh`, main `coco-experiment`) runs one algorithm configuration
per dimension for every problem of the suite in that dimension, in one process with one COCO observer,
so `cocopp` gets the data of the whole experiment in one folder. A configuration is for the problem of
its dimension, `de.evoal.benchmark.coco.bbob.d<D>.'bbob-d<D>'`, which evaluates the problem that the
experiment currently runs. Its budget follows COCO's convention, a multiple of the dimension:

```
import "definitions" from 'de.evoal.core.math';
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

import "data" from 'de.evoal.benchmark.coco.bbob.d10';

import "optimisation" from 'de.evoal.benchmark.coco.bbob.d10';

module 'd10' {
    configure 'random-search' for de.evoal.benchmark.coco.bbob.d10.'bbob-d10' {
        'samples-per-iteration' := 10;
        'initialisation' := 'random-population' {};
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [
            'evaluation-budget' { 'maximum-evaluations' := 1000; 'exhaustion' := 'budget-exhaustion.cut-off'; },
            'iteration-count' { 'maximum-iterations' := 1000000; }
        ];
    }
}
```

```shell
bin/evoal-coco-experiment.sh <folder> d2.ol,d3.ol,d5.ol,d10.ol output -Bcoco:result-folder=random-search
```

Every problem gets one run with its own random numbers (a suite instance that repeats an instance gives it
more runs, see below). There are no restarts. COCO writes its data to `exdata/<result folder>` in the
folder (an existing folder gets `-0001`, `-0002`, … up to `-9998`), EvoAl's statistics go to
`output/<configuration>/<problem id>`. The folder of a configuration is its file name without `.ol`
(`ea.v2.d2.ol` gets `ea.v2.d2`), and two configurations with the same folder are rejected, as are two
configurations of the same dimension.

The configurations of `coco:configurations` get no overrides of EvoAl's parameter `core:override`, which
changes values of the configuration file of a run. With `-Bcore:override` the experiment stops with exit
code 3 and the error `coco-experiment applies no overrides, but core:override is given.` before it reads
anything. A variant of a configuration needs a file of its own.

The run number of a problem, from which EvoAl derives the random numbers of its run with the seed,
follows from the problem: `dimension · 10^6 + function · 10^3 + instance`, e.g. run 5007003 for
function 7, instance 3 in dimension 5. Other filters, another suite instance or another order of the
configurations do not change it. So a single problem can be run again with the random numbers it had
in the experiment: the same seed (`EVOAL_SEED`), the configuration of its dimension, and the suite
options that select it, e.g. `-Bcoco:suite-instance=instances: 3` and
`-Bcoco:suite-options=function_indices: 7`.

A suite instance can run an instance more than once: `year: 2009` is `1-5,1-5,1-5` (three runs per
instance, as in the BBOB 2009 setup), and `instances: 1,1` is valid as well. The runs of an instance
after the first are its repetitions: repetition k adds `k · 10^8` to the run number (105007003 for the
second run of the example) and writes to `output/<configuration>/<problem id>-repetition-<k>`. The
experiment counts the repetitions in the runs it runs, so `instance_indices` that leave out an earlier
run of the instance give a later run a smaller repetition (`year: 2009` with `instance_indices: 6-15`
runs repetitions 0 and 1, not 1 and 2). The parameters:

| Parameter | Meaning | Default |
| --- | --- | --- |
| `-Bcoco:result-folder` | folder below `exdata/`, a name of at most 187 letters, digits, `.`, `_` and `-` | `evoal` |
| `-Bcoco:algorithm-name` | name of the algorithm in COCO's data and `cocopp`'s figures, without `"`, `:` and line breaks | `EvoAl` |
| `-Bcoco:algorithm-info` | description of the algorithm in COCO's data, without `"`, `:` and line breaks | empty |
| `-Bcoco:suite` | COCO suite, only `bbob` | `bbob` |
| `-Bcoco:suite-instance` | `instances: <numbers>` with fewer than 1000 numbers from 1 to 999 (e.g. `instances: 1-15`, the run numbers have three digits for the instance) or `year: <year>` from 2009, at most 219 characters | COCO's default (`year: 2018` in COCO 2.8.4) |
| `-Bcoco:suite-options` | `function_indices: <numbers>` and `instance_indices: <numbers>`, each with fewer than 1000 numbers, e.g. `function_indices: 1-5 instance_indices: 1-3`, at most 204 characters (the experiment sets the dimension) | none |

COCO's C code fails on many invalid inputs with messages that do not name EvoAl's parameters,
copies the parameters into buffers of fixed size, some of which it checks only after writing beyond
them, and ends the process (a failed `assert`) on option strings of 220 characters or more. It also finds its option keys anywhere in its option strings, so a value
must not contain a key of COCO's observer, e.g. `precision_x` or `result_folder`. The experiment
therefore checks these parameters, the dimensions and folders of all configurations and COCO's data
folder `exdata` before COCO starts, and fails with a message that names the parameter. If a run fails, the
experiment still finalises the suite and the observer, so COCO writes the data of the problems that ran.
The data of the failed problem ends with its last evaluation, so the data of a failed experiment is
incomplete. An error of COCO's C code during the runs, e.g. a result folder that COCO cannot create,
fails the experiment with "The COCO experiment failed." and COCO's message in its causes (a
`CocoException` of the binding) instead of ending the process, and the experiment finalises the suite
and the observer as for every failure. A full disk mostly goes unnoticed, as COCO does not check its
writes. A failed `assert` of COCO's code still ends the process.

COCO writes its numbers with a decimal point in every locale of the process: the binding sets the C
library's `LC_NUMERIC` to `"C"` (without it, a German locale would give decimal commas, which `cocopp`
cannot read).

`cocopp` (Python, `pip install cocopp`) post-processes the data:

```shell
python -m cocopp exdata/random-search
```

The pipeline does this with the data of the integration test (job `benchmarks:cocopp`), with `cocopp`
2.9.4 and the versions of its packages in `ci/cocopp-requirements.txt` of the repository.

[IOHanalyzer](https://iohprofiler.github.io/IOHanalyzer/) (R package or web app) reads the same
folder as COCO/BBOB data and shows fixed-target and fixed-budget views, ERT and ECDFs. Its reader
recognises COCO data by the first line of the `.dat` files (`% f evaluations …`), which the files
written here have. It reads only the first five columns, so the search points are not shown, and
the COCO data carries no algorithm parameters for IOHanalyzer's parameter views. This is checked
against IOHanalyzer's documentation and reader code, not with an import of this plugin's data.

## Examples

- [`coco-experiment`](src/main/examples/coco-experiment/README.md): random search and an
  evolutionary algorithm on the BBOB suite in dimensions 2, 3 and 5, compared with `cocopp`.
  The integration tests run its configurations on one problem.
- [`coco-cma-es`](src/main/examples/coco-cma-es/README.md): EvoAl's CMA-ES (BIPOP, IPOP, and
  IPOP with a diagonal covariance matrix) on the BBOB suite in dimensions 2, 3, 5 and 10,
  compared with the archived CMA-ES entries of COCO. The README documents the result and the
  causes of the differences (evoal-core#317). The integration tests run its configurations on
  one problem.

A release contains the examples in `examples/`.

## Tests

`mvn verify` runs, after `package`, EvoAl with the plugin (the tests need `EVOAL_LANG_HOME` set to a
folder with Node.js and `evoal-lang`, as for the LSGO plugin): random search on BBOB
problems from 2 to 40 dimensions with `'coco-function'`, whose values must be those of COCO at the
candidates, and an experiment in dimensions 2 and 3 (functions 1 and 2, instances 1 and 2) whose COCO
data must contain every problem with the budget of evaluations. Further tests check that invalid inputs
fail with EvoAl's message, which names the parameter, instead of COCO's own, and that COCO's data
contains the problem of a run that failed (`CocoExperimentCleanUpIT`, with COCO's C code and a run that
fails after some evaluations). The same test replaces COCO's result folder by a file after the first
problem, so that the experiment fails with COCO's error instead of ending the JVM.
`CocoRunNumbersTest` and `CocoExperimentRunNumbersIT` check that the run number of a problem follows from
its problem id, also with other filters, another order of the configurations and repeated instances.
`CocoExperimentLocaleIT` runs an experiment under `de_DE.UTF-8` and checks the decimal points of COCO's
data. It skips without the locale, unless `-Devoal.coco.locale.required=true`
(set in the pipeline, which installs the locale).

## Licence

The plugin is licensed under the Apache License 2.0, and COCO's code in the binding under the 3-clause
BSD licence, except for SciPy's `brentq` (3-clause BSD licence) and libavl (GNU Lesser General Public
License 3.0 or later) inside it. `bin/evoal-credits.sh` lists them with their copyright notices.
