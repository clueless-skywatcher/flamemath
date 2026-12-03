package io.flamemath.eval.builtins.ntheory;

import java.util.List;

import io.flamemath.eval.FlameFunction;
import io.flamemath.eval.FlameValuator;
import io.flamemath.exceptions.FlameArityException;
import io.flamemath.expr.Expr;
import io.flamemath.expr.IntegerAtom;
import java.math.BigInteger;

public class PowModFunc implements FlameFunction {

    @Override
    public String name() {
        return "PowMod";
    }

    @Override
    public Expr apply(List<Expr> args, FlameValuator evaluator) throws Exception {
        if (args.size() != 3) {
            throw new FlameArityException(name(), 3, args.size());
        }

        for (var arg : args) {
            if (!(arg instanceof IntegerAtom)) {
                throw new Exception("PowMod arguments should be Integers");
            }
        }

        BigInteger base = ((IntegerAtom) args.get(0)).value();
        BigInteger exp = ((IntegerAtom) args.get(1)).value();
        BigInteger mod = ((IntegerAtom) args.get(2)).value();

        if (mod.signum() == 0) {
            throw new ArithmeticException("Modulus cannot be zero");
        }

        if (exp.signum() < 0) {
            throw new ArithmeticException("Negative exponent in modPow");
        }

        return new IntegerAtom(base.modPow(exp, mod.abs()));
    }
}
