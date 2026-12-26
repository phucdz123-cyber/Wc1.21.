package dev.hungg.data;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonPrimitive;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.TreeSet;

public final class JsonFields {
   private final JsonObject obj;
   private String path;
   private final Set<String> used = new HashSet<>();

   public JsonFields(JsonObject obj, String path) {
      this.obj = obj;
      this.path = path;
   }

   public static JsonFields of(JsonElement element, String path) {
      if (element != null && element.isJsonObject()) {
         return new JsonFields(element.getAsJsonObject(), path);
      } else {
         throw new DataException(path + ": expected a JSON object");
      }
   }

   public void label(String label) {
      this.path = this.path + " (" + label + ")";
   }

   public JsonObject raw() {
      return this.obj;
   }

   public boolean has(String key) {
      return this.obj.has(key) && !this.obj.get(key).isJsonNull();
   }

   private DataException fail(String key, String message) {
      return new DataException(this.path + ": " + key + ": " + message);
   }

   private JsonElement get(String key) {
      this.used.add(key);
      return this.has(key) ? this.obj.get(key) : null;
   }

   public String string(String key) {
      JsonElement e = this.get(key);
      if (e == null) {
         throw this.fail(key, "required field is missing");
      } else {
         return this.asString(key, e);
      }
   }

   public String string(String key, String def) {
      JsonElement e = this.get(key);
      return e == null ? def : this.asString(key, e);
   }

   private String asString(String key, JsonElement e) {
      if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isString()) {
         return e.getAsString();
      } else {
         throw this.fail(key, "expected a string");
      }
   }

   public boolean bool(String key, boolean def) {
      JsonElement e = this.get(key);
      if (e == null) {
         return def;
      } else if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isBoolean()) {
         return e.getAsBoolean();
      } else {
         throw this.fail(key, "expected true or false");
      }
   }

   public int integer(String key, int def, int min, int max) {
      JsonElement e = this.get(key);
      if (e == null) {
         return def;
      } else {
         double d = this.number(key, e);
         if (d != Math.rint(d)) {
            throw this.fail(key, "expected a whole number, got " + d);
         } else if (!(d < min) && !(d > max)) {
            return (int)d;
         } else {
            throw this.fail(key, "must be between " + min + " and " + max + ", got " + (long)d);
         }
      }
   }

   public double number(String key, double min, double max) {
      JsonElement e = this.get(key);
      if (e == null) {
         throw this.fail(key, "required field is missing");
      } else {
         double d = this.number(key, e);
         if (!(d < min) && !(d > max)) {
            return d;
         } else {
            throw this.fail(key, "must be between " + min + " and " + max + ", got " + d);
         }
      }
   }

   public double number(String key, double def, double min, double max) {
      JsonElement e = this.get(key);
      if (e == null) {
         return def;
      } else {
         double d = this.number(key, e);
         if (!(d < min) && !(d > max)) {
            return d;
         } else {
            throw this.fail(key, "must be between " + min + " and " + max + ", got " + d);
         }
      }
   }

   private double number(String key, JsonElement e) {
      if (e.isJsonPrimitive() && e.getAsJsonPrimitive().isNumber()) {
         double d = e.getAsDouble();
         if (!Double.isNaN(d) && !Double.isInfinite(d)) {
            return d;
         } else {
            throw this.fail(key, "expected a finite number");
         }
      } else {
         throw this.fail(key, "expected a number");
      }
   }

   public JsonObject object(String key) {
      JsonElement e = this.get(key);
      if (e == null) {
         throw this.fail(key, "required field is missing");
      } else if (!e.isJsonObject()) {
         throw this.fail(key, "expected an object");
      } else {
         return e.getAsJsonObject();
      }
   }

   public JsonObject optionalObject(String key) {
      JsonElement e = this.get(key);
      if (e == null) {
         return null;
      } else if (!e.isJsonObject()) {
         throw this.fail(key, "expected an object");
      } else {
         return e.getAsJsonObject();
      }
   }

   public JsonArray optionalArray(String key) {
      JsonElement e = this.get(key);
      if (e == null) {
         return null;
      } else if (!e.isJsonArray()) {
         throw this.fail(key, "expected a list");
      } else {
         return e.getAsJsonArray();
      }
   }

   public <E extends Enum<E>> E enumValue(String key, Class<E> type) {
      JsonElement e = this.get(key);
      if (e == null) {
         throw this.fail(key, "required field is missing (one of " + names(type) + ")");
      } else {
         return this.parseEnum(key, e, type);
      }
   }

   public <E extends Enum<E>> E enumValue(String key, Class<E> type, E def) {
      JsonElement e = this.get(key);
      return e == null ? def : this.parseEnum(key, e, type);
   }

   private <E extends Enum<E>> E parseEnum(String key, JsonElement e, Class<E> type) {
      String s = this.asString(key, e);

      try {
         return Enum.valueOf(type, s.toUpperCase(Locale.ROOT));
      } catch (IllegalArgumentException ex) {
         throw this.fail(key, "expected one of " + names(type) + ", got '" + s + "'");
      }
   }

   public static <E extends Enum<E>> String names(Class<E> type) {
      List<String> out = new ArrayList<>();

      for (E c : (Enum[])type.getEnumConstants()) {
         out.add(c.name().toLowerCase(Locale.ROOT));
      }

      return String.join(", ", out);
   }

   public List<String> strings(String key) {
      JsonElement e = this.get(key);
      if (e == null) {
         return List.of();
      }

      if (e.isJsonPrimitive()) {
         return List.of(this.asString(key, e));
      }

      if (!e.isJsonArray()) {
         throw this.fail(key, "expected a string or a list of strings");
      }

      List<String> out = new ArrayList<>();

      for (JsonElement item : e.getAsJsonArray()) {
         if (!item.isJsonPrimitive() || !((JsonPrimitive)item).isString()) {
            throw this.fail(key, "list items must be strings");
         }

         out.add(item.getAsString());
      }

      return out;
   }

   public <E extends Enum<E>> Set<E> enums(String key, Class<E> type) {
      Set<E> out = new LinkedHashSet<>();

      for (String s : this.strings(key)) {
         try {
            out.add(Enum.valueOf(type, s.toUpperCase(Locale.ROOT)));
         } catch (IllegalArgumentException ex) {
            throw this.fail(key, "expected values from " + names(type) + ", got '" + s + "'");
         }
      }

      return out;
   }

   public <E extends Enum<E>> List<E> enumList(String key, Class<E> type) {
      List<E> out = new ArrayList<>();

      for (String s : this.strings(key)) {
         try {
            out.add(Enum.valueOf(type, s.toUpperCase(Locale.ROOT)));
         } catch (IllegalArgumentException ex) {
            throw this.fail(key, "expected values from " + names(type) + ", got '" + s + "'");
         }
      }

      return out;
   }

   public void markUsed(String... keys) {
      this.used.addAll(List.of(keys));
   }

   public void warnUnused(DataProblems problems) {
      Set<String> unknown = new TreeSet<>(this.obj.keySet());
      unknown.removeAll(this.used);

      for (String key : unknown) {
         problems.warn(this.path + ": unknown field '" + key + "' (ignored)");
      }
   }

   public String path() {
      return this.path;
   }
}
