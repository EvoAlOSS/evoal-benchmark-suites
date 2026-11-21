// Random search for every BBOB problem in dimension 5 (budget 100 * D = 500 evaluations), see README.md.
import "definitions" from 'de.evoal.core.math';
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.random_search.optimisation';

import "data" from 'de.evoal.benchmark.coco.bbob.d5';

import "optimisation" from 'de.evoal.benchmark.coco.bbob.d5';

module 'random-search-d5' {
    configure 'random-search' for de.evoal.benchmark.coco.bbob.d5.'bbob-d5' {
        'samples-per-iteration' := 10;
        'initialisation' := 'random-population' {};
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [
            'evaluation-budget' { 'maximum-evaluations' := 500; 'exhaustion' := 'budget-exhaustion.cut-off'; },
            'iteration-count' { 'maximum-iterations' := 1000000; }
        ];
    }
}
