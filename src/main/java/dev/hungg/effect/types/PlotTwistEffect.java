/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  com.google.gson.JsonObject
 *  net.minecraft.ChatFormatting
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.server.level.ServerPlayer
 *  net.minecraft.sounds.SoundEvent
 *  net.minecraft.sounds.SoundEvents
 *  net.minecraft.sounds.SoundSource
 */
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
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

public final class PlotTwistEffect
extends Effect
implements Hooks.Ticking {
    private PlotTwistEffect(String key) {
        super(key);
    }

    public static Effect create(String key, Stacking stacking, List<JsonObject> applications) {
        return new PlotTwistEffect(key);
    }

    @Override
    public void tick(EffectContext ctx) {
        String doneKey = this.key() + "/done";
        if (ctx.counter(doneKey) != 0L) {
            return;
        }
        Triggers triggers = Triggers.current();
        if (triggers == null) {
            return;
        }
        ctx.setCounter(doneKey, 1L);
        RunState run = ctx.run();
        SeededRng.Stream rng = SeededRng.stream(run.seedOrDerive(ctx.server().overworld().getSeed()), run.applied().size(), 0, 0, SeededRng.Purpose.WILD);
        ArrayList<Integer> withDebuff = new ArrayList<Integer>();
        for (int i = 0; i < run.applied().size(); ++i) {
            RunState.AppliedCard c = run.applied().get(i);
            if (c.comboId() != null || c.debuffId() == null) continue;
            withDebuff.add(i);
        }
        String removed = null;
        if (!withDebuff.isEmpty()) {
            int index = (Integer)withDebuff.get(rng.nextInt(withDebuff.size()));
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

    private String drawFrom(CardPool pool, boolean buff, SeededRng.Stream rng, String removed) {
        ArrayList<Candidate> all = new ArrayList<Candidate>();
        for (Rarity rarity : new Rarity[]{Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC}) {
            for (Candidate c2 : buff ? pool.buffs(rarity) : pool.debuffs(rarity)) {
                if (c2.id().equals(this.key()) || c2.id().equals(removed)) continue;
                all.add(c2);
            }
        }
        int total = all.stream().mapToInt(c -> Math.max(1, c.weight())).sum();
        if (total <= 0) {
            return null;
        }
        int roll = rng.nextInt(total);
        for (Candidate c3 : all) {
            if ((roll -= Math.max(1, c3.weight())) >= 0) continue;
            return c3.id();
        }
        return ((Candidate)all.get(all.size() - 1)).id();
    }

    private Rarity rarityOf(CardPool pool, String id, boolean buff) {
        for (Rarity rarity : new Rarity[]{Rarity.COMMON, Rarity.UNCOMMON, Rarity.RARE, Rarity.EPIC}) {
            for (Candidate c : buff ? pool.buffs(rarity) : pool.debuffs(rarity)) {
                if (!c.id().equals(id)) continue;
                return rarity;
            }
        }
        return Rarity.COMMON;
    }

    private static Component name(String id) {
        return Component.translatable((String)LangKeys.modifierName(id)).withStyle(ChatFormatting.WHITE);
    }

    private void announce(EffectContext ctx, String removed, String buff, String debuff) {
        MutableComponent message = removed != null ? Component.translatable((String)"wildcards.plot_twist.result", (Object[])new Object[]{PlotTwistEffect.name(removed), buff == null ? Component.literal((String)"-") : PlotTwistEffect.name(buff), debuff == null ? Component.literal((String)"-") : PlotTwistEffect.name(debuff)}) : Component.translatable((String)"wildcards.plot_twist.result_none", (Object[])new Object[]{buff == null ? Component.literal((String)"-") : PlotTwistEffect.name(buff), debuff == null ? Component.literal((String)"-") : PlotTwistEffect.name(debuff)});
        message = message.copy().withStyle(ChatFormatting.GOLD);
        for (ServerPlayer player : ctx.players()) {
            player.sendSystemMessage((Component)message);
            player.level().playSound(null, player.blockPosition(), (SoundEvent)SoundEvents.NOTE_BLOCK_CHIME.value(), SoundSource.PLAYERS, 0.8f, 1.5f);
        }
    }
}

