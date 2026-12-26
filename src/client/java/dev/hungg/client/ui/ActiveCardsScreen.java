/*
 * Decompiled with CFR 0.152.
 * 
 * Could not load the following classes:
 *  net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking
 *  net.minecraft.ChatFormatting
 *  net.minecraft.client.gui.GuiGraphicsExtractor
 *  net.minecraft.client.gui.components.Button
 *  net.minecraft.client.gui.components.events.GuiEventListener
 *  net.minecraft.client.gui.screens.Screen
 *  net.minecraft.client.input.MouseButtonEvent
 *  net.minecraft.network.chat.CommonComponents
 *  net.minecraft.network.chat.Component
 *  net.minecraft.network.chat.FormattedText
 *  net.minecraft.network.chat.MutableComponent
 *  net.minecraft.network.protocol.common.custom.CustomPacketPayload
 *  net.minecraft.util.FormattedCharSequence
 */
package dev.hungg.client.ui;

import dev.hungg.client.ClientRun;
import dev.hungg.client.ui.CardArt;
import dev.hungg.client.ui.CategoryIcons;
import dev.hungg.data.LangKeys;
import dev.hungg.network.ActiveEntry;
import dev.hungg.network.RequestSyncPayload;
import dev.hungg.network.RunSyncPayload;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.util.FormattedCharSequence;

public class ActiveCardsScreen
extends Screen {
    private static final List<String> FILTERS = List.of("all", "combat", "environment", "cursed", "chaos", "challenge", "movement", "survival", "system");
    private static final int ROW = 40;
    private final Screen parent;
    private int filter;
    private int scroll;
    private Button filterButton;
    private int dragOffset = -1;
    private Component rowTooltip;
    private int hoverX;
    private int hoverY;

    public ActiveCardsScreen(Screen parent) {
        super((Component)Component.translatable((String)"wildcards.active.title"));
        this.parent = parent;
    }

    protected void init() {
        ClientPlayNetworking.send((CustomPacketPayload)new RequestSyncPayload());
        this.filterButton = (Button)this.addRenderableWidget((GuiEventListener)Button.builder((Component)this.filterLabel(), b -> {
            this.filter = (this.filter + 1) % FILTERS.size();
            this.scroll = 0;
            b.setMessage(this.filterLabel());
        }).bounds(this.width / 2 - 100, 34, 200, 20).build());
        this.addRenderableWidget((GuiEventListener)Button.builder((Component)CommonComponents.GUI_DONE, b -> this.onClose()).bounds(this.width / 2 - 100, this.height - 28, 200, 20).build());
    }

    private Component filterLabel() {
        String name = FILTERS.get(this.filter);
        MutableComponent value = name.equals("all") ? Component.translatable((String)"wildcards.active.all") : Component.translatable((String)("wildcards.category." + name));
        return Component.translatable((String)"wildcards.active.filter", (Object[])new Object[]{value});
    }

    public void onClose() {
        this.minecraft.gui.setScreen(this.parent);
    }

    private List<ActiveEntry> visible() {
        String f = FILTERS.get(this.filter);
        ArrayList<ActiveEntry> out = new ArrayList<ActiveEntry>();
        for (ActiveEntry e : ClientRun.sync().active()) {
            if (!f.equals("all") && !e.categories().contains(f)) continue;
            out.add(e);
        }
        return out;
    }

    private int listTop() {
        return 62;
    }

    private int listBottom() {
        return this.height - 36;
    }

    private int scrollMax() {
        return Math.max(0, this.visible().size() * 40 - (this.listBottom() - this.listTop()));
    }

    private int barX() {
        int right = Math.min(this.width - 10, this.width / 2 + 190);
        return Math.min(right + 7, this.width - 8);
    }

    private int thumbHeight() {
        int track = this.listBottom() - this.listTop();
        return Math.max(16, track * track / Math.max(1, this.visible().size() * 40));
    }

    private int thumbY() {
        int max = this.scrollMax();
        return this.listTop() + (max == 0 ? 0 : (int)((float)(this.listBottom() - this.listTop() - this.thumbHeight()) * ((float)this.scroll / (float)max)));
    }

    private void scrollToThumb(int thumbTop) {
        int room = this.listBottom() - this.listTop() - this.thumbHeight();
        if (room <= 0) {
            return;
        }
        float p = Math.max(0.0f, Math.min(1.0f, (float)(thumbTop - this.listTop()) / (float)room));
        this.scroll = Math.round(p * (float)this.scrollMax());
    }

    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (event.button() > 1 || this.scrollMax() <= 0) {
            return false;
        }
        if (event.x() < (double)(this.barX() - 2) || event.x() > (double)(this.barX() + 8) || event.y() < (double)this.listTop() || event.y() > (double)this.listBottom()) {
            return false;
        }
        int top = this.thumbY();
        int height = this.thumbHeight();
        if (event.y() >= (double)top && event.y() <= (double)(top + height)) {
            this.dragOffset = (int)event.y() - top;
        } else {
            this.dragOffset = height / 2;
            this.scrollToThumb((int)event.y() - this.dragOffset);
        }
        return true;
    }

    public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (this.dragOffset >= 0) {
            this.scrollToThumb((int)event.y() - this.dragOffset);
            return true;
        }
        return super.mouseDragged(event, dx, dy);
    }

    public boolean mouseReleased(MouseButtonEvent event) {
        if (this.dragOffset >= 0) {
            this.dragOffset = -1;
            return true;
        }
        return super.mouseReleased(event);
    }

    public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
        int max = Math.max(0, this.visible().size() * 40 - (this.listBottom() - this.listTop()));
        this.scroll = (int)Math.max(0.0, Math.min((double)max, (double)this.scroll - scrollY * 14.0));
        return true;
    }

    public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
        RunSyncPayload sync = ClientRun.sync();
        this.hoverX = mouseX;
        this.hoverY = mouseY;
        this.rowTooltip = null;
        g.centeredText(this.font, (Component)this.title.copy().withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.GOLD}), this.width / 2, 12, -1);
        g.centeredText(this.font, (Component)Component.translatable((String)"wildcards.active.summary", (Object[])new Object[]{sync.rerolls(), sync.queued(), Math.round(sync.progress() * 100.0)}), this.width / 2, 24, -5723976);
        List<ActiveEntry> rows = this.visible();
        int top = this.listTop();
        int bottom = this.listBottom();
        int left = Math.max(10, this.width / 2 - 190);
        int right = Math.min(this.width - 10, this.width / 2 + 190);
        g.fill(left - 4, top - 2, right + 4, bottom + 2, Integer.MIN_VALUE);
        if (rows.isEmpty()) {
            g.centeredText(this.font, (Component)Component.translatable((String)"wildcards.active.empty"), this.width / 2, top + 20, -7829344);
        }
        g.enableScissor(left - 4, top, right + 4, bottom);
        for (int i = 0; i < rows.size(); ++i) {
            int y = top + i * 40 - this.scroll;
            if (y + 40 < top || y > bottom) continue;
            this.drawRow(g, rows.get(i), left, right, y);
        }
        g.disableScissor();
        if (this.scrollMax() > 0) {
            int x = this.barX();
            int thumbTop = this.thumbY();
            int thumbHeight = this.thumbHeight();
            boolean grabbed = this.dragOffset >= 0;
            boolean over = mouseX >= x - 2 && mouseX <= x + 8 && mouseY >= thumbTop && mouseY <= thumbTop + thumbHeight;
            g.fill(x, top, x + 6, bottom, 0x60000000);
            g.outline(x, top, 6, bottom - top, 0x40FFFFFF);
            g.fill(x + 1, thumbTop, x + 5, thumbTop + thumbHeight, grabbed ? -8080 : (over ? -2565912 : -5197632));
        }
        super.extractRenderState(g, mouseX, mouseY, a);
        if (this.rowTooltip != null && mouseY >= top && mouseY <= bottom) {
            g.setTooltipForNextFrame(this.font.split((FormattedText)this.rowTooltip, 230), mouseX, mouseY);
        }
    }

    private void drawRow(GuiGraphicsExtractor g, ActiveEntry e, int left, int right, int y) {
        MutableComponent desc;
        MutableComponent name;
        int rc = CardArt.color(e.rarity());
        int tone = e.debuff() ? -38037 : -9641862;
        g.fill(left, y + 2, left + 3, y + 40 - 4, rc);
        g.fill(left + 3, y + 2, right, y + 40 - 4, 0x30FFFFFF);
        String category = e.categories().isEmpty() ? (e.kind() == 0 ? "system" : "chaos") : e.categories().get(0);
        g.item(CategoryIcons.of(e.kind() == 0 ? category : "challenge"), left + 8, y + 8);
        if (e.kind() == 0) {
            name = Component.translatable((String)LangKeys.modifierName(e.id()));
            desc = Component.translatable((String)LangKeys.modifierDescription(e.id()), (Object[])e.args().toArray());
        } else {
            boolean buff = e.kind() == 1;
            name = Component.translatable((String)LangKeys.legendaryName(e.id())).append((Component)Component.literal((String)(buff ? " (+)" : " (-)")));
            desc = Component.translatable((String)(buff ? LangKeys.legendaryBuff(e.id()) : LangKeys.legendaryDebuff(e.id())), (Object[])e.args().toArray());
        }
        MutableComponent title = name.withStyle(ChatFormatting.BOLD);
        if (e.stacks() > 1) {
            title.append((Component)Component.literal((String)(" x" + e.stacks())).withStyle(ChatFormatting.YELLOW));
        }
        int streakWidth = e.scaling() ? this.font.width((FormattedText)Component.translatable((String)"wildcards.active.streak", (Object[])new Object[]{e.counter()})) + 10 : 0;
        int titleRoom = right - (left + 30) - 8 - streakWidth;
        float titleScale = Math.max(0.6f, Math.min(1.0f, (float)titleRoom / (float)Math.max(1, this.font.width((FormattedText)title))));
        g.pose().pushMatrix();
        g.pose().translate((float)(left + 30), (float)(y + 6));
        g.pose().scale(titleScale, titleScale);
        g.text(this.font, (Component)title, 0, 0, tone, false);
        g.pose().popMatrix();
        int textWidth = right - (left + 30) - 8;
        List lines = this.font.split((FormattedText)desc, textWidth);
        for (int i = 0; i < Math.min(2, lines.size()); ++i) {
            g.text(this.font, (FormattedCharSequence)lines.get(i), left + 30, y + 17 + i * 9, -3092260, false);
        }
        if (lines.size() > 2) {
            g.text(this.font, (Component)Component.literal((String)"..."), left + 30 + this.font.width((FormattedCharSequence)lines.get(1)) + 2, y + 17 + 9, -3092260, false);
            if (this.hoverX >= left && this.hoverX <= right && this.hoverY >= y && this.hoverY < y + 40) {
                this.rowTooltip = desc;
            }
        }
        if (e.scaling()) {
            MutableComponent streak = Component.translatable((String)"wildcards.active.streak", (Object[])new Object[]{e.counter()}).withStyle(ChatFormatting.AQUA);
            g.text(this.font, (Component)streak, right - 6 - this.font.width((FormattedText)streak), y + 6, -1, false);
        }
    }
}

