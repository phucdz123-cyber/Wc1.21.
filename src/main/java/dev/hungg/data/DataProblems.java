/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  org.slf4j.Logger
 */
package dev.hungg.data;

import java.util.ArrayList;
import java.util.List;
import org.slf4j.Logger;

public final class DataProblems {
    private final List<String> errors = new ArrayList<String>();
    private final List<String> warnings = new ArrayList<String>();

    public void error(String message) {
        this.errors.add(message);
    }

    public void warn(String message) {
        this.warnings.add(message);
    }

    public List<String> errors() {
        return List.copyOf(this.errors);
    }

    public List<String> warnings() {
        return List.copyOf(this.warnings);
    }

    public boolean hasErrors() {
        return !this.errors.isEmpty();
    }

    public void logTo(Logger logger) {
        for (String w : this.warnings) {
            logger.warn(w);
        }
        for (String e : this.errors) {
            logger.error(e);
        }
    }
}

