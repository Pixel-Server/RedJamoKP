package com.rejamus.kitpreview;

import com.rejamus.kitpreview.mixin.AbstractContainerScreenAccessor;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.Holder;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.ItemEnchantments;

import java.util.ArrayList;
import java.util.List;

/**
 * Draws the kit preview on top of inventory-like screens:
 * green = slot holds something the kit needs, red = still missing (with a ghost item),
 * plus a "Missing:" list to the right of the GUI.
 */
public final class KitOverlay {
	private static final int GREEN = 0x5500FF00;
	private static final int RED = 0x66FF0000;
	private static final int PANEL_BG = 0xCC101010;
	private static final int TEXT = 0xFFFFFFFF;
	private static final int MAX_TEXT_WIDTH = 190;

	private record Row(ItemStack stack, List<FormattedCharSequence> lines, int height) {
	}

	private KitOverlay() {
	}

	public static void render(AbstractContainerScreen<?> screen, GuiGraphics g) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null || screen instanceof CreativeModeInventoryScreen) {
			return;
		}
		Kit kit = KitStore.getActive();
		if (kit == null) {
			return;
		}

		RegistryAccess access = mc.level.registryAccess();
		Inventory inv = mc.player.getInventory();
		KitMatcher.Result result = KitMatcher.compute(kit, inv, access, screen.getMenu().getCarried());

		AbstractContainerScreenAccessor acc = (AbstractContainerScreenAccessor) screen;
		int left = acc.rejamus$getLeftPos();
		int top = acc.rejamus$getTopPos();
		int imageWidth = acc.rejamus$getImageWidth();

		drawSlots(g, mc, screen, inv, result, left, top);
		drawPanel(g, mc.font, screen, kit, result, left, top, imageWidth);
	}

	private static void drawSlots(GuiGraphics g, Minecraft mc, AbstractContainerScreen<?> screen, Inventory inv,
			KitMatcher.Result result, int left, int top) {
		for (Slot slot : screen.getMenu().slots) {
			if (slot.container != inv) {
				continue;
			}
			int index = slot.getContainerSlot();
			int sx = left + slot.x;
			int sy = top + slot.y;

			ItemStack missing = result.missingBySlot().get(index);
			if (missing != null) {
				if (!slot.hasItem()) {
					g.renderItem(missing, sx, sy);
					g.renderItemDecorations(mc.font, missing, sx, sy);
				}
				g.fill(sx, sy, sx + 16, sy + 16, RED);
			} else if (result.present().contains(index)) {
				g.fill(sx, sy, sx + 16, sy + 16, GREEN);
			}
		}
	}

	private static void drawPanel(GuiGraphics g, Font font, AbstractContainerScreen<?> screen, Kit kit,
			KitMatcher.Result result, int left, int top, int imageWidth) {
		boolean complete = result.totals().isEmpty();
		Component title = complete
			? Component.translatable("overlay.rejamus_kit_preview.complete").withStyle(ChatFormatting.GREEN, ChatFormatting.BOLD)
			: Component.translatable("overlay.rejamus_kit_preview.missing", kit.name).withStyle(ChatFormatting.RED, ChatFormatting.BOLD);

		int maxBottom = screen.height - 8;
		int y = top + 14;
		List<Row> visible = new ArrayList<>();
		int hidden = 0;
		int textWidth = font.width(title);

		for (ItemStack stack : result.totals()) {
			Row row = buildRow(font, stack);
			if (y + row.height() > maxBottom - 12) {
				hidden++;
				continue;
			}
			y += row.height();
			visible.add(row);
			for (FormattedCharSequence line : row.lines()) {
				textWidth = Math.max(textWidth, 22 + font.width(line));
			}
		}
		Component more = null;
		if (hidden > 0) {
			more = Component.translatable("overlay.rejamus_kit_preview.more", hidden).withStyle(ChatFormatting.GRAY);
			textWidth = Math.max(textWidth, font.width(more));
			y += 12;
		}

		int width = textWidth + 2;
		int height = y - top;
		int px = left + imageWidth + 10;
		if (px + width + 4 > screen.width) {
			px = Math.max(4, left - width - 10);
		}
		int py = top;

		g.fill(px - 4, py - 4, px + width + 4, py + height + 2, PANEL_BG);
		g.drawString(font, title, px, py, TEXT);

		int cy = py + 14;
		for (Row row : visible) {
			g.renderItem(row.stack(), px, cy + (row.height() - 16) / 2);
			int ty = row.lines().size() == 1 ? cy + (row.height() - 8) / 2 : cy + 1;
			for (FormattedCharSequence line : row.lines()) {
				g.drawString(font, line, px + 22, ty, TEXT);
				ty += 10;
			}
			cy += row.height();
		}
		if (more != null) {
			g.drawString(font, more, px, cy + 2, TEXT);
		}
	}

	private static Row buildRow(Font font, ItemStack stack) {
		MutableComponent name = Component.empty().append(stack.getHoverName());
		if (stack.getCount() > 1) {
			name.append(Component.literal(" x" + stack.getCount()).withStyle(ChatFormatting.YELLOW));
		}

		List<FormattedCharSequence> lines = new ArrayList<>(font.split(name, MAX_TEXT_WIDTH));

		MutableComponent enchants = Component.empty();
		boolean first = true;
		for (ItemEnchantments list : new ItemEnchantments[] {
			stack.getOrDefault(DataComponents.ENCHANTMENTS, ItemEnchantments.EMPTY),
			stack.getOrDefault(DataComponents.STORED_ENCHANTMENTS, ItemEnchantments.EMPTY)
		}) {
			for (Object2IntMap.Entry<Holder<Enchantment>> entry : list.entrySet()) {
				if (!first) {
					enchants.append(Component.literal(", "));
				}
				enchants.append(Enchantment.getFullname(entry.getKey(), entry.getIntValue()));
				first = false;
			}
		}
		if (!first) {
			enchants.withStyle(ChatFormatting.GRAY);
			lines.addAll(font.split(enchants, MAX_TEXT_WIDTH));
		}

		int height = Math.max(18, lines.size() * 10 + 2);
		return new Row(stack, lines, height);
	}
}
