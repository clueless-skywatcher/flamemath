package io.flamemath.eval.builtins.ntheory;

import java.util.List;
import java.util.TreeMap;
import java.util.Map;

import io.flamemath.eval.FlameFunction;
import io.flamemath.eval.FlameValuator;
import io.flamemath.exceptions.FlameArityException;
import io.flamemath.expr.DictExpr;
import io.flamemath.expr.Expr;
import io.flamemath.expr.IntegerAtom;
import java.math.BigInteger;
import io.flamemath.internal.ntheory.NumberTheoryUtils;

public class PrimeFactorsFunc implements FlameFunction {

    @Override
    public String name() {
        return "PrimeFactors";
    }

    @Override
    public Expr apply(List<Expr> args, FlameValuator evaluator) throws Exception {
        if (args.size() != 1) {
            throw new FlameArityException(name(), 1, args.size());
        }
        if (!(args.get(0) instanceof IntegerAtom)) {
            // Return unevaluated for symbolic args
            return null;
        }

        BigInteger n = ((IntegerAtom) args.get(0)).value();

        Map<Expr, Expr> factors = new TreeMap<>();
        if (n.equals(BigInteger.ONE)) return new DictExpr(factors);

        IntegerAtom two = new IntegerAtom(BigInteger.TWO);
        int twos = 0;
        while (n.mod(BigInteger.TWO).equals(BigInteger.ZERO)) {
            twos++;
            n = n.divide(BigInteger.TWO);
        }
        if (twos > 0) {
            factors.put(two, new IntegerAtom(twos));
        }

        BigInteger p = BigInteger.valueOf(3);
        BigInteger limit = BigInteger.valueOf(1000);

        while (p.compareTo(limit) <= 0 && p.multiply(p).compareTo(n) <= 0) {
            int pS = 0;
            while (n.mod(p).equals(BigInteger.ZERO)) {
                pS++;
                n = n.divide(p);
            }
            if (pS > 0) factors.put(new IntegerAtom(p), new IntegerAtom(pS));
            p = p.add(BigInteger.TWO);
        }

        if (n.compareTo(BigInteger.ONE) > 0) {
            if (NumberTheoryUtils.millerRabin(n)) {
                factors.put(new IntegerAtom(n), new IntegerAtom(1));
            } else {
                while (!NumberTheoryUtils.millerRabin(n)) {
                    BigInteger d = pollardRho(n);
                    while (!NumberTheoryUtils.millerRabin(d)) {
                        d = pollardRho(d);
                    }
                    int dS = 0;
                    while (n.mod(d).equals(BigInteger.ZERO)) {
                        dS++;
                        n = n.divide(d);
                    }
                    factors.put(new IntegerAtom(d), new IntegerAtom(dS));
                }
                if (n.compareTo(BigInteger.ONE) > 0) {
                    factors.put(new IntegerAtom(n), new IntegerAtom(1));
                }
            }
        }

        return new DictExpr(factors);
    }

    private static BigInteger g(BigInteger x, BigInteger c, BigInteger n) {
        return x.multiply(x).add(c).mod(n);
    }

    private static BigInteger pollardRho(BigInteger n) {
        BigInteger c = BigInteger.ONE;
        BigInteger d = n;

        while (d.equals(n)) {
            BigInteger x = BigInteger.TWO;
            BigInteger y = BigInteger.TWO;
            d = BigInteger.ONE;

            while (d.equals(BigInteger.ONE)) {
                x = g(x, c, n);
                y = g(g(y, c, n), c, n);
                d = n.gcd(x.subtract(y).abs());
            }
            c = c.add(BigInteger.ONE);
        }

        return d;
    }
}
