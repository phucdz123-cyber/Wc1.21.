package dev.hungg.effect;

import java.util.Locale;

public final class Fmt {
   private Fmt() {
   }

   public static String num(double value) {
      double rounded = Math.round(value * 100.0) / 100.0;
      return rounded == Math.rint(rounded) ? Long.toString((long)rounded) : String.format(Locale.ROOT, "%s", rounded);
   }

   public static String percent(double fraction) {
      return num(Math.abs(fraction) * 100.0);
   }
}
