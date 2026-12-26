/*
 * Decompiled with CFR 0.152.
 */
package dev.hungg.core;

public record Candidate(String id, int weight, double hideChance) {
    public Candidate(String id, int weight) {
        this(id, weight, 0.0);
    }
}

