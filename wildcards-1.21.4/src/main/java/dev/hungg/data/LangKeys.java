package dev.hungg.data;

public final class LangKeys {
   private LangKeys() {
   }

   private static String dotted(String id) {
      return id.replace(':', '.').replace('/', '.');
   }

   public static String modifierName(String id) {
      return "modifier." + dotted(id) + ".name";
   }

   public static String modifierDescription(String id) {
      return "modifier." + dotted(id) + ".desc";
   }

   public static String legendaryName(String id) {
      return "legendary." + dotted(id) + ".name";
   }

   public static String legendaryBuff(String id) {
      return "legendary." + dotted(id) + ".buff";
   }

   public static String legendaryDebuff(String id) {
      return "legendary." + dotted(id) + ".debuff";
   }
}
