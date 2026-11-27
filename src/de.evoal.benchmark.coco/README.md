# COCO (BBOB)

The plugin `benchmark.coco` makes the suites of the [COCO platform](https://github.com/numbbo/coco)
available in EvoAl, in particular the 24 noiseless functions of BBOB. COCO's own C code evaluates them
(through the binding `coco.binding`), and COCO's observer writes the data that COCO's post-processing
(`cocopp`) compares with the archived results of published algorithms.

Please cite N. Hansen, A. Auger, R. Ros, O. Mersmann, T. Tušar, D. Brockhoff: *COCO: a platform for
comparing continuous optimizers in a black-box setting*, Optimization Methods and Software 36(1), 2021,
and for BBOB N. Hansen, S. Finck, R. Ros, A. Auger: *Real-Parameter Black-Box Optimization Benchmarking
2009: Noiseless Functions Definitions*, INRIA RR-6829, 2009; `bin/evoal-credits.sh` lists both once the
plugin is installed.

## A single problem: 'coco-function'

`'coco-function'` evaluates one problem of a suite, given by its function and instance; its dimension is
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

`instance` is a keyword of EvoAl's languages, so the attribute is written in quotes. COCO's C code is not
known to be thread-safe, so EvoAl evaluates the problem one candidate after another. A single problem
writes no COCO data; that is what the experiment is for.

## The COCO experiment

The experiment (`bin/evoal-coco-experiment.sh`, main `coco-experiment`) runs one algorithm configuration
per dimension for every problem of the suite in that dimension, in one process with one COCO observer,
so `cocopp` gets the data of the whole experiment in one folder. A configuration is for the problem of
its dimension, `de.evoal.benchmark.coco.bbob.d<D>.'bbob-d<D>'`, which evaluates the problem that the
experiment currently runs; its budget follows COCO's convention, a multiple of the dimension:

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

Every problem gets one run with its own random numbers (run 0, 1, 2, …); there are no restarts.
COCO writes its data to `exdata/<result folder>` in the folder (an existing folder gets `_001`,
`_002`, …), EvoAl's statistics go to `output/<configuration>/<problem id>`. The parameters:

| Parameter | Meaning | Default |
| --- | --- | --- |
| `-Bcoco:result-folder` | folder below `exdata/` | `evoal` |
| `-Bcoco:algorithm-name` | name of the algorithm in COCO's data and `cocopp`'s figures | `EvoAl` |
| `-Bcoco:algorithm-info` | description of the algorithm | empty |
| `-Bcoco:suite` | COCO suite | `bbob` |
| `-Bcoco:suite-instance` | instances, e.g. `instances: 1-15` or `year: 2009` | COCO's default |
| `-Bcoco:suite-options` | further suite options, e.g. `function_indices: 1-5` | none |

`cocopp` (Python, `pip install cocopp`) post-processes the data:

```shell
python -m cocopp exdata/random-search
```

The pipeline does this with the data of the integration test (job `benchmarks:cocopp`).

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
  compared with the archived CMA-ES entries of COCO; the README documents the result and the
  causes of the differences (evoal-core#317). The integration tests run its configurations on
  one problem.

A release contains the examples in `examples/`.

## Tests

`mvn verify` runs, after `package`, EvoAl with the plugin (as for the LSGO plugin): random search on BBOB
problems from 2 to 40 dimensions with `'coco-function'`, whose values must be those of COCO at the
candidates, and an experiment in dimensions 2 and 3 (functions 1 and 2, instances 1 and 2) whose COCO
data must contain every problem with the budget of evaluations.

## Licence

The plugin is licensed under the Apache License 2.0; COCO's code in the binding under the 3-clause BSD
licence, except for SciPy's `brentq` (3-clause BSD licence) and libavl (GNU Lesser General Public License
3.0 or later) inside it. `bin/evoal-credits.sh` lists them with their copyright notices.
