package kodkod.examples;

import java.lang.management.ManagementFactory;
import java.util.stream.IntStream;

import com.sun.management.ThreadMXBean;

import kodkod.ast.Expression;
import kodkod.ast.Formula;
import kodkod.ast.Relation;
import kodkod.engine.config.AbstractReporter;
import kodkod.engine.config.Reporter;
import kodkod.engine.ltl2fol.TemporalTranslator;
import kodkod.instance.PardinusBounds;
import kodkod.instance.TupleSet;
import kodkod.instance.Universe;

/** Small standalone workload for profiling symbolic bound resolution. */
public final class SymbolicBoundsBenchmark {
    private static final Reporter REPORTER = new AbstractReporter() {};
    private static final Relation SOURCE = Relation.binary("source");
    private static final Relation TARGET = Relation.binary("target");

    public static void main(String[] args) {
        int rounds = args.length == 0 ? 200 : Integer.parseInt(args[0]);
        verifyTemporalExpansion();
        Universe universe = new Universe(IntStream.range(0, 64).boxed().toArray());
        TupleSet expected = universe.factory().allOf(2);
        resolve(universe, expected, rounds / 2);

        ThreadMXBean threads = (ThreadMXBean) ManagementFactory.getThreadMXBean();
        long threadId = Thread.currentThread().getId();
        long allocatedBefore = threads.getThreadAllocatedBytes(threadId);
        long started = System.nanoTime();
        resolve(universe, expected, rounds);
        long elapsed = System.nanoTime() - started;
        long allocated = threads.getThreadAllocatedBytes(threadId) - allocatedBefore;
        System.out.printf("%d resolutions, %.3f s, %,d bytes allocated on main thread%n",
                rounds, elapsed / 1e9, allocated);
    }

    static void verifyTemporalExpansion() {
        Universe universe = new Universe("a", "b");
        Relation variable = Relation.unary_variable("variable");
        PardinusBounds bounds = new PardinusBounds(universe);
        bounds.bound(variable, universe.factory().allOf(1));

        // The lower expression indirectly reads the variable's own bound.
        Expression expanded = TemporalTranslator.FIRST.join(variable.getExpansion());
        bounds.bound(variable, expanded, Expression.NONE);
        Formula additional = bounds.resolve(REPORTER);
        if (!bounds.resolved() || !bounds.upperBound(variable).isEmpty() || additional != Formula.TRUE) {
            throw new AssertionError("A cross-bound evaluation used a stale temporal expansion");
        }
    }

    private static void resolve(Universe universe, TupleSet expected, int rounds) {
        for (int i = 0; i < rounds; i++) {
            PardinusBounds bounds = new PardinusBounds(universe);
            bounds.boundExactly(SOURCE, expected);
            bounds.bound(TARGET, SOURCE);
            bounds.resolve(REPORTER);
            if (!bounds.resolved() || !bounds.upperBound(TARGET).equals(expected)
                    || !bounds.lowerBound(TARGET).isEmpty()) {
                throw new AssertionError("Unexpected resolved bounds");
            }
        }
    }
}
