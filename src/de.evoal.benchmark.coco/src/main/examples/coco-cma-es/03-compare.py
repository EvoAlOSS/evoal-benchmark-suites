"""Compares the CMA-ES experiments of 01-run-experiments.sh with the archived entries of COCO.

Usage: python3 03-compare.py [variant ...]   (default: all variants that have data in exdata/)

For every variant, dimension and BBOB function, the script prints the ratio of the expected
running times (ERT, cocopp's DataSet.detERT) of EvoAl and the archived entry for the targets
f - f_opt = 1e1 ... 1e-8, and marks a difference that cocopp's rank-sum test
(cocopp.toolsstats.significancetest, the test of cocopp's tables) finds significant at
p < 0.05 / 24, Bonferroni-corrected for the 24 functions of a dimension: '+' EvoAl better,
'-' EvoAl worse. A ratio is empty if one of them never reached the target. The summary counts
per function group and dimension the functions with a significant difference at some target.

The archived runs had larger budgets. The test compares the runtimes where both reached the
target and the function values at the smaller budget otherwise (cocopp's method).
"""
import contextlib
import io
import math
import sys
from pathlib import Path

import cocopp
from cocopp import toolsstats

VARIANTS = {
    'cma-es-bipop': 'bbob/2009/BIPOP-CMA-ES_hansen',
    'cma-es-ipop': 'bbob/2010/IPOP-CMA-ES_ros',
    'sep-cma-es-ipop': 'bbob/2009/IPOP-SEP-CMA-ES_ros',
}

TARGETS = [1e1, 1e0, 1e-1, 1e-2, 1e-3, 1e-5, 1e-8]

DIMENSIONS = [2, 3, 5, 10]

GROUPS = {
    'separable (f1-f5)': range(1, 6),
    'moderate (f6-f9)': range(6, 10),
    'ill-conditioned (f10-f14)': range(10, 15),
    'multi-modal (f15-f19)': range(15, 20),
    'weakly structured (f20-f24)': range(20, 25),
}

SIGNIFICANCE = 0.05 / 24


def load(path):
    """Loads COCO data quietly, by dimension and function."""
    with contextlib.redirect_stdout(io.StringIO()):
        data = cocopp.load(str(path))
    return data.dictByDimFunc()


def ratio(ours, archived):
    if not (math.isfinite(ours) and math.isfinite(archived)):
        return ''
    return '%.2g' % (ours / archived)


def compare(variant, archive):
    ours = load(Path('exdata') / variant)
    with contextlib.redirect_stdout(io.StringIO()):
        archived_path = cocopp.archives.bbob.get(archive)
    reference = load(archived_path)

    print('## %s compared with %s' % (variant, archive))
    print()
    differing = {}
    for dimension in DIMENSIONS:
        if dimension not in ours or dimension not in reference:
            continue

        print('### D = %d: ERT(EvoAl) / ERT(archive) per target' % dimension)
        print()
        print('| f | ' + ' | '.join('%g' % t for t in TARGETS) + ' |')
        print('|---' * (len(TARGETS) + 1) + '|')
        for function in sorted(ours[dimension]):
            if function not in reference[dimension]:
                continue
            mine = ours[dimension][function][0]
            theirs = reference[dimension][function][0]
            ert_mine = mine.detERT(TARGETS)
            ert_theirs = theirs.detERT(TARGETS)
            tests = toolsstats.significancetest(mine, theirs, TARGETS)

            cells = []
            for index in range(len(TARGETS)):
                z, p = tests[index]
                mark = ''
                if p < SIGNIFICANCE:
                    mark = '+' if z > 0 else '-'
                    differing.setdefault((dimension, function), set()).add(mark)
                cells.append(ratio(ert_mine[index], ert_theirs[index]) + mark)
            print('| f%d | ' % function + ' | '.join(cells) + ' |')
        print()

    print('### Functions with a significant difference at some target (+ better, - worse)')
    print()
    print('| group | ' + ' | '.join('D = %d' % d for d in DIMENSIONS) + ' |')
    print('|---' * (len(DIMENSIONS) + 1) + '|')
    for group, functions in GROUPS.items():
        cells = []
        for dimension in DIMENSIONS:
            better = [f for f in functions if '+' in differing.get((dimension, f), set())]
            worse = [f for f in functions if '-' in differing.get((dimension, f), set())]
            cells.append('%d+ %d-' % (len(better), len(worse)))
        print('| %s | ' % group + ' | '.join(cells) + ' |')
    print()


def main():
    variants = sys.argv[1:] or [v for v in VARIANTS if (Path('exdata') / v).is_dir()]
    for variant in variants:
        compare(variant, VARIANTS[variant])


if __name__ == '__main__':
    main()
