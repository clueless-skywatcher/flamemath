package io.flamemath.eval.builtins.math;

import java.util.List;

import io.flamemath.FlameUtils;
import io.flamemath.eval.FlameFunction;
import io.flamemath.eval.FlameValuator;
import io.flamemath.exceptions.FlameArityException;
import io.flamemath.expr.Compound;
import io.flamemath.expr.Expr;
import io.flamemath.expr.IntegerAtom;
import java.math.BigInteger;

public class FactorialFunc implements FlameFunction {

    @Override
    public String name() {
        return "Factorial";
    }

    @Override
    public Expr apply(List<Expr> args, FlameValuator evaluator) throws Exception {
        if (args.size() != 1) {
            throw new FlameArityException(name(), 1, args.size());
        }

        Expr arg = args.get(0);

        if (!(arg instanceof IntegerAtom intArg)) {
            return new Compound(name(), args);
        }

        BigInteger n = intArg.value();
        if (n.signum() < 0) {
            return new Compound(name(), args);
        }

        if (n.bitLength() >= 64) {
            return new Compound(name(), args);
        }

        return new IntegerAtom(FlameUtils.factorial((int) n.longValueExact()));
    }
}
