# COCO experiment: random search and an evolutionary algorithm on BBOB

## What it shows

COCO compares optimisers on its benchmark suites by the number of function evaluations they
need to reach a target value. An experiment runs an algorithm on every problem of a suite: here
the 24 noiseless BBOB functions with COCO's 15 default instances in the dimensions 2, 3 and 5,
1080 problems. COCO's observer writes the data, and COCO's post-processing (`cocopp`) turns them
into figures and tables, also in comparison with the archived results of published algorithms.

The example runs two experiments, random search and an evolutionary algorithm (EA), and compares
them with `cocopp`. Each gets a budget of 100 * D evaluations per problem; real experiments use
far more, e.g. 10^4 * D.

## Files

The experiment needs one algorithm configuration per dimension. A configuration imports the
plugin's problem of the dimension (`de.evoal.benchmark.coco.bbob.d<D>.'bbob-d<D>'`), which
evaluates the problem that the experiment currently runs.

- `random-search-d2.ol`, `random-search-d3.ol`, `random-search-d5.ol`: random search with 10
  samples per iteration.
- `ea-d2.ol`, `ea-d3.ol`, `ea-d5.ol`: a (20 + 20) EA with one double chromosome of the D
  variables, simulated binary crossover (probability 0.9) and polynomial mutation (every gene
  with probability 1/D), binary tournaments and an elite of 2.
- Both stop at the budget (`'evaluation-budget'` with `'budget-exhaustion.cut-off'`), so COCO
  counts exactly 100 * D evaluations per problem.
- `01-run-experiment.sh` runs both experiments (`bin/evoal-coco-experiment.sh`, about 10
  seconds), `02-post-process.sh` runs `cocopp` (about a minute).

## Run

```sh
./01-run-experiment.sh
pip install cocopp
./02-post-process.sh
```

COCO writes the data to `exdata/random-search` and `exdata/ea` (a second run gets
`exdata/random-search_001` etc.; delete `exdata/` before running again, or the post-processing
reads the first run). Further arguments of `01-run-experiment.sh` go to both experiments, e.g.
`-Bcoco:suite-options="function_indices: 1-5"` for the first five functions only. The run is
random; `EVOAL_SEED=42 ./01-run-experiment.sh` repeats a run.

## What to look at

Open `ppdata/index.html` in a browser:

- the empirical cumulative distribution functions (ECDF) of the runtimes: the fraction of
  targets that an algorithm reached after a number of evaluations, over all functions and per
  group of functions (separable, ill-conditioned, multi-modal, …). The higher a curve, the
  better;
- per function, the expected running time to reach each target.

With 100 * D evaluations, the EA gets closer to the optimum than random search on almost all
functions: in a test run, its median final distance
to the optimum over the 15 instances was smaller on 69 of the 72 pairs of function and dimension.

## Try next

- Add the best algorithm of BBOB 2009 from COCO's archive: `python3 -m cocopp -o ppdata
  exdata/random-search exdata/ea bbob/2009/BIPOP-CMA-ES`.
- Increase the budget (`'maximum-evaluations'`) and add the dimensions 10 and 20
  (`de.evoal.benchmark.coco.bbob.d10`, `…d20`).
- Change the EA, e.g. a larger population or `'gaussian-mutation'`, and compare the experiments.

The README of the plugin describes `'coco-function'`, the experiment and its parameters.
