/**
 * The problem modules of the BBOB suite, one per dimension D (2, 3, 5, 10, 20, 40), which the build
 *   writes into this package ({@link de.evoal.benchmark.coco.modules.ProblemModuleGenerator}): the
 *   DDL module {@code de.evoal.benchmark.coco.bbob.d<D>} with the variables 'x:0' to 'x:<D-1>' in
 *   [-5, 5] and the value 'y:0', and the OL module {@code de.evoal.benchmark.coco.bbob.d<D>} with the
 *   problem 'bbob-d<D>', which evaluates the problem that the COCO experiment currently runs
 *   ('coco-experiment-problem').
 */
package de.evoal.benchmark.coco.bbob;
