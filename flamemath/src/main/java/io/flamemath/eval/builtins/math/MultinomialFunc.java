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

public class MultinomialFunc implements FlameFunction {

    @Override
    public String name() {
        return "Multinomial";
    }

    @Override
    public Expr apply(List<Expr> args, FlameValuator evaluator) throws Exception {
        if (args.size() < 2) {
            throw FlameArityException.atLeast(name(), 2, args.size());
        }

        // Return unevaluated if any argument is not an integer
        for (Expr arg : args) {
            if (!(arg instanceof IntegerAtom)) {
                return new Compound(name(), args);
            }
        }

        BigInteger n = ((IntegerAtom) args.get(0)).value();
        int[] exponents = new int[args.size() - 1];
        BigInteger sum = BigInteger.ZERO;

        for (int i = 1; i < args.size(); i++) {
            BigInteger val = ((IntegerAtom) args.get(i)).value();
            if (val.bitLength() >= 64) {
                return new Compound(name(), args);
            }
            exponents[i - 1] = (int) val.longValueExact();
            sum = sum.add(val);
        }

        // Return unevaluated if n != sum of exponents
        if (!n.equals(sum)) {
            return new Compound(name(), args);
        }

        if (n.bitLength() >= 64) {
            return new Compound(name(), args);
        }

        BigInteger result = FlameUtils.multinomialCoeff((int) n.longValueExact(), exponents);
        return new IntegerAtom(result);
    }
}
