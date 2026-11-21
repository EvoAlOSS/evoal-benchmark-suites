// Evolutionary algorithm for every BBOB problem in dimension 5 (budget 100 * D = 500 evaluations), see README.md.
import "definitions" from 'de.evoal.core.math';
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.ea.optimisation';

import "data" from 'de.evoal.benchmark.coco.bbob.d5';

import "optimisation" from 'de.evoal.benchmark.coco.bbob.d5';

module 'ea-d5' {
    configure 'evolutionary-algorithm' for de.evoal.benchmark.coco.bbob.d5.'bbob-d5' {
        'size-of-population' := 20;
        'number-of-offspring' := 20;
        'initialisation' := 'random-population' {};
        genotype := genotype {
            chromosomes := [
                'double-chromosome' {
                    features := [ data 'x:0', data 'x:1', data 'x:2', data 'x:3', data 'x:4' ];
                    recombination := [ 'sbx-crossover' { probability := 0.9; 'distribution-index' := 15.0; } ];
                    mutation := [ 'polynomial-mutation' { 'distribution-index' := 20.0; 'gene-probability' := 0.2; } ];
                }
            ];
        };
        'parent-selection' := 'tournament-selection' { size := 2; };
        replacement := 'plus-replacement' {
            selection := 'elite-selection' { count := 2; rest := 'tournament-selection' { size := 2; }; };
        };

        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [
            'evaluation-budget' { 'maximum-evaluations' := 500; 'exhaustion' := 'budget-exhaustion.cut-off'; },
            'iteration-count' { 'maximum-iterations' := 1000000; }
        ];
    }
}
