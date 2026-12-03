package io.flamemath.eval.builtins.ntheory;

import java.util.List;

import io.flamemath.eval.FlameFunction;
import io.flamemath.eval.FlameValuator;
import io.flamemath.exceptions.FlameArityException;
import io.flamemath.expr.Expr;
import io.flamemath.expr.IntegerAtom;
import java.math.BigInteger;

public class LCMFunc implements FlameFunction {

    @Override
    public String name() {
        return "LCM";
    }

    @Override
    public Expr apply(List<Expr> args, FlameValuator evaluator) throws Exception {
        if (args.size() < 1) {
            throw FlameArityException.atLeast(name(), 1, args.size());
        }

        for (var arg: args) {
            if (!(arg instanceof IntegerAtom)) {
                throw new Exception("GCD arguments should be Integers");
            }
        }

        BigInteger result = ((IntegerAtom) args.get(0)).value().abs();
        for (int i = 1; i < args.size(); i++) {
            BigInteger b = ((IntegerAtom) args.get(i)).value().abs();
            if (result.signum() == 0 || b.signum() == 0) {
                result = BigInteger.ZERO;
            } else {
                result = result.divide(result.gcd(b)).multiply(b);
            }
        }

        return new IntegerAtom(result);
    }
    
}
