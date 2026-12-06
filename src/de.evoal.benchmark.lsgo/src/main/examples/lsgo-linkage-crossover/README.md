# Linkage crossover on CEC 2013 LSGO f13

## What it shows

The CEC 2013 LSGO function f13 has 905 variables. They form 20 subcomponents of interacting
variables, and neighbouring subcomponents share 5 variables (overlapping subcomponents). An
ordinary crossover cuts such groups apart, but `'linkage-crossover'` keeps every group together, so
a child gets all variables of a group from one parent.

The plugin's problem module `de.evoal.benchmark.lsgo.f13` declares the subcomponents as building
blocks (`'building-block'([data 'x:…', …])` in its DDL). The configuration only imports the
module and its problem `'lsgo-f13'` and configures the evolutionary algorithm for it. It writes
no problem of its own.

## Files

- `search.ol`: the configuration of the evolutionary algorithm (EA):
  - a population of 10 and 10 children per generation, 5 generations, so the example runs in
    seconds. The values are far from the optimum 0.
  - one double chromosome with all 905 features (`'x:0'` to `'x:904'`). An EA lists the
    features of its chromosomes explicitly.
  - `'linkage-crossover'` wraps a uniform crossover, which exchanges every gene with
    probability 0.5. Without the wrapper, a child would almost never get a whole subcomponent
    from one parent.
  - `document := [... 'linkage-statistics' {}]` records how often recombination preserves every
    building block.

## Run

```sh
./01-run-search.sh
```

The output is written to `output/search/`. The run is random. `EVOAL_SEED=42 EVOAL_THREADS=1`
repeats the run of the plugin's integration tests, which compare the output with references.

## What to look at

- `output/search/linkage-statistics.csv`: one row per generation and, per building block n,
  - `children-building-block-n`: the children whose parents the block applies to,
  - `preserved-building-block-n` and `rate-building-block-n`: how many of them got all
    variables of the block from one parent (after `'linkage-crossover'`),
  - `preserved-before-building-block-n` and `rate-before-building-block-n`: the same for the
    uniform crossover alone, before the linkage step.

  The rate is 1.0 for every block in every generation. Before the linkage step it is lower: the
  uniform crossover cuts a block (25 to 100 variables) apart, unless the crossover is skipped
  (probability 0.1) or both parents carry the same values in the block, which every crossover
  preserves. The linkage step repairs every cut block. The rate before it varies between the
  generations, it is higher when the parents of the small population share more blocks.
- `output/search/best-candidate-so-far.csv`: the best value of f13 so far.

## Try next

- Remove the wrapper
  (`recombination := [ 'uniform-crossover' { probability := 0.9; 'swap-probability' := 0.5; } ];`):
  the rate is then the rate before the linkage step.
- Use a function with non-overlapping subcomponents, e.g. f8 (`de.evoal.benchmark.lsgo.f8`,
  1000 variables): list `'x:0'` to `'x:999'` in the chromosome.
- Run more generations (`'maximum-iterations'`) and a larger population and compare the best
  values with and without the wrapper.

The README of the plugin describes the functions and their problem modules, and the README of the
EA plugin (`de.evoal.optimisation.ea`) describes `'linkage-crossover'` and the linkage
statistics.
