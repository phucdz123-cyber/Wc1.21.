package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

public final class ItemRestrictionEffect extends Effect implements Hooks.UseItem {
   private final String tag;
   private final String messageKey;
   private TagKey<Item> tagKey;

   private ItemRestrictionEffect(String key, String tag, String messageKey) {
      super(key);
      this.tag = tag;
      this.messageKey = messageKey;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      String tag = f.string("tag");
      if (Params.id(tag) == null) {
         throw new DataException("effect " + key + ": tag: '" + tag + "' is not a valid id");
      } else {
         return new ItemRestrictionEffect(key, tag, f.string("message_key", "wildcards.restricted.eat"));
      }
   }

   @Override
   public boolean allowUse(EffectContext ctx, ServerPlayer player, ItemStack stack) {
      if (!stack.has(DataComponents.FOOD)) {
         return true;
      }

      if (this.tagKey == null) {
         this.tagKey = TagKey.create(Registries.ITEM, Identifier.parse(this.tag));
      }

      if (!stack.is(this.tagKey)) {
         return true;
      }

      player.sendOverlayMessage(Component.translatable(this.messageKey));
      return false;
   }
}
