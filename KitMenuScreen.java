package com.rejamus.kitpreview;

import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

/** The kit menu: save the current inventory, switch the preview on/off, overwrite or delete kits. */
public final class KitMenuScreen extends Screen {
	private static final int PER_PAGE = 5;

	private EditBox nameBox;
	private String nameText = "";
	private int page = 0;
	private String pendingDelete = null;
	private Component status = Component.empty();

	public KitMenuScreen() {
		super(Component.translatable("screen.rejamus_kit_preview.title"));
	}

	@Override
	protected void init() {
		int cx = this.width / 2;
		int top = 36;

		this.nameBox = new EditBox(this.font, cx - 155, top, 205, 20, Component.translatable("screen.rejamus_kit_preview.name"));
		this.nameBox.setMaxLength(32);
		this.nameBox.setHint(Component.translatable("screen.rejamus_kit_preview.name_hint"));
		this.nameBox.setValue(this.nameText);
		this.nameBox.setResponder(text -> this.nameText = text);
		this.addRenderableWidget(this.nameBox);

		this.addRenderableWidget(Button.builder(Component.translatable("screen.rejamus_kit_preview.save"), b -> this.saveNew())
			.bounds(cx + 55, top, 100, 20).build());

		int pages = this.pageCount();
		this.page = Math.min(this.page, pages - 1);
		int start = this.page * PER_PAGE;
		for (int i = 0; i < PER_PAGE && start + i < KitStore.KITS.size(); i++) {
			Kit kit = KitStore.KITS.get(start + i);
			int y = top + 34 + i * 24;
			boolean active = kit.name.equalsIgnoreCase(KitStore.activeKit);

			MutableComponent label = Component.literal((active ? "\u00bb " : "") + kit.name + "  (" + kit.raw.size() + ")");
			if (active) {
				label.withStyle(ChatFormatting.GREEN);
			}
			this.addRenderableWidget(Button.builder(label, b -> this.toggleActive(kit)).bounds(cx - 155, y, 150, 20).build());

			this.addRenderableWidget(Button.builder(Component.translatable("screen.rejamus_kit_preview.overwrite"), b -> this.overwrite(kit))
				.bounds(cx - 2, y, 80, 20).build());

			boolean confirm = kit.name.equals(this.pendingDelete);
			Component deleteLabel = Component.translatable(confirm ? "screen.rejamus_kit_preview.confirm" : "screen.rejamus_kit_preview.delete");
			this.addRenderableWidget(Button.builder(deleteLabel, b -> this.delete(kit)).bounds(cx + 80, y, 75, 20).build());
		}

		int fy = top + 34 + PER_PAGE * 24 + 6;
		this.addRenderableWidget(Button.builder(Component.translatable("screen.rejamus_kit_preview.prev"), b -> this.changePage(-1))
			.bounds(cx - 155, fy, 30, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("screen.rejamus_kit_preview.next"), b -> this.changePage(1))
			.bounds(cx - 120, fy, 30, 20).build());
		this.addRenderableWidget(Button.builder(Component.translatable("screen.rejamus_kit_preview.done"), b -> this.onClose())
			.bounds(cx + 55, fy, 100, 20).build());

		this.setInitialFocus(this.nameBox);
	}

	private int pageCount() {
		return Math.max(1, (KitStore.KITS.size() + PER_PAGE - 1) / PER_PAGE);
	}

	private void changePage(int delta) {
		this.page = Math.max(0, Math.min(this.pageCount() - 1, this.page + delta));
		this.pendingDelete = null;
		this.rebuildWidgets();
	}

	private void saveNew() {
		String name = this.nameText.trim();
		if (name.isEmpty()) {
			name = "Kit " + (KitStore.KITS.size() + 1);
		}
		if (this.capture(name)) {
			this.nameText = "";
			if (KitStore.activeKit == null) {
				KitStore.setActive(name);
			}
		}
		this.rebuildWidgets();
	}

	private void overwrite(Kit kit) {
		this.capture(kit.name);
		this.pendingDelete = null;
		this.rebuildWidgets();
	}

	private boolean capture(String name) {
		Minecraft mc = Minecraft.getInstance();
		if (mc.player == null || mc.level == null) {
			this.status = Component.translatable("overlay.rejamus_kit_preview.no_world");
			return false;
		}
		int stacks = KitStore.capture(name, mc.player.getInventory(), mc.level.registryAccess());
		if (stacks == 0) {
			this.status = Component.translatable("screen.rejamus_kit_preview.status.empty").withStyle(ChatFormatting.RED);
			return false;
		}
		this.status = Component.translatable("screen.rejamus_kit_preview.status.saved", name, stacks).withStyle(ChatFormatting.GREEN);
		return true;
	}

	private void toggleActive(Kit kit) {
		this.pendingDelete = null;
		if (kit.name.equalsIgnoreCase(KitStore.activeKit)) {
			KitStore.setActive(null);
			this.status = Component.translatable("screen.rejamus_kit_preview.status.deactivated");
		} else {
			KitStore.setActive(kit.name);
			this.status = Component.translatable("screen.rejamus_kit_preview.status.activated", kit.name).withStyle(ChatFormatting.GREEN);
		}
		this.rebuildWidgets();
	}

	private void delete(Kit kit) {
		if (kit.name.equals(this.pendingDelete)) {
			KitStore.delete(kit);
			this.pendingDelete = null;
			this.status = Component.translatable("screen.rejamus_kit_preview.status.deleted", kit.name);
		} else {
			this.pendingDelete = kit.name;
		}
		this.rebuildWidgets();
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
		super.render(graphics, mouseX, mouseY, delta);
		int cx = this.width / 2;
		int top = 36;
		graphics.drawCenteredString(this.font, this.title, cx, 14, 0xFFFFFFFF);

		int fy = top + 34 + PER_PAGE * 24 + 6;
		graphics.drawCenteredString(this.font,
			Component.translatable("screen.rejamus_kit_preview.page", this.page + 1, this.pageCount()),
			cx - 5, fy + 6, 0xFFAAAAAA);
		graphics.drawCenteredString(this.font, this.status, cx, fy + 30, 0xFFFFFFFF);
		graphics.drawCenteredString(this.font, Component.translatable("screen.rejamus_kit_preview.hint"), cx, fy + 44, 0xFF888888);
	}
}
