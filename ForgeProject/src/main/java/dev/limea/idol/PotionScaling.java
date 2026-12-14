package dev.limea.idol;

final class PotionScaling {
    private PotionScaling() {}

    static float amplifyDamage(float amount, int amplifier) {
        if (amount <= 0.0f) return amount;
        int level = amplifier == Integer.MAX_VALUE ? Integer.MAX_VALUE : Math.max(0, amplifier) + 1;
        return (float) Math.min(Float.MAX_VALUE, Math.scalb((double) amount, level));
    }

    static float reduceDamage(float amount, int amplifier) {
        double level = Math.max(0, amplifier) + 1.0;
        return amount * (float) Math.pow(0.2, level);
    }
}
