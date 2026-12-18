# CEC 2013 LSGO

The plugin `benchmark.lsgo` offers the 15 functions of the CEC 2013 special session on
large-scale global optimisation as the optimisation function `'lsgo-function'` of a problem:

```
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.benchmark.lsgo.optimisation';

...
    specify problem 'lsgo-f1' {
        search for data 'x:0', data 'x:1', ..., data 'x:999'

        map with 'lsgo-function' {
            function := 1;
        }

        and minimise data 'y:0'
    }
```

The problem searches for the variables x_1 to x_D of the function in this order (D = 1000, 905 for
f13 and f14) and minimises the value of the function, which is 0 at the optimum. The function does
not check the bounds of the variables. The search space states them (f2, f5, f9: [-5, 5], f3,
f6, f10: [-32, 32], all others: [-100, 100]).

| Functions | Structure | Base functions |
| --- | --- | --- |
| f1–f3 | fully separable | elliptic, Rastrigin, Ackley |
| f4–f7 | seven rotated subcomponents and the remaining, separable variables | elliptic, Rastrigin, Ackley, Schwefel |
| f8–f11 | 20 rotated subcomponents | elliptic, Rastrigin, Ackley, Schwefel |
| f12–f14 | overlapping: f12 Rosenbrock, f13 and f14 20 subcomponents that share 5 variables with their neighbours (f13 with the same shift, f14 with a different one) | Rosenbrock, Schwefel |
| f15 | fully non-separable | Schwefel |

The functions are defined in X. Li, K. Tang, M. N. Omidvar, Z. Yang, K. Qin: *Benchmark Functions
for the CEC'2013 Special Session and Competition on Large-Scale Global Optimization*, RMIT
University, 2013. Please cite this report if you use the functions. `bin/evoal-credits.sh` lists
it once the plugin is installed.

## Problem modules

The plugin contains a problem module for every function, so a search only needs an algorithm
configuration. For function n, the DDL module `de.evoal.benchmark.lsgo.f<n>` declares the variables
`'x:0'` to `'x:<D-1>'` with the bounds of the function and the value `'y:0'`. The subcomponents of
interacting variables are building blocks (`'building-block'`, f4–f11, f13, f14), which overlap in f13
and f14. The fully separable functions f1–f3 and the fully non-separable functions f12 and f15 have
none. The OL module `de.evoal.benchmark.lsgo.f<n>` specifies the problem `'lsgo-f<n>'` without
output. The algorithm configuration states its output with `document`:

```
import "definitions" from 'de.evoal.core.math';
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

import "data" from 'de.evoal.benchmark.lsgo.f13';

import "optimisation" from 'de.evoal.benchmark.lsgo.f13';

module 'search' {
    configure 'random-search' for de.evoal.benchmark.lsgo.f13.'lsgo-f13' {
        'samples-per-iteration' := 10;
        'initialisation' := 'random-population' {};
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [ 'iteration-count' { 'maximum-iterations' := 100; } ];

        document := ['best-candidate-so-far' { 'store-search-space' := false; }];
    }
}
```

The build generates the modules from the data of the benchmark
(`de.evoal.benchmark.lsgo.modules.ProblemModuleGenerator` with the templates in `src/main/templates`,
JMustache, during `process-classes`). They are part of the plugin's jar, from which EvoAl resolves the
imports. An evolutionary algorithm lists the features in its chromosomes, i.e. all D features. The
example `lsgo-linkage-crossover` does this with `'linkage-crossover'`.

## Examples

- [`lsgo-linkage-crossover`](src/main/examples/lsgo-linkage-crossover/README.md): the evolutionary
  algorithm with `'linkage-crossover'` on f13, whose building blocks overlap, and how often
  recombination preserves them (`'linkage-statistics'`). The integration tests run it as a regression.

A release contains the examples in `examples/`.

## Implementation

The functions are a Java port of the official code of the benchmark. The order of the operations
and sums is the one of the official C++ code, which the tests compare with. The elementary functions
come from EvoAl's `EvoalMath`, so the values are the same on every platform.

## Data

The functions use the official data of the benchmark: shift vectors, rotation matrices, permutations,
the sizes and weights of the subcomponents, the overlap of f13 and f14 and the bounds. They are in
`src/main/resources/de/evoal/benchmark/lsgo/data/fNN/<variable>.txt`: one line per row, the values of
a row separated by commas, with the names of the MATLAB code (`xopt`, `R25`, `R50`, `R100`, `p`, `s`,
`w`, `m`, `lb`, `ub`). The permutation `p` keeps MATLAB's indices, which start at 1. The files are
stored with Git LFS (3.2 MB). In a checkout without it, they are pointer files and the plugin reports
this when it reads them.

`conversion/convert-lsgo-data.py` converts them from the MATLAB files (`matlab/datafiles/fNN.mat`) of
the official package `lsgo_2013_benchmarks.zip` (SHA-256
`d74adfce7524125ea582932b727c465d2309f449b9c512665255b858e2edfc52`), which is available from the
archived page of the competition
(http://web.archive.org/web/20170913003118/http://goanna.cs.rmit.edu.au/~xiaodong/cec13-lsgo/competition/).
The conversion is exact. It needs Python 3 only:

```shell
conversion/convert-lsgo-data.py lsgo_2013_benchmarks.zip src/main/resources/de/evoal/benchmark/lsgo/data
```

The MATLAB files hold the values in full precision, but the text files of the C++ code round them to
16 digits.

## Reference values

The tests compare the functions with the values of the official C++ code at fixed points
(`src/test/resources/de/evoal/benchmark/lsgo/reference-values.csv`). The points are described in
`reference/reference-values.cpp`. The largest relative difference is 1.3e-13. At the optimum, the
values agree exactly. `reference/create-reference-values.sh` computes the values again: it builds the
C++ code of the package with the converted data (so both use the same data) and runs it. It needs
bash, unzip, Python 3 and a C++ compiler:

```shell
reference/create-reference-values.sh lsgo_2013_benchmarks.zip src/test/resources/de/evoal/benchmark/lsgo/reference-values.csv
```

## Integration tests

After `package`, `mvn verify` runs EvoAl with the plugin (`ProblemModulesIT`). The module path consists
of EvoAl and the plugins of the tests from EvoAl's Maven artifacts (`target/evoal-runtime`) and the
plugin (`target/benchmark.lsgo`). Every run uses the seed 42 and one evaluation thread, and its
working folder is in `target/evoal-runs`.

A run reads its configuration through `evoal-lang`, which EvoAl starts with Node.js. EvoAl's Maven
artifacts have neither, so `mvn verify` needs the environment variable `EVOAL_LANG_HOME` set to a
folder with `node/` and `language-server/` (see "How to build" in the [README](../../README.md) of
the repository, a relative folder is resolved against the folder in which Maven is started). Without
it, or if its folder has no `node/bin/node` or no `language-server/evoal-lang.cjs`, every run fails
before EvoAl starts, with a message that names the variable and its folder.

- Every problem module runs with random search, and the value of every candidate is the value of
  the function at its features.
- Every example in `src/main/examples` (a folder with `search.ol`) must give the output in its
  `expected` folder. `mvn verify -Devoal.regressions.update=true` writes the output of the runs as the
  new references. The `provenance` folder of a run (environment, hashes, configuration copies) is
  neither compared nor written as a reference, since it changes with every build and execution.

## Licence

The MATLAB code and data of the benchmark are Copyright 2013 Mohammad N. Omidvar and Xiaodong Li and
distributed under the Simplified BSD License (`src/main/resources/META-INF/LICENSE-CEC2013-LSGO.txt`,
also in the plugin's jar). The plugin itself is licensed under the Apache License 2.0.
