# COCO experiment: EvoAl's CMA-ES compared with the COCO archive

## What it shows

EvoAl's CMA-ES (`'cma-es'`, plugin `optimisation.cma_es`) follows N. Hansen's tutorial. Its
update agrees with pycma, the reference implementation, for the same samples. This example
checks the whole optimiser statistically. It runs three CMA-ES variants on the 24 noiseless BBOB
functions with COCO's 15 default instances in the dimensions 2, 3, 5 and 10. It compares each
variant with the archived entry of the same variant:

| Variant (`exdata/…`) | Covariance matrix | Restarts | Archived entry |
| --- | --- | --- | --- |
| `cma-es-bipop` | full | BIPOP, at most 9 | `bbob/2009/BIPOP-CMA-ES_hansen` |
| `cma-es-ipop` | full | IPOP, at most 9 | `bbob/2010/IPOP-CMA-ES_ros` |
| `sep-cma-es-ipop` | diagonal (sep-CMA-ES) | IPOP, at most 8 | `bbob/2009/IPOP-SEP-CMA-ES_ros` |

Every configuration uses:
- sigma_0 = 2, as the archived entries do
- the default population size, learning rates and termination criteria
- the iteration limit of its archived entry (`'maximum-iterations'`, evoal-core#324):
  100 + 50 (n + 3)^2 / sqrt(lambda) for BIPOP and IPOP, 100 + 300 n sqrt(n / lambda) for
  sep-CMA-ES, computed for every CMA-ES run with its population size
- a budget of 10^4 * D evaluations per problem (`'evaluation-budget'` with cut-off)

## Files

- `cma-es-bipop-d{2,3,5,10}.ol`, `cma-es-ipop-d…`, `sep-cma-es-ipop-d…`: one configuration per
  variant and dimension.
- `01-run-experiments.sh`: runs the three experiments (`bin/evoal-coco-experiment.sh`), 10 to 15
  minutes in total. Further arguments go to all of them, e.g.
  `"-Bcoco:suite-options=function_indices: 1-5"`.
- `02-post-process.sh`: runs `cocopp` for every variant together with its archived entry
  (`ppdata/<variant>`), and for all of them (`ppdata/all`). `cocopp` downloads the archived data
  on first use.
- `03-compare.py`: prints, per variant, dimension and function, the ratio of the expected running
  times (ERT) of EvoAl and the archive for the targets f - f_opt = 10 … 1e-8. It marks the
  differences that `cocopp`'s rank-sum test finds significant at p < 0.05 / 24 (Bonferroni over
  the functions of a dimension): `+` EvoAl better, `-` worse. A summary per function group
  follows.
- `04-pycma-checks.py`: checks with pycma where the differences come from (see the result).

## Run

```sh
EVOAL_SEED=42 ./01-run-experiments.sh
pip install cocopp
./02-post-process.sh
python3 03-compare.py
pip install cma
python3 04-pycma-checks.py
```

COCO writes the data to `exdata/<variant>`. Delete `exdata/` before running again, or a second
run gets `exdata/<variant>-0001`.

## Differences from the archived runs

- **Budget:** 10^4 * D evaluations. The archived runs used far more (BIPOP-CMA-ES up to 10^7 * D
  per run). The comparison is restricted to what both reached: `cocopp` compares runtimes
  where both reached a target and the function values at the smaller budget otherwise.
- **Initial mean:** EvoAl's `'random-population'` draws it in the bounds [-5, 5]^D of the
  BBOB problem modules, but the archived runs drew it in [-4, 4]^D.
- **Bounds:** EvoAl maps samples into [-5, 5]^D (pycma's `BoundTransform`), while the archived
  runs were unbounded. The mapping is the identity in [-4.75, 4.75]. It matters where the
  optimum lies on the boundary, i.e. f5, the linear slope.
- **MaxIter:** the archived runs ended every CMA-ES run after at most
  100 + 50 (n + 3)^2 / sqrt(lambda) iterations, or 100 + 300 n sqrt(n / lambda) for sep-CMA-ES.
  Since #3 the configurations use the same limits (see "The runs of 2026-11-21").
- **Implementations:**
  - The archived entries used cmaes.m 3.30 (BIPOP) and 3.40 (IPOP), whose default parameters
    differ in details from the tutorial (2023) that EvoAl follows.
  - IPOP-SEP-CMA-ES (sepcmaesmod 3.23) used "mixed strategies" in its first restart, and had
    a budget of 10^4 * D.
- **Instances:** BIPOP-CMA-ES 2009 ran three trials on each of the instances 1-5. The others
  and EvoAl ran COCO's instances of their year.

## Result

Run with `EVOAL_SEED=42` (2026-12-03, evoal-core `develop` `579a0163`, 10 minutes on a laptop),
with the run numbers that follow from the problem (evoal-benchmark-suites#14) and the macOS library
built with `-ffp-contract=off` (#11). `03-compare.py` counts per function group and dimension the
functions with a significant difference at some target (`+` EvoAl better, `-` worse):

| BIPOP vs. BIPOP-CMA-ES 2009 | D = 2 | D = 3 | D = 5 | D = 10 |
|---|---|---|---|---|
| separable (f1-f5) | 0+ 1- | 0+ 1- | 0+ 1- | 0+ 2- |
| moderate (f6-f9) | 0+ 0- | 0+ 0- | 0+ 0- | 0+ 2- |
| ill-conditioned (f10-f14) | 0+ 0- | 0+ 0- | 0+ 0- | 0+ 2- |
| multi-modal (f15-f19) | 0+ 1- | 0+ 0- | 0+ 1- | 0+ 3- |
| weakly structured (f20-f24) | 0+ 0- | 0+ 0- | 0+ 0- | 0+ 1- |

| IPOP vs. IPOP-CMA-ES 2010 | D = 2 | D = 3 | D = 5 | D = 10 |
|---|---|---|---|---|
| separable (f1-f5) | 0+ 1- | 0+ 1- | 0+ 2- | 0+ 2- |
| moderate (f6-f9) | 0+ 0- | 0+ 0- | 0+ 0- | 0+ 1- |
| ill-conditioned (f10-f14) | 0+ 0- | 0+ 0- | 0+ 0- | 0+ 3- |
| multi-modal (f15-f19) | 0+ 0- | 0+ 0- | 0+ 0- | 0+ 1- |
| weakly structured (f20-f24) | 0+ 0- | 0+ 0- | 0+ 0- | 0+ 1- |

| sep-CMA-ES vs. IPOP-SEP-CMA-ES 2009 | D = 2 | D = 3 | D = 5 | D = 10 |
|---|---|---|---|---|
| separable (f1-f5) | 0+ 1- | 1+ 1- | 0+ 1- | 0+ 2- |
| moderate (f6-f9) | 0+ 3- | 0+ 3- | 0+ 3- | 0+ 3- |
| ill-conditioned (f10-f14) | 0+ 4- | 0+ 5- | 0+ 5- | 0+ 5- |
| multi-modal (f15-f19) | 0+ 2- | 0+ 4- | 0+ 5- | 0+ 4- |
| weakly structured (f20-f24) | 0+ 1- | 0+ 0- | 0+ 1- | 0+ 0- |

**BIPOP and IPOP agree with the archive on most functions up to D = 5.** The significant
differences:

- **f5 (linear slope), all dimensions, 2.7 to 16 times slower:** the optimum lies on the boundary
  of [-5, 5]^D, which EvoAl's bound mapping approaches quadratically. The archived runs were
  unbounded.
- **f10 and f11 (ellipsoid, discus), D = 10, 1.2 to 1.6 times slower:** the bounds as well.
  `04-pycma-checks.py bounds` shows it with pycma on these functions in D = 10 (median
  evaluations to 1e-8, 15 instances):

  | setting | f10 | f11 |
  |---|---|---|
  | unbounded, x0 in [-4, 4]^D (as the archive, BIPOP: 5985, 5684) | 5860 | 5400 |
  | bounds [-5, 5], x0 in [-5, 5]^D (as EvoAl, BIPOP: 6616, 6848) | 6590 | 8890 |
  | unbounded, step-size parameters of the tutorial | 5860 | 5470 |

  With the same bounds, pycma needs as many evaluations as EvoAl on f10 and more on f11, so the
  bounds, not the implementation, make the difference to the archive. The tutorial's c_sigma and
  d_sigma, in which EvoAl differs from pycma, change nothing.
- **f1 (sphere), D = 10 (IPOP also D = 5), 1.1 to 1.4 times slower:** the initial mean drawn in
  [-5, 5]^D.
- **f15 (Rastrigin), BIPOP in D = 5 and 10 about 3.5 to 3.9 times slower, IPOP in D = 10 3.8 to 6.9
  times:** open, investigated in evoal-core#317. The iteration limit of the archived runs does not
  explain it (see the runs of 2026-11-21 below).
- **Single targets:** in D = 10 f8, f9, f17, f18 and f20 (BIPOP), f9, f14 and f20 (IPOP), and in
  D = 2 f17 (BIPOP), 1.2 to 2.2 times slower.

**sep-CMA-ES cannot be compared with IPOP-SEP-CMA-ES 2009 on non-separable functions:** that
entry used "mixed strategies" in its first run, a diagonal covariance matrix for
1 + 100 n / sqrt(lambda) iterations and then a full one (the form of pycma's option
`CMA_diagonal`). `04-pycma-checks.py mixed` shows the effect with pycma at a budget of 10^4 * D
(instances reaching 1e-8 out of 15, median evaluations):

| D | f | diagonal only | diagonal, then full |
|---|---|---|---|
| 2 | f1 | 15, 282 | 15, 282 |
| 2 | f10 | 0 | 15, 1008 |
| 2 | f12 | 6, 741 | 15, 948 |
| 10 | f1 | 15, 1350 | 15, 1350 |
| 10 | f10 | 0 | 15, 9350 |
| 10 | f12 | 0 | 15, 13730 |

A purely diagonal CMA-ES does not solve rotated ill-conditioned functions, the archived entry
does. On the separable functions f1-f5, where both strategies are the same, EvoAl's
sep-CMA-ES agrees with the archive except f5 (bounds, see above) and f1 in D = 10 (the initial
mean), and it is better on f2 in D = 3.

### The runs of 2026-11-21

Two earlier runs with `EVOAL_SEED=42` (2026-11-21, evoal-core `develop`, 15 and 16 minutes on a
laptop) numbered the runs consecutively across the experiment, so their problems had other random
numbers, and the macOS library was built before #11. They showed the same causes. The counts of
significant functions differed from the tables above by at most two functions per group and
dimension (e.g. BIPOP in D = 5: one ill-conditioned function better and one worse, no multi-modal
one, IPOP in D = 10: three multi-modal functions worse). In those runs only IPOP was slower on f15
in D = 10, and IPOP was also slower on f19: with 15 runs per function, the random numbers decide
whether a difference of this size is significant.

The first of them ran without the iteration limits, the second with them. **The significant
differences were the same in both**, for all three variants, groups and dimensions:

- BIPOP and IPOP: the limit ended runs only on f12 and f19. All other data are identical.
- sep-CMA-ES: the limit ends many more runs (f8-f12, f14, f16-f19, f21-f23), because
  100 + 300 n sqrt(n / lambda) is smaller. The counts do not change either.

The IPOP runs on f15 in D = 10 end by `tol-fun` long before the limit (instance 1):

| CMA-ES run | lambda | ends after (updates) | by | limit |
|---|---|---|---|---|
| 0 | 10 | 441 | `tol-fun` | 2773 |
| 1 | 20 | 315 | `tol-fun` | 1990 |
| 2 | 40 | 329 | `tol-fun` | 1437 |
| 3 | 80 | 228 | `tol-fun` | 1045 |
| 4 | 160 | 215 | `tol-fun` | 769 |

So MaxIter is not the cause of the IPOP differences in D = 10.
