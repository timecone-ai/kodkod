package kodkod.examples;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import java.util.List;
import java.util.Map.Entry;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.stream.IntStream;

import org.junit.Test;

import kodkod.ast.Expression;
import kodkod.ast.Relation;
import kodkod.engine.CapacityExceededException;
import kodkod.engine.Evaluator;
import kodkod.engine.Solution;
import kodkod.engine.Solver;
import kodkod.engine.config.AbstractReporter;
import kodkod.instance.Bounds;
import kodkod.instance.Instance;
import kodkod.instance.TemporalInstance;
import kodkod.instance.Tuple;
import kodkod.instance.TupleSet;
import kodkod.instance.Universe;

public class WideTupleTest {
    private static Universe universe() {
        return new Universe(IntStream.range(0, 256).mapToObj(i -> "a" + i).toList());
    }

    @Test
    public void sparseHighIdSurvivesJoinSatAndSolutionDecoding() {
        Universe universe = universe();
        var factory = universe.factory();
        Tuple low = factory.tuple("a0", "a0", "a0", "a0");
        Tuple high = factory.tuple("a255", "a255", "a255", "a255");
        assertEquals(4_294_967_295L, high.longIndex());
        assertEquals(high, factory.tuple(4, high.longIndex()));
        TupleSet upper = factory.setOf(low, high);
        assertEquals(4_294_967_296L, upper.longCapacity());

        Relation tuples = Relation.nary("tuples", 4);
        Relation last = Relation.unary("last");
        Bounds bounds = new Bounds(universe);
        bounds.bound(tuples, factory.setOf(low), upper);
        bounds.boundExactly(last, factory.setOf("a255"));

        Solver solver = new Solver();
        try {
            Solution solution = solver.solve(tuples.join(last).some(), bounds);
            assertEquals(Solution.Outcome.SATISFIABLE, solution.outcome());
            assertEquals(upper, solution.instance().tuples(tuples));
            assertEquals(upper, new Evaluator(solution.instance()).evaluate(tuples));
            assertEquals(upper.product(factory.setOf("a255")),
                    new Evaluator(solution.instance()).evaluate(tuples.product(last)));
            assertEquals(factory.setOf(factory.tuple("a255", "a255", "a255")),
                    new Evaluator(solution.instance()).evaluate(tuples.join(last)));
        } finally {
            solver.free();
        }
    }

    @Test
    public void symmetryCanPermuteWideOptionalTuples() {
        Universe universe = universe();
        var factory = universe.factory();
        Tuple a = factory.tuple("a254", "a254", "a254", "a254");
        Tuple b = factory.tuple("a255", "a255", "a255", "a255");
        TupleSet upper = factory.setOf(a, b);
        Relation tuples = Relation.nary("tuples", 4);
        Bounds bounds = new Bounds(universe);
        bounds.bound(tuples, upper);

        Solver solver = new Solver();
        try {
            solver.options().setSymmetryBreaking(20);
            AtomicBoolean widePermutation = new AtomicBoolean();
            solver.options().setReporter(new AbstractReporter() {
                @Override
                public void reportLex(List<Entry<Relation, Tuple>> original, List<Entry<Relation, Tuple>> permuted) {
                    for (int i = 0; i < original.size(); i++) {
                        long from = original.get(i).getValue().longIndex();
                        long to = permuted.get(i).getValue().longIndex();
                        if (from > Integer.MAX_VALUE && to > Integer.MAX_VALUE && from != to)
                            widePermutation.set(true);
                    }
                }
            });
            Solution solution = solver.solve(tuples.one(), bounds);
            assertEquals(Solution.Outcome.SATISFIABLE, solution.outcome());
            TupleSet selected = solution.instance().tuples(tuples);
            assertEquals(1, selected.size());
            assertTrue(upper.containsAll(selected));
            assertTrue("Expected a symmetry predicate over wide coordinates", widePermutation.get());
            assertTrue(selected.iterator().next().longIndex() > Integer.MAX_VALUE);
        } finally {
            solver.free();
        }
    }

    @Test
    public void temporalExpansionAndEvaluationPreserveHighIds() {
        Universe universe = universe();
        var factory = universe.factory();
        Relation variable = Relation.variable("variable", 4);
        TupleSet tuples = factory.setOf(factory.tuple("a255", "a255", "a255", "a255"));
        Instance state = new Instance(universe);
        state.add(variable, tuples);
        TemporalInstance trace = new TemporalInstance(List.of(state), 0, 1);
        assertTrue(trace.tuples(variable.getExpansion()).iterator().next().longIndex() > Integer.MAX_VALUE);
        assertEquals(tuples, new Evaluator(trace).evaluate(variable, 0));
    }

    @Test
    public void identityCanAddressHighBinaryCoordinates() {
        int size = 46_342;
        Universe universe = new Universe(IntStream.range(0, size).boxed().toList());
        TupleSet identity = new Evaluator(new Instance(universe)).evaluate(Expression.IDEN);
        long last = (long) size * size - 1;
        assertTrue(last > Integer.MAX_VALUE);
        assertEquals(size, identity.size());
        assertTrue(identity.containsIndex(last));
    }

    @Test(expected = CapacityExceededException.class)
    public void rejectsCapacityBeyondSignedLong() {
        universe().factory().noneOf(8);
    }

}
