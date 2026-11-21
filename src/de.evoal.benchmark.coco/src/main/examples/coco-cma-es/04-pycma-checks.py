"""Explains the differences between EvoAl's CMA-ES and the archived entries with pycma.

Usage: python3 04-pycma-checks.py [bounds] [mixed]   (default both; needs pycma: pip install cma)

pycma is the reference implementation; it runs without active update and mirrored samples, as
EvoAl's CMA-ES, with sigma_0 = 2 on BBOB instances 1-15 until f - f_opt <= 1e-8.

'bounds': f10 (ellipsoid) and f11 (discus) in dimension 10, at most 10^5 evaluations. The
script prints the median number of evaluations in four settings:

- unbounded with the initial mean in [-4, 4]^D, as the archived runs;
- with the bounds [-5, 5] (pycma's BoundTransform) and the initial mean in [-5, 5]^D, as
  EvoAl's BBOB problems;
- both with the step-size parameters c_sigma and d_sigma of the tutorial instead of pycma's.

If pycma with the bounds needs about as many evaluations as EvoAl, the differences between
EvoAl and the archive on these functions come from the bounds, not from the implementation.

'mixed': f1, f10 (rotated ellipsoid) and f12 (bent cigar) in dimensions 2 and 10, budget
10^4 * D. It compares a diagonal covariance matrix with the "mixed strategy" of the archived
IPOP-SEP-CMA-ES (a diagonal matrix for 1 + 100 n / sqrt(lambda) iterations, then a full one,
pycma's option CMA_diagonal): how many instances reach 1e-8 and the median evaluations.
"""
import math
import sys

import numpy as np

import cma
from cma import bbobbenchmarks

DIMENSION = 10


def run(function_class, instance, bounded, tutorial_step_size):
    function = function_class(instance)
    target = function.fopt + 1e-8
    random = np.random.default_rng(100 + instance)
    width = 5.0 if bounded else 4.0
    mean = random.uniform(-width, width, DIMENSION)

    options = {'CMA_active': False, 'CMA_mirrors': 0, 'seed': 100 + instance, 'verbose': -9,
               'ftarget': target, 'maxfevals': 1e5, 'tolflatfitness': 10 ** 9}
    if bounded:
        options['bounds'] = [-5, 5]

    es = cma.CMAEvolutionStrategy(mean, 2.0, options)
    if tutorial_step_size:
        mass = es.sp.weights.mueff
        es.adapt_sigma.cs = (mass + 2) / (DIMENSION + mass + 5)
        es.adapt_sigma.damps = 1 + 2 * max(0, math.sqrt((mass - 1) / (DIMENSION + 1)) - 1) + es.adapt_sigma.cs

    while not es.stop():
        candidates = es.ask()
        es.tell(candidates, [function(x) for x in candidates])

    return es.countevals if es.best.f <= target else float('nan')


def run_mixed(function_class, instance, diagonal, dimension):
    function = function_class(instance)
    target = function.fopt + 1e-8
    mean = np.random.default_rng(100 + instance).uniform(-4, 4, dimension)
    options = {'CMA_active': False, 'CMA_mirrors': 0, 'seed': 100 + instance, 'verbose': -9,
               'ftarget': target, 'maxfevals': 1e4 * dimension, 'CMA_diagonal': diagonal,
               'tolflatfitness': 10 ** 9}

    es = cma.CMAEvolutionStrategy(mean, 2.0, options)
    while not es.stop():
        candidates = es.ask()
        es.tell(candidates, [function(x) for x in candidates])

    return es.countevals if es.best.f <= target else float('nan')


def summary(evaluations):
    reached = int(np.sum(np.isfinite(evaluations)))
    median = '%.0f' % np.nanmedian(evaluations) if reached else '-'
    return '%d/15, %s' % (reached, median)


def mixed():
    print('| D | f | diagonal only | mixed: diagonal, then full |')
    print('|---|---|---|---|')
    for dimension in (2, 10):
        population = 4 + int(3 * math.log(dimension))
        iterations = 1 + 100 * dimension / math.sqrt(population)
        for name, function_class in (('f1', bbobbenchmarks.F1), ('f10', bbobbenchmarks.F10),
                                     ('f12', bbobbenchmarks.F12)):
            diagonal = [run_mixed(function_class, i, True, dimension) for i in range(1, 16)]
            switching = [run_mixed(function_class, i, iterations, dimension) for i in range(1, 16)]
            print('| %d | %s | %s | %s |' % (dimension, name, summary(diagonal), summary(switching)))


def bounds():
    settings = [('unbounded, x0 in [-4, 4]^D', False, False),
                ('bounds [-5, 5], x0 in [-5, 5]^D', True, False),
                ('unbounded, tutorial c_sigma/d_sigma', False, True),
                ('bounds, tutorial c_sigma/d_sigma', True, True)]
    print('| setting | f10 | f11 |')
    print('|---|---|---|')
    for label, bounded, tutorial in settings:
        cells = []
        for function_class in (bbobbenchmarks.F10, bbobbenchmarks.F11):
            evaluations = [run(function_class, instance, bounded, tutorial) for instance in range(1, 16)]
            cells.append('%.0f (%d/15)' % (np.nanmedian(evaluations), np.sum(np.isfinite(evaluations))))
        print('| %s | %s |' % (label, ' | '.join(cells)))


def main():
    checks = sys.argv[1:] or ['bounds', 'mixed']
    if 'bounds' in checks:
        bounds()
    if 'mixed' in checks:
        mixed()


if __name__ == '__main__':
    main()
