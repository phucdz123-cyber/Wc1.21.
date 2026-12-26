/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.core;

public final class SeededRng {
    private SeededRng() {
    }

    public static Stream stream(long seed, int pickIndex, int slotIndex, int rerollIndex, Purpose purpose) {
        long h = SeededRng.mix(seed ^ 0x9E3779B97F4A7C15L);
        h = SeededRng.mix(h ^ (long)pickIndex * -4658895280553007687L);
        h = SeededRng.mix(h ^ ((long)slotIndex + 1L) * -7723592293110705685L);
        h = SeededRng.mix(h ^ ((long)rerollIndex + 1L) * -2960836687051489901L);
        h = SeededRng.mix(h ^ ((long)purpose.id + 1L) * -49064778989728563L);
        return new Stream(h);
    }

    static long mix(long z) {
        z = (z ^ z >>> 30) * -4658895280553007687L;
        z = (z ^ z >>> 27) * -7723592293110705685L;
        return z ^ z >>> 31;
    }

    public static enum Purpose {
        RARITY(1),
        LEGENDARY(2),
        BUFF(3),
        DEBUFF(4),
        HIDDEN(5),
        INTERVAL(6),
        TIEBREAK(7),
        WILD(8);

        final int id;

        private Purpose(int id) {
            this.id = id;
        }
    }

    public static final class Stream {
        private long state;

        private Stream(long state) {
            this.state = state;
        }

        public long nextLong() {
            this.state += -7046029254386353131L;
            return SeededRng.mix(this.state);
        }

        public double nextDouble() {
            return (double)(this.nextLong() >>> 11) * (double)1.110223E-16f;
        }

        public int nextInt(int bound) {
            if (bound <= 0) {
                throw new IllegalArgumentException("bound must be positive");
            }
            return (int)(this.nextDouble() * (double)bound);
        }
    }
}

