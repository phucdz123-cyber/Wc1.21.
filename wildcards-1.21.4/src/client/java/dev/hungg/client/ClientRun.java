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
import net.minecraft.util.Util;

public final class ClientRun {
   private static final RunSyncPayload EMPTY_SYNC = new RunSyncPayload(List.of(), 0, 0, 0.0, 0);
   private static PickStatePayload pick;
   private static ClientRun.Anim anim;
   private static RunSyncPayload sync = EMPTY_SYNC;
   private static boolean bloodMoon;
   private static Set<String> activeIds = Set.of();
   private static float shakeScale = 1.0F;
   private static VoteStatePayload votes;
   private static long votesAt;
   private static final Map<Integer, CardView> REVEALED = new HashMap<>();

   private ClientRun() {
   }

   public static PickStatePayload pick() {
      return pick;
   }

   public static ClientRun.Anim anim() {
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
      } else {
         boolean sameAsBefore = pick != null && pick.pickIndex() == payload.pickIndex() && anim != null && anim.flipStart.length == payload.cards().size();
         pick = payload;
         if (!sameAsBefore) {
            anim = new ClientRun.Anim(payload.cards().size(), Util.getMillis());
         } else if (payload.changedSlot() >= 0 && payload.changedSlot() < payload.cards().size()) {
            anim.reflip(payload.changedSlot());
            REVEALED.remove(payload.changedSlot());
         }

         if (!sameAsBefore) {
            REVEALED.clear();
         }

         if (!(client.gui.screen() instanceof PickScreen)) {
            client.gui.setScreen(new PickScreen());
         }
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
      shakeScale = shakeScaleOf(payload);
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
         if (e.kind() == 0 && e.id().equals("wildcards:camera_shake") && !e.args().isEmpty()) {
            try {
               return 1.0F + Float.parseFloat(e.args().get(0)) * Math.max(1, e.stacks()) / 100.0F;
            } catch (NumberFormatException var4) {
            }
         }
      }

      return 1.0F;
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
      return votes == null ? 0.0F : Math.max(0.0F, votes.ticksLeft() / 20.0F - (float)(Util.getMillis() - votesAt) / 1000.0F);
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
      shakeScale = 1.0F;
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

         for (int i = 0; i < cards; i++) {
            this.flipStart[i] = openedAt + 350L + i * 280L;
         }
      }

      public void reflip(int slot) {
         this.flipStart[slot] = Util.getMillis();
         this.flipSoundPlayed[slot] = false;
         this.stingPlayed[slot] = false;
      }
   }
}
