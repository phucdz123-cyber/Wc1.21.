/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.minecraft.client.Minecraft
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.util.Util
 */
package dev.hungg.client;

import dev.hungg.client.ui.PickScreen;
import dev.hungg.network.ActiveEntry;
import dev.hungg.network.CardView;
import dev.hungg.network.PickStatePayload;
import dev.hungg.network.RevealPayload;
import dev.hungg.network.RunSyncPayload;
import dev.hungg.network.VoteStatePayload;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.util.Util;

public final class ClientRun {
    private static final RunSyncPayload EMPTY_SYNC;
    private static PickStatePayload pick;
    private static Anim anim;
    private static RunSyncPayload sync;
    private static boolean bloodMoon;
    private static Set<String> activeIds;
    private static float shakeScale;
    private static VoteStatePayload votes;
    private static long votesAt;
    private static final Map<Integer, CardView> REVEALED;

    private ClientRun() {
    }

    public static PickStatePayload pick() {
        return pick;
    }

    public static Anim anim() {
        return anim;
    }

    public static RunSyncPayload sync() {
        return sync;
    }

    public static void onPickState(Minecraft client, PickStatePayload payload) {
        if (!payload.open()) {
            pick = null;
            anim = null;
            votes = null;
            REVEALED.clear();
            if (client.gui.screen() instanceof PickScreen) {
                client.gui.setScreen(null);
            }
            return;
        }
        boolean sameAsBefore = pick != null && pick.pickIndex() == payload.pickIndex() && anim != null && ClientRun.anim.flipStart.length == payload.cards().size();
        pick = payload;
        if (!sameAsBefore) {
            anim = new Anim(payload.cards().size(), Util.getMillis());
        } else if (payload.changedSlot() >= 0 && payload.changedSlot() < payload.cards().size()) {
            anim.reflip(payload.changedSlot());
            REVEALED.remove(payload.changedSlot());
        }
        if (!sameAsBefore) {
            REVEALED.clear();
        }
        if (!(client.gui.screen() instanceof PickScreen)) {
            client.gui.setScreen((Screen)new PickScreen());
        }
    }

    public static boolean has(String id) {
        return activeIds.contains(id);
    }

    public static boolean bloodMoon() {
        return bloodMoon;
    }

    public static void onSync(RunSyncPayload payload) {
        sync = payload;
        activeIds = payload.active().stream().map(ActiveEntry::id).collect(Collectors.toSet());
        shakeScale = ClientRun.shakeScaleOf(payload);
        bloodMoon = payload.active().stream().anyMatch(e -> e.kind() == 0 && e.id().equals("wildcards:blood_moon"));
        if (pick != null) {
            pick = new PickStatePayload(true, pick.pickIndex(), pick.source(), pick.cards(), -1, payload.rerolls(), payload.queued());
        }
    }

    public static float shakeScale() {
        return shakeScale;
    }

    private static float shakeScaleOf(RunSyncPayload payload) {
        for (ActiveEntry e : payload.active()) {
            if (e.kind() != 0 || !e.id().equals("wildcards:camera_shake") || e.args().isEmpty()) continue;
            try {
                return 1.0f + Float.parseFloat(e.args().get(0)) * (float)Math.max(1, e.stacks()) / 100.0f;
            }
            catch (NumberFormatException numberFormatException) {
            }
        }
        return 1.0f;
    }

    public static void onVotes(VoteStatePayload payload) {
        votes = payload;
        votesAt = Util.getMillis();
    }

    public static void onReveal(RevealPayload payload) {
        if (pick != null && pick.pickIndex() == payload.pickIndex()) {
            REVEALED.put(payload.slot(), payload.card());
        }
    }

    public static VoteStatePayload votes() {
        return votes != null && votes.voting() && pick != null && votes.pickIndex() == pick.pickIndex() ? votes : null;
    }

    public static float voteSecondsLeft() {
        if (votes == null) {
            return 0.0f;
        }
        return Math.max(0.0f, (float)votes.ticksLeft() / 20.0f - (float)(Util.getMillis() - votesAt) / 1000.0f);
    }

    public static CardView revealed(int slot) {
        return REVEALED.get(slot);
    }

    public static void reset() {
        votes = null;
        REVEALED.clear();
        pick = null;
        anim = null;
        sync = EMPTY_SYNC;
        bloodMoon = false;
        activeIds = Set.of();
        shakeScale = 1.0f;
    }

    static {
        sync = EMPTY_SYNC = new RunSyncPayload(List.of(), 0, 0, 0.0, 0);
        activeIds = Set.of();
        shakeScale = 1.0f;
        REVEALED = new HashMap<Integer, CardView>();
    }

    public static final class Anim {
        public static final int FLIP_MS = 450;
        public final long[] flipStart;
        public final boolean[] flipSoundPlayed;
        public final boolean[] stingPlayed;
        public long shakeUntil;

        Anim(int cards, long openedAt) {
            this.flipStart = new long[cards];
            this.flipSoundPlayed = new boolean[cards];
            this.stingPlayed = new boolean[cards];
            for (int i = 0; i < cards; ++i) {
                this.flipStart[i] = openedAt + 350L + (long)i * 280L;
            }
        }

        public void reflip(int slot) {
            this.flipStart[slot] = Util.getMillis();
            this.flipSoundPlayed[slot] = false;
            this.stingPlayed[slot] = false;
        }
    }
}

