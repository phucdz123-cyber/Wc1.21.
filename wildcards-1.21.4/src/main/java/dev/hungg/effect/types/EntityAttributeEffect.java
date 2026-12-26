package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.data.DataException;
import dev.hungg.data.JsonFields;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Fmt;
import dev.hungg.effect.Hooks;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.world.entity.ai.attributes.AttributeInstance;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.level.entity.EntityTypeTest;

public final class EntityAttributeEffect extends Effect implements Hooks.EntityLoad {
   public static final String ALL_MOBS = "all_mobs";
   private final String entityType;
   private final String attribute;
   private final AttributeEffect.Op op;
   private final double amount;
   private Holder<Attribute> holder;
   private EntityType<?> type;

   private EntityAttributeEffect(String key, String entityType, String attribute, AttributeEffect.Op op, double amount) {
      super(key);
      this.entityType = entityType;
      this.attribute = attribute;
      this.op = op;
      this.amount = amount;
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      JsonFields f = Params.fields(key, applications.get(0));
      String entity = f.string("entity_type");
      if (!entity.equals("all_mobs") && Params.id(entity) == null) {
         throw new DataException("effect " + key + ": entity_type: '" + entity + "' is not a valid id");
      } else {
         return new EntityAttributeEffect(
            key,
            entity,
            f.string("attribute"),
            f.enumValue("operation", AttributeEffect.Op.class, AttributeEffect.Op.ADD_VALUE),
            Params.sum(key, applications, "value", -1000.0, 1000.0)
         );
      }
   }

   public static String checkInGame(JsonObject params) {
      String error = Params.checkAttribute(params, "attribute");
      if (error != null) {
         return error;
      }

      if (params.has("entity_type") && params.get("entity_type").isJsonPrimitive() && !params.get("entity_type").getAsString().equals("all_mobs")) {
         Identifier id = Params.id(params.get("entity_type").getAsString());
         if (id != null && BuiltInRegistries.ENTITY_TYPE.get(id).isEmpty()) {
            return "entity_type: unknown entity type '" + id + "'";
         }
      }

      return null;
   }

   private Identifier modifierId() {
      return Identifier.fromNamespaceAndPath("wildcards", "effect/" + this.key().replace(':', '/'));
   }

   private Holder<Attribute> holder() {
      if (this.holder == null) {
         this.holder = Params.attribute(this.attribute);
      }

      return this.holder;
   }

   private boolean all() {
      return this.entityType.equals("all_mobs");
   }

   private List<Entity> existing(ServerLevel level) {
      return this.all()
         ? new ArrayList<>(level.getEntities(EntityTypeTest.forClass(Mob.class), e -> true))
         : new ArrayList<>(level.getEntities(this.type(), e -> true));
   }

   private boolean matches(Entity entity) {
      return this.all() ? entity instanceof Mob : entity.getType() == this.type();
   }

   private EntityType<?> type() {
      if (this.type == null) {
         this.type = (EntityType<?>)BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(this.entityType));
      }

      return this.type;
   }

   @Override
   public void apply(EffectContext ctx) {
      for (ServerLevel level : ctx.server().getAllLevels()) {
         this.existing(level).forEach(e -> this.applyTo(e));
      }
   }

   @Override
   public void remove(EffectContext ctx) {
      for (ServerLevel level : ctx.server().getAllLevels()) {
         this.existing(level).forEach(e -> {
            if (e instanceof LivingEntity living) {
               AttributeInstance instance = living.getAttribute(this.holder());
               if (instance != null) {
                  instance.removeModifier(this.modifierId());
               }

               if (living.getHealth() > living.getMaxHealth()) {
                  living.setHealth(living.getMaxHealth());
               }
            }
         });
      }
   }

   @Override
   public void onEntityLoad(EffectContext ctx, Entity entity) {
      if (this.matches(entity)) {
         this.applyTo(entity);
      }
   }

   private void applyTo(Entity entity) {
      if (entity instanceof LivingEntity living) {
         AttributeInstance instance = living.getAttribute(this.holder());
         if (instance != null) {
            AttributeModifier existing = instance.getModifier(this.modifierId());
            if (existing == null || existing.amount() != this.amount || existing.operation() != this.op.operation) {
               float before = living.getMaxHealth();
               instance.addOrReplacePermanentModifier(new AttributeModifier(this.modifierId(), this.amount, this.op.operation));
               float gained = living.getMaxHealth() - before;
               if (this.holder() == Attributes.MAX_HEALTH && gained > 0.0F) {
                  living.heal(gained);
               }
            }
         }
      }
   }

   @Override
   public List<String> describeArgs() {
      return List.of(this.op == AttributeEffect.Op.ADD_VALUE ? Fmt.num(Math.abs(this.amount)) : Fmt.percent(this.amount));
   }
}
