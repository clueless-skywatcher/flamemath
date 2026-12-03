package io.flamemath.eval.builtins.ntheory;

import java.util.List;

import io.flamemath.eval.FlameFunction;
import io.flamemath.eval.FlameValuator;
import io.flamemath.exceptions.FlameArityException;
import io.flamemath.expr.BooleanAtom;
import io.flamemath.expr.Expr;
import io.flamemath.expr.IntegerAtom;
import java.math.BigInteger;
import io.flamemath.internal.ntheory.NumberTheoryUtils;

public class IsPrimeFunc implements FlameFunction {
    @Override
    public String name() {
        return "IsPrime";
    }

    @Override
    public Expr apply(List<Expr> args, FlameValuator evaluator) throws Exception {
        if (args.size() != 1) {
            throw new FlameArityException(name(), 1, args.size());
        }
        if (!(args.get(0) instanceof IntegerAtom)) {
            throw new Exception("Argument should be an integer");
        }

        BigInteger value = ((IntegerAtom) args.get(0)).value();

        if (value.signum() < 0 || value.compareTo(BigInteger.ONE) <= 0) {
            return new BooleanAtom(false);
        }

        if (value.bitLength() < 64) {
            long longVal = value.longValueExact();
            if (longVal <= FlameValuator.SIEVE_LIMIT) {
                return new BooleanAtom(evaluator.getSieve().isPrime((int) longVal));
            }
        }

        return new BooleanAtom(NumberTheoryUtils.millerRabin(value));
    }
}
