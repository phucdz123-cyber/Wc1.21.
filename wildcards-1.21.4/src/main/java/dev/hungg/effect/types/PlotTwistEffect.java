package dev.hungg.effect.types;

import com.google.gson.JsonObject;
import dev.hungg.core.Candidate;
import dev.hungg.core.CardPool;
import dev.hungg.core.Rarity;
import dev.hungg.core.SeededRng;
import dev.hungg.data.LangKeys;
import dev.hungg.data.Stacking;
import dev.hungg.effect.Effect;
import dev.hungg.effect.EffectContext;
import dev.hungg.effect.Hooks;
import dev.hungg.state.RunState;
import dev.hungg.trigger.Triggers;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class PlotTwistEffect extends Effect implements Hooks.Ticking {
   private PlotTwistEffect(String key) {
      super(key);
   }

   public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
      return new PlotTwistEffect(key);
   }

   @Override
   public void tick(EffectContext ctx) {
      String doneKey = this.key() + "/done";
      if (ctx.counter(doneKey) == 0L) {
         Triggers triggers = Triggers.current();
         if (triggers != null) {
            ctx.setCounter(doneKey, 1L);
            RunState run = ctx.run();
            SeededRng.Stream rng = SeededRng.stream(run.seedOrDerive(ctx.server().overworld().getSeed()), run.applied().size(), 0, 0, SeededRng.Purpose.WILD);
            List<Integer> withDebuff = new ArrayList<>();

            for (int i = 0; i < run.applied().size(); i++) {
               RunState.AppliedCard c = run.applied().get(i);
               if (c.comboId() == null && c.debuffId() != null) {
                  withDebuff.add(i);
               }
            }

            String removed = null;
            if (!withDebuff.isEmpty()) {
               int index = withDebuff.get(rng.nextInt(withDebuff.size()));
               RunState.AppliedCard card = run.applied().get(index);
               removed = card.debuffId();
               run.replaceApplied(index, new RunState.AppliedCard(card.rarity(), null, card.buffId(), null, card.pickIndex()));
            }

            CardPool pool = triggers.pool();
            String buff = this.drawFrom(pool, true, rng, removed);
            String debuff = this.drawFrom(pool, false, rng, removed);
            if (buff != null) {
               run.applyCard(new RunState.AppliedCard(this.rarityOf(pool, buff, true), null, buff, null, -1));
            }

            if (debuff != null) {
               run.applyCard(new RunState.AppliedCard(this.rarityOf(pool, debuff, false), null, null, debuff, -1));
            }

            this.announce(ctx, removed, buff, debuff);
            ctx.rebuild();
         }
      }
   }

   private String drawFrom(CardPool pool, boolean buff, SeededRng.Stream rng, String removed) {
      List<Candidate> all = new ArrayList<>();

      for (Rarity rarity : new Rarity[]{Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC}) {
         for (Candidate c : buff ? pool.buffs(rarity) : pool.debuffs(rarity)) {
            if (!c.id().equals(this.key()) && !c.id().equals(removed)) {
               all.add(c);
            }
         }
      }

      int total = all.stream().mapToInt(cx -> Math.max(1, cx.weight())).sum();
      if (total <= 0) {
         return null;
      }

      int roll = rng.nextInt(total);

      for (Candidate c : all) {
         roll -= Math.max(1, c.weight());
         if (roll < 0) {
            return c.id();
         }
      }

      return all.get(all.size() - 1).id();
   }

   private Rarity rarityOf(CardPool pool, String id, boolean buff) {
      for (Rarity rarity : new Rarity[]{Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC}) {
         for (Candidate c : buff ? pool.buffs(rarity) : pool.debuffs(rarity)) {
            if (c.id().equals(id)) {
               return rarity;
            }
         }
      }

      return Rarity.COMMON;
   }

   private static Component name(String id) {
      return Component.translatable(LangKeys.modifierName(id)).withStyle(ChatFormatting.WHITE);
   }

   private void announce(EffectContext ctx, String removed, String buff, String debuff) {
      Component message;
      if (removed != null) {
         message = Component.translatable(
            "wildcards.plot_twist.result",
            new Object[]{name(removed), buff == null ? Component.literal("-") : name(buff), debuff == null ? Component.literal("-") : name(debuff)}
         );
      } else {
         message = Component.translatable(
            "wildcards.plot_twist.result_none",
            new Object[]{buff == null ? Component.literal("-") : name(buff), debuff == null ? Component.literal("-") : name(debuff)}
         );
      }

      Component var8 = message.copy().withStyle(ChatFormatting.GOLD);

      for (ServerPlayer player : ctx.players()) {
         player.sendSystemMessage(var8);
         player.level().playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8F, 1.5F);
      }
   }
}
