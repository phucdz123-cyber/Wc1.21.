/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
 *  net.minecraft.ChatFormatting
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.components.Button
 *  net.minecraft.client.gui.components.PlayerFaceExtractor
 *  net.minecraft.client.gui.components.events.GuiEventListener
 *  net.minecraft.client.gui.screens.PauseScreen
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.input.KeyEvent
 *  net.minecraft.client.input.MouseButtonEvent
 *  net.minecraft.client.multiplayer.PlayerInfo
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload
 *  net.minecraft.util.Util
 *  net.minecraft.world.entity.player.PlayerSkin
 */
package dev.hungg.client.ui;

import dev.hungg.client.ClientRun;
import dev.hungg.client.ui.CardArt;
import dev.hungg.client.ui.UiSound;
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
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.PauseScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.Util;
import net.minecraft.world.entity.player.PlayerSkin;

public class PickScreen
extends Screen {
    private static final int GAP = 14;
    private static final int ESCAPE = 256;
    private final float[] hover = new float[8];
    private final Button[] rerollButtons = new Button[8];
    private long lastFrame = Util.getMillis();
    private int chosenSlot = -1;
    private long chosenAt;
    private int myVote = -1;
    private int votePickIndex = -1;
    private float voteTotal = 15.0f;

    public PickScreen() {
        super((Component)Component.translatable((String)"wildcards.pick.title"));
    }

    public boolean isPauseScreen() {
        return true;
    }

    public boolean shouldCloseOnEsc() {
        return false;
    }

    public boolean keyPressed(KeyEvent event) {
        if (event.key() == 256) {
            this.minecraft.gui.setScreen((Screen)new PauseScreen(true));
            return true;
        }
        return super.keyPressed(event);
    }

    protected void init() {
        PickStatePayload pick = ClientRun.pick();
        if (pick == null) {
            return;
        }
        for (int i = 0; i < pick.cards().size() && i < this.rerollButtons.length; ++i) {
            int slot = i;
            this.rerollButtons[i] = (Button)this.addRenderableWidget((GuiEventListener)Button.builder((Component)Component.translatable((String)"wildcards.pick.reroll", (Object[])new Object[]{pick.rerolls()}), b -> {
                ClientPlayNetworking.send((CustomPacketPayload)new RerollPayload(ClientRun.pick().pickIndex(), slot));
                UiSound.reroll();
            }).bounds(0, 0, 72, 18).build());
        }
        this.layoutButtons();
    }

    private float scale() {
        PickStatePayload pick = ClientRun.pick();
        int count = pick == null ? 3 : Math.max(1, pick.cards().size());
        float byHeight = Math.min(1.45f, ((float)this.height - 125.0f) / 156.0f);
        float byWidth = ((float)this.width - 30.0f) / (float)(count * 100 + (count - 1) * 14);
        return Math.max(0.5f, Math.min(byHeight, byWidth));
    }

    private float centerX(int slot, int count, float scale) {
        float total = (float)(count * 100 + (count - 1) * 14) * scale;
        return ((float)this.width - total) / 2.0f + (50.0f + (float)(slot * 114)) * scale;
    }

    private float centerY(float scale) {
        return (float)this.height / 2.0f - 10.0f;
    }

    private boolean voting() {
        return ClientRun.votes() != null;
    }

    private int facesRow() {
        return this.voting() ? 14 : 0;
    }

    private int belowButtons(float scale) {
        return (int)(this.centerY(scale) + 156.0f * scale / 2.0f + 8.0f + (float)this.facesRow() + 18.0f + 6.0f);
    }

    private void layoutButtons() {
        PickStatePayload pick = ClientRun.pick();
        if (pick == null) {
            return;
        }
        float s = this.scale();
        int count = pick.cards().size();
        for (int i = 0; i < count && i < this.rerollButtons.length; ++i) {
            if (this.rerollButtons[i] == null) continue;
            this.rerollButtons[i].setX((int)(this.centerX(i, count, s) - (float)this.rerollButtons[i].getWidth() / 2.0f));
            this.rerollButtons[i].setY((int)(this.centerY(s) + 156.0f * s / 2.0f + 8.0f + (float)this.facesRow()));
        }
    }

    private float flip(int slot, long now) {
        ClientRun.Anim anim = ClientRun.anim();
        if (anim == null) {
            return 1.0f;
        }
        float t = (float)(now - anim.flipStart[slot]) / 450.0f;
        float p = Math.max(0.0f, Math.min(1.0f, t));
        return p * p * (3.0f - 2.0f * p);
    }

    private boolean flipDone(int slot, long now) {
        ClientRun.Anim anim = ClientRun.anim();
        return anim == null || now - anim.flipStart[slot] >= 450L;
    }

    private void playSounds(PickStatePayload pick, long now) {
        ClientRun.Anim anim = ClientRun.anim();
        if (anim == null) {
            return;
        }
        for (int i = 0; i < pick.cards().size(); ++i) {
            if (now >= anim.flipStart[i] && !anim.flipSoundPlayed[i]) {
                anim.flipSoundPlayed[i] = true;
                UiSound.flip(i);
            }
            if (!(this.flip(i, now) >= 0.5f) || anim.stingPlayed[i]) continue;
            anim.stingPlayed[i] = true;
            UiSound.reveal(pick.cards().get(i).rarity());
            if (pick.cards().get(i).rarity() != Rarity.LEGENDARY) continue;
            anim.shakeUntil = now + 500L;
        }
    }

    public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        g.fillGradient(0, 0, this.width, this.height, -804780016, -535820264);
    }

    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        int i;
        PickStatePayload pick = ClientRun.pick();
        if (pick == null) {
            return;
        }
        long now = Util.getMillis();
        float dt = Math.min(50L, now - this.lastFrame);
        this.lastFrame = now;
        this.playSounds(pick, now);
        if (this.chosenSlot >= 0 && now - this.chosenAt > 2500L) {
            this.chosenSlot = -1;
        }
        float s = this.scale();
        int count = pick.cards().size();
        ClientRun.Anim anim = ClientRun.anim();
        float shakeX = 0.0f;
        float shakeY = 0.0f;
        if (anim != null && now < anim.shakeUntil) {
            float strength = (float)(anim.shakeUntil - now) / 500.0f * 3.0f;
            shakeX = (float)(Math.sin((double)now * 0.09) * (double)strength);
            shakeY = (float)(Math.cos((double)now * 0.13) * (double)strength);
        }
        g.pose().pushMatrix();
        g.pose().translate(shakeX, shakeY);
        g.centeredText(this.font, (Component)this.title.copy().withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.GOLD}), this.width / 2, 14, -1);
        g.centeredText(this.font, PickScreen.sourceLabel(pick.source()), this.width / 2, 28, -5723976);
        if (this.voting()) {
            this.drawTimer(g);
        }
        CardView tooltipCard = null;
        for (int i2 = 0; i2 < count; ++i2) {
            float cx = this.centerX(i2, count, s);
            float cy = this.centerY(s);
            boolean ready = this.flipDone(i2, now) && this.chosenSlot < 0;
            boolean over = ready && this.insideCard(mouseX, mouseY, cx, cy, s);
            int n = i2;
            this.hover[n] = this.hover[n] + ((over ? 1.0f : 0.0f) - this.hover[i2]) * Math.min(1.0f, dt / 90.0f);
            CardView reveal = ClientRun.revealed(i2);
            CardView shown = reveal != null ? reveal : pick.cards().get(i2);
            CardArt.consumeTruncated();
            this.drawCard(g, shown, i2, cx, cy, s, now, mouseX);
            if (!CardArt.consumeTruncated() || !over) continue;
            tooltipCard = shown;
        }
        this.drawVotes(g, pick, s, count);
        g.pose().popMatrix();
        this.layoutButtons();
        boolean allDone = true;
        for (i = 0; i < count; ++i) {
            allDone &= this.flipDone(i, now);
        }
        for (i = 0; i < count && i < this.rerollButtons.length; ++i) {
            if (this.rerollButtons[i] == null) continue;
            this.rerollButtons[i].setMessage((Component)Component.translatable((String)"wildcards.pick.reroll", (Object[])new Object[]{pick.rerolls()}));
            this.rerollButtons[i].active = allDone && pick.rerolls() > 0 && this.chosenSlot < 0;
        }
        super.extractRenderState(g, mouseX, mouseY, a);
        if (tooltipCard != null) {
            ArrayList lines = new ArrayList();
            for (Component part : CardArt.fullText(tooltipCard)) {
                lines.addAll(this.font.split((FormattedText)part, 230));
            }
            g.setTooltipForNextFrame(lines, mouseX, mouseY);
        }
        MutableComponent hint = this.chosenSlot >= 0 ? Component.empty() : Component.translatable((String)(this.voting() ? "wildcards.pick.hint_vote" : "wildcards.pick.hint_click"));
        int textY = this.belowButtons(s);
        g.centeredText(this.font, (Component)hint, this.width / 2, textY, -7829344);
        if (pick.queued() > 0) {
            g.centeredText(this.font, (Component)Component.translatable((String)"wildcards.queue.waiting", (Object[])new Object[]{pick.queued()}).withStyle(ChatFormatting.YELLOW), this.width / 2, textY + 12, -1);
        }
    }

    private void drawCard(GuiGraphicsExtractor g, CardView view, int slot, float cx, float cy, float s, long now, int mouseX) {
        float p = this.flip(slot, now);
        float angle = (float)(Math.PI * (double)p);
        float widthFactor = (float)Math.abs(Math.cos(angle));
        boolean faceUp = p >= 0.5f;
        float h = this.hover[slot];
        float tilt = h * (((float)mouseX - cx) / (100.0f * s / 2.0f)) * 0.06f;
        float lift = -7.0f * h;
        float pop = slot == this.chosenSlot ? 1.07f : 1.0f;
        boolean dim = this.chosenSlot >= 0 && slot != this.chosenSlot;
        boolean mine = slot == this.chosenSlot || slot == this.myVote;
        g.pose().pushMatrix();
        g.pose().translate(cx, cy + lift);
        g.pose().rotate(tilt);
        g.pose().scale(s * pop * Math.max(0.02f, widthFactor * (1.0f + 0.04f * h)), s * pop * (1.0f + 0.04f * h));
        g.pose().translate(-50.0f, -78.0f);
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
        return Math.abs(mx - (double)cx) <= (double)(100.0f * s / 2.0f) && Math.abs(my - (double)cy) <= (double)(156.0f * s / 2.0f);
    }

    private void drawTimer(GuiGraphicsExtractor g) {
        PickStatePayload pick = ClientRun.pick();
        if (pick.pickIndex() != this.votePickIndex) {
            this.votePickIndex = pick.pickIndex();
            this.myVote = -1;
            this.voteTotal = 0.0f;
        }
        float left = ClientRun.voteSecondsLeft();
        this.voteTotal = Math.max(this.voteTotal, left);
        int barW = 110;
        MutableComponent label = Component.translatable((String)"wildcards.pick.time_left", (Object[])new Object[]{(int)Math.ceil(left)});
        int gap = 6;
        int x = this.width / 2 - (barW + gap + this.font.width((FormattedText)label)) / 2;
        int y = 40;
        g.fill(x, y, x + barW, y + 4, 0x66FFFFFF);
        int color = left < 5.0f ? -38037 : -12192;
        g.fill(x, y, x + (int)((float)barW * Math.min(1.0f, left / Math.max(1.0f, this.voteTotal))), y + 4, color);
        g.text(this.font, (Component)label, x + barW + gap, y - 2, color, false);
    }

    private void drawVotes(GuiGraphicsExtractor g, PickStatePayload pick, float s, int count) {
        VoteStatePayload votes = ClientRun.votes();
        if (votes == null || this.minecraft.getConnection() == null) {
            return;
        }
        int[] placed = new int[count];
        for (VoteStatePayload.Vote vote : votes.votes()) {
            int n;
            PlayerInfo info;
            if (vote.slot() < 0 || vote.slot() >= count || (info = this.minecraft.getConnection().getPlayerInfo(vote.player())) == null) continue;
            int n2 = vote.slot();
            placed[n2] = placed[n2] + 1;
            int perRow = Math.max(1, (int)(100.0f * s / 14.0f));
            int x = (int)(this.centerX(vote.slot(), count, s) - 100.0f * s / 2.0f) + n % perRow * 14;
            int y = (int)(this.centerY(s) + 156.0f * s / 2.0f + 3.0f) + n / perRow * 13;
            PlayerFaceExtractor.extractRenderState((GuiGraphicsExtractor)g, (PlayerSkin)info.getSkin(), (int)x, (int)y, (int)11);
        }
    }

    private static Component sourceLabel(String source) {
        String key = "wildcards.source." + source.replace(':', '.');
        return Component.translatableWithFallback((String)key, (String)source).copy().withStyle(ChatFormatting.ITALIC);
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        PickStatePayload pick = ClientRun.pick();
        if (pick == null || this.chosenSlot >= 0 || event.button() > 1) {
            return false;
        }
        boolean voting = this.voting();
        long now = Util.getMillis();
        float s = this.scale();
        List<CardView> cards = pick.cards();
        for (int i = 0; i < cards.size(); ++i) {
            if (!this.flipDone(i, now) || !this.insideCard(event.x(), event.y(), this.centerX(i, cards.size(), s), this.centerY(s), s)) continue;
            if (voting) {
                this.myVote = i;
                UiSound.click();
            } else {
                this.chosenSlot = i;
                this.chosenAt = now;
                UiSound.chosen();
            }
            ClientPlayNetworking.send((CustomPacketPayload)new ChoosePayload(pick.pickIndex(), i));
            return true;
        }
        return false;
    }
}

