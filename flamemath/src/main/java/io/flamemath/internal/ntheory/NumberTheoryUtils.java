package io.flamemath.internal.ntheory;

import java.math.BigInteger;
import java.util.List;

import java.math.BigInteger;

public class NumberTheoryUtils {
    private static final List<Long> MILLER_RABIN_BASES = List.of(
        2L, 3L, 5L, 7L, 11L, 13L, 17L, 19L, 23L, 29L, 31L, 37L
    );

    private static final List<BigInteger> MILLER_RABIN_BASES_FI = List.of(
        BigInteger.valueOf(2), BigInteger.valueOf(3), BigInteger.valueOf(5), BigInteger.valueOf(7),
        BigInteger.valueOf(11), BigInteger.valueOf(13), BigInteger.valueOf(17), BigInteger.valueOf(19),
        BigInteger.valueOf(23), BigInteger.valueOf(29), BigInteger.valueOf(31), BigInteger.valueOf(37)
    );

    public static boolean millerRabin(long num) {
        if (num <= 1) return false;
        if (num == 2 || num == 3) return true;
        if (num % 2 == 0) return false;
        if (MILLER_RABIN_BASES.contains(num)) return true;

        long s = 0;
        long newNum = num - 1;
        while (newNum > 0 && newNum % 2 == 0) {
            s += 1;
            newNum = newNum / 2;
        }
        long d = newNum;

        int baseI = 0;
        while (baseI < MILLER_RABIN_BASES.size()) {
            long a = MILLER_RABIN_BASES.get(baseI);
            long x = modPow(a, d, num);
            if (x == 1 || x == num - 1) {
                baseI++;
                continue;
            }
            boolean moveToNext = false;
            for (int r = 1; r < s; r++) {
                x = modPow(x, 2, num);
                if (x == num - 1) {
                    baseI++;
                    moveToNext = true;
                    break;
                }
            }
            if (!moveToNext)
                return false;
        }

        return true;
    }

    public static boolean millerRabin(BigInteger num) {
        if (num.compareTo(BigInteger.ONE) <= 0) return false;
        if (num.equals(BigInteger.TWO) || num.equals(BigInteger.valueOf(3))) return true;
        if (num.mod(BigInteger.TWO).signum() == 0) return false;

        for (BigInteger base : MILLER_RABIN_BASES_FI) {
            if (num.equals(base)) return true;
        }

        // Write num-1 as 2^s * d
        BigInteger numMinus1 = num.subtract(BigInteger.ONE);
        long s = 0;
        BigInteger d = numMinus1;
        while (d.signum() != 0 && d.mod(BigInteger.TWO).signum() == 0) {
            s++;
            d = d.divide(BigInteger.TWO);
        }

        int baseI = 0;
        while (baseI < MILLER_RABIN_BASES_FI.size()) {
            BigInteger a = MILLER_RABIN_BASES_FI.get(baseI);
            BigInteger x = a.modPow(d, num);
            if (x.equals(BigInteger.ONE) || x.equals(numMinus1)) {
                baseI++;
                continue;
            }
            boolean moveToNext = false;
            for (int r = 1; r < s; r++) {
                x = x.modPow(BigInteger.TWO, num);
                if (x.equals(numMinus1)) {
                    baseI++;
                    moveToNext = true;
                    break;
                }
            }
            if (!moveToNext)
                return false;
        }

        return true;
    }

    private static long modPow(long a, long d, long p) {
        BigInteger base = BigInteger.valueOf(a);
        BigInteger exp = BigInteger.valueOf(d);
        BigInteger mod = BigInteger.valueOf(p);
        return base.modPow(exp, mod).longValue();
    }
}
