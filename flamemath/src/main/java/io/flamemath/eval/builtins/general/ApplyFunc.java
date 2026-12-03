package io.flamemath.eval.builtins.general;

import java.util.List;
import java.util.Set;

import io.flamemath.eval.FlameFunction;
import io.flamemath.eval.FlameValuator;
import io.flamemath.exceptions.FlameArityException;
import io.flamemath.expr.Compound;
import io.flamemath.expr.Expr;
import io.flamemath.expr.Flambda;
import io.flamemath.expr.ListExpr;
import io.flamemath.expr.Symbol;

public class ApplyFunc implements FlameFunction {
    @Override
    public String name() {
        return "Apply";
    }

    @Override
    public Expr apply(List<Expr> args, FlameValuator evaluator) throws Exception {
        if (args.size() != 2) {
            throw new FlameArityException(name(), 2, args.size());
        }

        Expr func = args.get(0);
        Expr argExpr = args.get(1);

        if (!(argExpr instanceof ListExpr l)) {
            return new Compound(name(), args);
        }

        // If its not a symbol, force evaluation to occur
        if (!(func instanceof Symbol)) {
            func = evaluator.eval(func);
        }

        if (func instanceof Symbol s) {
            Expr bound = evaluator.getEnv().get(s);
            if (bound instanceof Flambda || isOverloadSeq(bound)) {
                func = bound;
            } else if (evaluator.getRegistry().has(s.name())) {
                FlameFunction fn = evaluator.getRegistry().lookup(s.name()).get();
                if (fn.isFlat()) {
                    return fn.apply(evaluator.flattenChildren(fn.name(), l.exprs()), evaluator);
                }
                return fn.apply(l.exprs(), evaluator);
            } else if (bound instanceof Symbol alias && !alias.equals(s)) {
                // Symbol aliased to another symbol (e.g. f = Sin): let the evaluator resolve it
                return evaluator.eval(new Compound(s.name(), l.exprs()));
            } else {
                // Unbound symbol: stay symbolic without re-evaluating the args
                return new Compound(s.name(), l.exprs());
            }
        }

        if (func instanceof Flambda lambda) {
            return evaluator.applyLambda(lambda, l.exprs());
        }

        if (isOverloadSeq(func)) {
            Compound c = (Compound) func;
            for (Expr child : c.children()) {
                Flambda lambda = (Flambda) child;
                if (!lambda.variadic() && lambda.params().size() == l.exprs().size()) {
                    return evaluator.applyLambda(lambda, l.exprs());
                }
            }
            for (Expr child : c.children()) {
                Flambda lambda = (Flambda) child;
                if (lambda.variadic() && l.exprs().size() >= lambda.params().size() - 1) {
                    return evaluator.applyLambda(lambda, l.exprs());
                }
            }
            throw new FlameArityException(name(), -1, l.exprs().size());
        }

        return new Compound(name(), args);
    }

    private static boolean isOverloadSeq(Expr expr) {
        return expr instanceof Compound c
                && c.isHead("Seq")
                && c.children().stream().allMatch(child -> child instanceof Flambda);
    }

    @Override
    public Set<Integer> heldArgIndexes() {
        return Set.of(0);
    }
}
