package dev.hungg.client.ui;

import dev.hungg.client.ClientRun;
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
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;

public class ActiveCardsScreen extends Screen {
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
      super(Component.translatable("wildcards.active.title"));
      this.parent = parent;
   }

   protected void init() {
      ClientPlayNetworking.send(new RequestSyncPayload());
      this.filterButton = (Button)this.addRenderableWidget(Button.builder(this.filterLabel(), b -> {
         this.filter = (this.filter + 1) % FILTERS.size();
         this.scroll = 0;
         b.setMessage(this.filterLabel());
      }).bounds(this.width / 2 - 100, 34, 200, 20).build());
      this.addRenderableWidget(Button.builder(CommonComponents.GUI_DONE, b -> this.onClose()).bounds(this.width / 2 - 100, this.height - 28, 200, 20).build());
   }

   private Component filterLabel() {
      String name = FILTERS.get(this.filter);
      Component value = name.equals("all") ? Component.translatable("wildcards.active.all") : Component.translatable("wildcards.category." + name);
      return Component.translatable("wildcards.active.filter", new Object[]{value});
   }

   public void onClose() {
      this.minecraft.gui.setScreen(this.parent);
   }

   private List<ActiveEntry> visible() {
      String f = FILTERS.get(this.filter);
      List<ActiveEntry> out = new ArrayList<>();

      for (ActiveEntry e : ClientRun.sync().active()) {
         if (f.equals("all") || e.categories().contains(f)) {
            out.add(e);
         }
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
      return this.listTop() + (max == 0 ? 0 : (int)((this.listBottom() - this.listTop() - this.thumbHeight()) * ((float)this.scroll / max)));
   }

   private void scrollToThumb(int thumbTop) {
      int room = this.listBottom() - this.listTop() - this.thumbHeight();
      if (room > 0) {
         float p = Math.max(0.0F, Math.min(1.0F, (float)(thumbTop - this.listTop()) / room));
         this.scroll = Math.round(p * this.scrollMax());
      }
   }

   public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
      if (super.mouseClicked(event, doubleClick)) {
         return true;
      }

      if (event.button() <= 1 && this.scrollMax() > 0) {
         if (!(event.x() < this.barX() - 2) && !(event.x() > this.barX() + 8) && !(event.y() < this.listTop()) && !(event.y() > this.listBottom())) {
            int top = this.thumbY();
            int height = this.thumbHeight();
            if (event.y() >= top && event.y() <= top + height) {
               this.dragOffset = (int)event.y() - top;
            } else {
               this.dragOffset = height / 2;
               this.scrollToThumb((int)event.y() - this.dragOffset);
            }

            return true;
         } else {
            return false;
         }
      } else {
         return false;
      }
   }

   public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
      if (this.dragOffset >= 0) {
         this.scrollToThumb((int)event.y() - this.dragOffset);
         return true;
      } else {
         return super.mouseDragged(event, dx, dy);
      }
   }

   public boolean mouseReleased(MouseButtonEvent event) {
      if (this.dragOffset >= 0) {
         this.dragOffset = -1;
         return true;
      } else {
         return super.mouseReleased(event);
      }
   }

   public boolean mouseScrolled(double x, double y, double scrollX, double scrollY) {
      int max = Math.max(0, this.visible().size() * 40 - (this.listBottom() - this.listTop()));
      this.scroll = (int)Math.max(0.0, Math.min(max, this.scroll - scrollY * 14.0));
      return true;
   }

   public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float a) {
      RunSyncPayload sync = ClientRun.sync();
      this.hoverX = mouseX;
      this.hoverY = mouseY;
      this.rowTooltip = null;
      g.centeredText(this.font, this.title.copy().withStyle(new ChatFormatting[]{ChatFormatting.BOLD, ChatFormatting.GOLD}), this.width / 2, 12, -1);
      g.centeredText(
         this.font,
         Component.translatable("wildcards.active.summary", new Object[]{sync.rerolls(), sync.queued(), Math.round(sync.progress() * 100.0)}),
         this.width / 2,
         24,
         -5723976
      );
      List<ActiveEntry> rows = this.visible();
      int top = this.listTop();
      int bottom = this.listBottom();
      int left = Math.max(10, this.width / 2 - 190);
      int right = Math.min(this.width - 10, this.width / 2 + 190);
      g.fill(left - 4, top - 2, right + 4, bottom + 2, Integer.MIN_VALUE);
      if (rows.isEmpty()) {
         g.centeredText(this.font, Component.translatable("wildcards.active.empty"), this.width / 2, top + 20, -7829344);
      }

      g.enableScissor(left - 4, top, right + 4, bottom);

      for (int i = 0; i < rows.size(); i++) {
         int y = top + i * 40 - this.scroll;
         if (y + 40 >= top && y <= bottom) {
            this.drawRow(g, rows.get(i), left, right, y);
         }
      }

      g.disableScissor();
      if (this.scrollMax() > 0) {
         int x = this.barX();
         int thumbTop = this.thumbY();
         int thumbHeight = this.thumbHeight();
         boolean grabbed = this.dragOffset >= 0;
         boolean over = mouseX >= x - 2 && mouseX <= x + 8 && mouseY >= thumbTop && mouseY <= thumbTop + thumbHeight;
         g.fill(x, top, x + 6, bottom, 1610612736);
         g.outline(x, top, 6, bottom - top, 1090519039);
         g.fill(x + 1, thumbTop, x + 5, thumbTop + thumbHeight, grabbed ? -8080 : (over ? -2565912 : -5197632));
      }

      super.extractRenderState(g, mouseX, mouseY, a);
      if (this.rowTooltip != null && mouseY >= top && mouseY <= bottom) {
         g.setTooltipForNextFrame(this.font.split(this.rowTooltip, 230), mouseX, mouseY);
      }
   }

   private void drawRow(GuiGraphicsExtractor g, ActiveEntry e, int left, int right, int y) {
      int rc = CardArt.color(e.rarity());
      int tone = e.debuff() ? -38037 : -9641862;
      g.fill(left, y + 2, left + 3, y + 40 - 4, rc);
      g.fill(left + 3, y + 2, right, y + 40 - 4, 822083583);
      String category = e.categories().isEmpty() ? (e.kind() == 0 ? "system" : "chaos") : e.categories().get(0);
      g.item(CategoryIcons.of(e.kind() == 0 ? category : "challenge"), left + 8, y + 8);
      MutableComponent name;
      Component desc;
      if (e.kind() == 0) {
         name = Component.translatable(LangKeys.modifierName(e.id()));
         desc = Component.translatable(LangKeys.modifierDescription(e.id()), e.args().toArray());
      } else {
         boolean buff = e.kind() == 1;
         name = Component.translatable(LangKeys.legendaryName(e.id())).append(Component.literal(buff ? " (+)" : " (-)"));
         desc = Component.translatable(buff ? LangKeys.legendaryBuff(e.id()) : LangKeys.legendaryDebuff(e.id()), e.args().toArray());
      }

      MutableComponent title = name.withStyle(ChatFormatting.BOLD);
      if (e.stacks() > 1) {
         title.append(Component.literal(" x" + e.stacks()).withStyle(ChatFormatting.YELLOW));
      }

      int streakWidth = e.scaling() ? this.font.width(Component.translatable("wildcards.active.streak", new Object[]{e.counter()})) + 10 : 0;
      int titleRoom = right - (left + 30) - 8 - streakWidth;
      float titleScale = Math.max(0.6F, Math.min(1.0F, (float)titleRoom / Math.max(1, this.font.width(title))));
      g.pose().pushMatrix();
      g.pose().translate(left + 30, y + 6);
      g.pose().scale(titleScale, titleScale);
      g.text(this.font, title, 0, 0, tone, false);
      g.pose().popMatrix();
      int textWidth = right - (left + 30) - 8;
      List<FormattedCharSequence> lines = this.font.split(desc, textWidth);

      for (int i = 0; i < Math.min(2, lines.size()); i++) {
         g.text(this.font, lines.get(i), left + 30, y + 17 + i * 9, -3092260, false);
      }

      if (lines.size() > 2) {
         g.text(this.font, Component.literal("..."), left + 30 + this.font.width(lines.get(1)) + 2, y + 17 + 9, -3092260, false);
         if (this.hoverX >= left && this.hoverX <= right && this.hoverY >= y && this.hoverY < y + 40) {
            this.rowTooltip = desc;
         }
      }

      if (e.scaling()) {
         Component streak = Component.translatable("wildcards.active.streak", new Object[]{e.counter()}).withStyle(ChatFormatting.AQUA);
         g.text(this.font, streak, right - 6 - this.font.width(streak), y + 6, -1, false);
      }
   }
}
