package kodkod.examples;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import kodkod.engine.ltl2fol.TemporalBoundsExpander;
import kodkod.instance.TupleSet;
import kodkod.instance.Universe;
import kodkod.util.ints.Ints;

public class SymbolicBoundsTest {
    @Test
    public void crossBoundEvaluationReadsUpdatedTemporalExpansion() {
        SymbolicBoundsBenchmark.verifyTemporalExpansion();
    }

    @Test
    public void conversionRemapsTupleCoordinatesToSmallerReorderedUniverse() {
        Universe source = new Universe("unused", "a", "b", "c");
        Universe destination = new Universe("c", "b", "a");
        TupleSet input = source.factory().setOf(
                source.factory().tuple("a", "c"), source.factory().tuple("c", "b"));
        TupleSet expected = destination.factory().setOf(
                destination.factory().tuple("a", "c"), destination.factory().tuple("c", "b"));

        assertEquals(expected, TemporalBoundsExpander.convertToUniv(input, destination));
    }

    @Test
    public void conversionToSameUniverseReturnsIndependentMutableSet() {
        Universe universe = new Universe("a", "b");
        TupleSet input = universe.factory().setOf(1, Ints.singleton(1));

        TupleSet converted = TemporalBoundsExpander.convertToUniv(input, universe);
        converted.clear();

        assertTrue(converted.isEmpty());
        assertEquals(universe.factory().setOf("b"), input);
    }
}
