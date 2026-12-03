package io.flamemath.expr;

import java.math.BigInteger;

public record IntegerAtom(BigInteger value) implements Expr, Comparable<IntegerAtom> {
    public static final IntegerAtom ZERO = new IntegerAtom(BigInteger.ZERO);
    public static final IntegerAtom ONE = new IntegerAtom(BigInteger.ONE);
    public static final IntegerAtom MINUS_ONE = new IntegerAtom(BigInteger.ONE.negate());
    public static final IntegerAtom TWO = new IntegerAtom(BigInteger.TWO);

    @Override public boolean isAtomic() { return true; }

    @Override
    public String head() {
        return "Integer";
    }

    public IntegerAtom(long v) {
        this(BigInteger.valueOf(v));
    }

    @Override
    public String toString() {
        return value.toString();
    }

    @Override
    public boolean isNumeric() {
        return true;
    }

    @Override
    public int hash() {
        return value.hashCode();
    }

    @Override
    public int compareTo(IntegerAtom arg0) {
        return value.compareTo(arg0.value);
    }
}
