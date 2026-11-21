// IPOP-sep-CMA-ES (diagonal covariance matrix, IPOP restarts) for every BBOB problem in dimension 10 (budget 10^4 * D = 100000 evaluations), compared
// with bbob/2009/IPOP-SEP-CMA-ES_ros of COCO's archive, see README.md.
import "definitions" from 'de.evoal.core.math';
import "definitions" from 'de.evoal.optimisation.core';
import "definitions" from 'de.evoal.optimisation.cma_es.optimisation';

import "data" from 'de.evoal.benchmark.coco.bbob.d10';

import "optimisation" from 'de.evoal.benchmark.coco.bbob.d10';

module 'sep-cma-es-ipop-d10' {
    configure 'cma-es' for de.evoal.benchmark.coco.bbob.d10.'bbob-d10' {
        'initial-step-size' := 2.0;
        'covariance-model' := 'diagonal-covariance' {};
        'restart-strategy' := 'ipop-restart' { 'population-factor' := 2.0; 'maximum-restarts' := 8; };
        termination := 'cma-es-termination' {
            'maximum-iterations' := 'sep-iteration-limit' { 'a' := 100.0; 'b' := 300.0; };
        };
        'initialisation' := 'random-population' {};
        'comparator' := 'numeric-comparator' {};
        'optimisation-function' := 'problem-function' {};
        'stopping-criteria' := [
            'evaluation-budget' { 'maximum-evaluations' := 100000; 'exhaustion' := 'budget-exhaustion.cut-off'; },
            'iteration-count' { 'maximum-iterations' := 100000000; }
        ];
    }
}
