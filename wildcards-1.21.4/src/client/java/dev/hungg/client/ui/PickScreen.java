package dev.hungg.client.ui;

import dev.hungg.client.ClientRun;
import dev.hungg.core.Rarity;
import dev.hungg.network.CardView;
import dev.hungg.network.ChoosePayload;
import dev.hungg.network.PickStatePayload;
import dev.hungg.network.RerollPayload;
import dev.hungg.network.VoteStatePayload;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.PlayerFaceExtractor;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.util.Util;

public class PickScreen extends Screen {
   private static final int GAP = 14;
   private static final int ESCAPE = 256;
   private final float[] hover = new float[8];
   private final Button[] rerollButtons = new Button[8];
   private long lastFrame = Util.getMillis();
   private int chosenSlot = -1;
   private long chosenAt;
   private int myVote = -1;
   private int votePickIndex = -1;
   private float voteTotal = 15.0F;

   public PickScreen() {
      super(Component.translatable("wildcards.pick.title"));
   }

   public boolean isPauseScreen() {
      return true;
   }

   public boolean shouldCloseOnEsc() {
      return false;
   }

   public boolean keyPressed(KeyEvent event) {
      if (event.key() == 256) {
         this.minecraft.gui.setScreen(new PauseScreen(true));
         return true;
      } else {
         return super.keyPressed(event);
      }
   }

   protected void init() {
      PickStatePayload pick = ClientRun.pick();
      if (pick != null) {
         for (int i = 0; i < pick.cards().size() && i < this.rerollButtons.length; i++) {
            int slot = i;
            this.rerollButtons[i] = (Button)this.addRenderableWidget(
               Button.builder(Component.translatable("wildcards.pick.reroll", new Object[]{pick.rerolls()}), b -> {
                  ClientPlayNetworking.send(new RerollPayload(ClientRun.pick().pickIndex(), slot));
                  UiSound.reroll();
               }).bounds(0, 0, 72, 18).build()
            );
         }

         this.layoutButtons();
      }
   }

   private float scale() {
      PickStatePayload pick = ClientRun.pick();
      int count = pick == null ? 3 : Math.max(1, pick.cards().size());
      float byHeight = Math.min(1.45F, (this.height - 125.0F) / 156.0F);
      float byWidth = (this.width - 30.0F) / (count * 100 + (count - 1) * 14);
      return Math.max(0.5F, Math.min(byHeight, byWidth));
   }

   private float centerX(int slot, int count, float scale) {
      float total = (count * 100 + (count - 1) * 14) * scale;
      return (this.width - total) / 2.0F + (50.0F + slot * 114) * scale;
   }

   private float centerY(float scale) {
      return this.height / 2.0F - 10.0F;
   }

   private boolean voting() {
      return ClientRun.votes() != null;
   }

   private int facesRow() {
      return this.voting() ? 14 : 0;
   }

   private int belowButtons(float scale) {
      return (int)(this.centerY(scale) + 156.0F * scale / 2.0F + 8.0F + this.facesRow() + 18.0F + 6.0F);
   }

   private void layoutButtons() {
      PickStatePayload pick = ClientRun.pick();
      if (pick != null) {
         float s = this.scale();
         int count = pick.cards().size();

         for (int i = 0; i < count && i < this.rerollButtons.length; i++) {
            if (this.rerollButtons[i] != null) {
               this.rerollButtons[i].setX((int)(this.centerX(i, count, s) - this.rerollButtons[i].getWidth() / 2.0F));
               this.rerollButtons[i].setY((int)(this.centerY(s) + 156.0F * s / 2.0F + 8.0F + this.facesRow()));
            }
         }
      }
   }

   private float flip(int slot, long now) {
      ClientRun.Anim anim = ClientRun.anim();
      if (anim == null) {
         return 1.0F;
      }

      float t = (float)(now - anim.flipStart[slot]) / 450.0F;
      float p = Math.max(0.0F, Math.min(1.0F, t));
      return p * p * (3.0F - 2.0F * p);
   }

   private boolean flipDone(int slot, long now) {
      ClientRun.Anim anim = ClientRun.anim();
      return anim == null || now - anim.flipStart[slot] >= 450L;
   }

   private void playSounds(PickStatePayload pick, long now) {
      ClientRun.Anim anim = ClientRun.anim();
      if (anim != null) {
         for (int i = 0; i < pick.cards().size(); i++) {
            if (now >= anim.flipStart[i] && !anim.flipSoundPlayed[i]) {
               anim.flipSoundPlayed[i] = true;
               UiSound.flip(i);
            }

            if (this.flip(i, now) >= 0.5F && !anim.stingPlayed[i]) {
               anim.stingPlayed[i] = true;
               UiSound.reveal(pick.cards().get(i).rarity());
               if (pick.cards().get(i).rarity() == Rarity.LEGENDARY) {
                  anim.shakeUntil = now + 500L;
               }
            }
         }
      }
   }

   public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
      g.fillGradient(0, 0, this.width, this.height, -804780016, -535820264);
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
      PickStatePayload pick = ClientRun.pick();
      if (pick != null) {
         long now = Util.getMillis();
         float dt = (float)Math.min(50L, now - this.lastFrame);
         this.lastFrame = now;
         this.playSounds(pick, now);
         if (this.chosenSlot >= 0 && now - this.chosenAt > 2500L) {
            this.chosenSlot = -1;
         }

         float s = this.scale();
         int count = pick.cards().size();
         ClientRun.Anim anim = ClientRun.anim();
         float shakeX = 0.0F;
         float shakeY = 0.0F;
         if (anim != null && now < anim.shakeUntil) {
            float strength = (float)(anim.shakeUntil - now) / 500.0F * 3.0F;
            shakeX = (float)(Math.sin(now * 0.09) * strength);
            shakeY = (float)(Math.cos(now * 0.13) * strength);
         }

         g.pose().pushMatrix();
         g.pose().translate(shakeX, shakeY);
         g.centeredText(this.font, this.title.copy().withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.GOLD}), this.width / 2, 14, -1);
         g.centeredText(this.font, sourceLabel(pick.source()), this.width / 2, 28, -5723976);
         if (this.voting()) {
            this.drawTimer(g);
         }

         CardView tooltipCard = null;

         for (int i = 0; i < count; i++) {
            float cx = this.centerX(i, count, s);
            float cy = this.centerY(s);
            boolean ready = this.flipDone(i, now) && this.chosenSlot < 0;
            boolean over = ready && this.insideCard(mouseX, mouseY, cx, cy, s);
            this.hover[i] = this.hover[i] + ((over ? 1.0F : 0.0F) - this.hover[i]) * Math.min(1.0F, dt / 90.0F);
            CardView reveal = ClientRun.revealed(i);
            CardView shown = reveal != null ? reveal : pick.cards().get(i);
            CardArt.consumeTruncated();
            this.drawCard(g, shown, i, cx, cy, s, now, mouseX);
            if (CardArt.consumeTruncated() && over) {
               tooltipCard = shown;
            }
         }

         this.drawVotes(g, pick, s, count);
         g.pose().popMatrix();
         this.layoutButtons();
         boolean allDone = true;

         for (int i = 0; i < count; i++) {
            allDone &= this.flipDone(i, now);
         }

         for (int i = 0; i < count && i < this.rerollButtons.length; i++) {
            if (this.rerollButtons[i] != null) {
               this.rerollButtons[i].setMessage(Component.translatable("wildcards.pick.reroll", new Object[]{pick.rerolls()}));
               this.rerollButtons[i].active = allDone && pick.rerolls() > 0 && this.chosenSlot < 0;
            }
         }

         super.extractRenderState(g, mouseX, mouseY, a);
         if (tooltipCard != null) {
            List<FormattedCharSequence> lines = new ArrayList<>();

            for (Component part : CardArt.fullText(tooltipCard)) {
               lines.addAll(this.font.split(part, 230));
            }

            g.setTooltipForNextFrame(lines, mouseX, mouseY);
         }

         Component hint = this.chosenSlot >= 0
            ? Component.empty()
            : Component.translatable(this.voting() ? "wildcards.pick.hint_vote" : "wildcards.pick.hint_click");
         int textY = this.belowButtons(s);
         g.centeredText(this.font, hint, this.width / 2, textY, -7829344);
         if (pick.queued() > 0) {
            g.centeredText(
               this.font,
               Component.translatable("wildcards.queue.waiting", new Object[]{pick.queued()}).withStyle(ChatFormatting.YELLOW),
               this.width / 2,
               textY + 12,
               -1
            );
         }
      }
   }

   private void drawCard(GuiGraphicsExtractor g, CardView view, int slot, float cx, float cy, float s, long now, int mouseX) {
      float p = this.flip(slot, now);
      float angle = (float)(Math.PI * p);
      float widthFactor = (float)Math.abs(Math.cos(angle));
      boolean faceUp = p >= 0.5F;
      float h = this.hover[slot];
      float tilt = h * ((mouseX - cx) / (100.0F * s / 2.0F)) * 0.06F;
      float lift = -7.0F * h;
      float pop = slot == this.chosenSlot ? 1.07F : 1.0F;
      boolean dim = this.chosenSlot >= 0 && slot != this.chosenSlot;
      boolean mine = slot == this.chosenSlot || slot == this.myVote;
      g.pose().pushMatrix();
      g.pose().translate(cx, cy + lift);
      g.pose().rotate(tilt);
      g.pose().scale(s * pop * Math.max(0.02F, widthFactor * (1.0F + 0.04F * h)), s * pop * (1.0F + 0.04F * h));
      g.pose().translate(-50.0F, -78.0F);
      if (faceUp) {
         CardArt.drawFace(g, this.font, view, Util.getMillis());
      } else {
         CardArt.drawBack(g, this.font);
      }

      if (dim) {
         g.fill(0, 0, 100, 156, -1610612720);
      }

      if (mine) {
         g.outline(-2, -2, 104, 160, -8080);
      }

      g.pose().popMatrix();
   }

   private boolean insideCard(double mx, double my, float cx, float cy, float s) {
      return Math.abs(mx - cx) <= 100.0F * s / 2.0F && Math.abs(my - cy) <= 156.0F * s / 2.0F;
   }

   private void drawTimer(GuiGraphicsExtractor g) {
      PickStatePayload pick = ClientRun.pick();
      if (pick.pickIndex() != this.votePickIndex) {
         this.votePickIndex = pick.pickIndex();
         this.myVote = -1;
         this.voteTotal = 0.0F;
      }

      float left = ClientRun.voteSecondsLeft();
      this.voteTotal = Math.max(this.voteTotal, left);
      int barW = 110;
      Component label = Component.translatable("wildcards.pick.time_left", new Object[]{(int)Math.ceil(left)});
      int gap = 6;
      int x = this.width / 2 - (barW + gap + this.font.width(label)) / 2;
      int y = 40;
      g.fill(x, y, x + barW, y + 4, 1728053247);
      int color = left < 5.0F ? -38037 : -12192;
      g.fill(x, y, x + (int)(barW * Math.min(1.0F, left / Math.max(1.0F, this.voteTotal))), y + 4, color);
      g.text(this.font, label, x + barW + gap, y - 2, color, false);
   }

   private void drawVotes(GuiGraphicsExtractor g, PickStatePayload pick, float s, int count) {
      VoteStatePayload votes = ClientRun.votes();
      if (votes != null && this.minecraft.getConnection() != null) {
         int[] placed = new int[count];

         for (VoteStatePayload.Vote vote : votes.votes()) {
            if (vote.slot() >= 0 && vote.slot() < count) {
               PlayerInfo info = this.minecraft.getConnection().getPlayerInfo(vote.player());
               if (info != null) {
                  int n = placed[vote.slot()]++;
                  int perRow = Math.max(1, (int)(100.0F * s / 14.0F));
                  int x = (int)(this.centerX(vote.slot(), count, s) - 100.0F * s / 2.0F) + n % perRow * 14;
                  int y = (int)(this.centerY(s) + 156.0F * s / 2.0F + 3.0F) + n / perRow * 13;
                  PlayerFaceExtractor.extractRenderState(g, info.getSkin(), x, y, 11);
               }
            }
         }
      }
   }

   private static Component sourceLabel(String source) {
      String key = "wildcards.source." + source.replace(':', '.');
      return Component.translatableWithFallback(key, source).copy().withStyle(ChatFormatting.ITALIC);
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (super.mouseClicked(event, doubleClick)) {
         return true;
      }

      PickStatePayload pick = ClientRun.pick();
      if (pick != null && this.chosenSlot < 0 && event.button() <= 1) {
         boolean voting = this.voting();
         long now = Util.getMillis();
         float s = this.scale();
         List<CardView> cards = pick.cards();

         for (int i = 0; i < cards.size(); i++) {
            if (this.flipDone(i, now) && this.insideCard(event.x(), event.y(), this.centerX(i, cards.size(), s), this.centerY(s), s)) {
               if (voting) {
                  this.myVote = i;
                  UiSound.click();
               } else {
                  this.chosenSlot = i;
                  this.chosenAt = now;
                  UiSound.chosen();
               }

               ClientPlayNetworking.send(new ChoosePayload(pick.pickIndex(), i));
               return true;
            }
         }

         return false;
      } else {
         return false;
      }
   }
}
