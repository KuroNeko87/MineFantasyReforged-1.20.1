/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.knowledge;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.knowledge.KnowledgeEntry;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.client.sounds.SoundManager;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

import java.util.List;

/** A research entry as an open book, two pages at a time (1.12.2 GuiKnowledgeEntry) */
public class KnowledgeEntryScreen extends Screen {

	private static final ResourceLocation BOOK = MineFantasyReforged.id("textures/gui/knowledge/book.png");
	private static final ResourceLocation LEFT_PAGE = MineFantasyReforged.id("textures/gui/knowledge/left_page.png");
	private static final ResourceLocation RIGHT_PAGE = MineFantasyReforged.id("textures/gui/knowledge/right_page.png");
	private static final long CYCLE_MS = 1000;

	private final Screen parent;
	private final List<EntryPage> pages;
	private int currentPage;
	private Button next;
	private Button previous;
	private ItemStack hoveredItem = ItemStack.EMPTY;
	private final long cycleStart = System.currentTimeMillis() - (long) (Math.random() * 10000);
	private long pausedAt = -1;

	public KnowledgeEntryScreen(Screen parent, KnowledgeEntry entry)
	{
		super(entry.getTitle());
		this.parent = parent;
		this.pages = EntryPages.build(entry);
	}

	public Font font()
	{
		return font;
	}

	@Override
	protected void init()
	{
		int top = (height - EntryPage.HEIGHT) / 2;
		addRenderableWidget(new BookButton(width / 2 + 162, top + 2, 16, 16, 67, 228, 16, b -> onClose()));
		next = addRenderableWidget(new BookButton(width / 2 + EntryPage.WIDTH - 22, top + 216, 18, 10, 0, 228, 18, b -> turn(2)));
		previous = addRenderableWidget(new BookButton(width / 2 - EntryPage.WIDTH + 4, top + 216, 18, 10, 0, 238, 18, b -> turn(-2)));
		updateButtons();
	}

	private void turn(int amount)
	{
		currentPage = Math.max(0, Math.min(currentPage + amount, pages.size() - 1));
		currentPage -= currentPage % 2;
		updateButtons();
	}

	private void updateButtons()
	{
		next.visible = currentPage < pages.size() - 2;
		previous.visible = currentPage > 1;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		renderBackground(graphics);
		hoveredItem = ItemStack.EMPTY;
		int top = (height - EntryPage.HEIGHT) / 2;
		drawPage(graphics, currentPage, width / 2 - EntryPage.WIDTH, top, LEFT_PAGE, mouseX, mouseY);
		drawPage(graphics, currentPage + 1, width / 2, top, RIGHT_PAGE, mouseX, mouseY);
		super.render(graphics, mouseX, mouseY, partialTick);
		if (!hoveredItem.isEmpty())
			graphics.renderTooltip(font, hoveredItem, mouseX, mouseY);
	}

	private void drawPage(GuiGraphics graphics, int index, int x, int y, ResourceLocation texture, int mouseX, int mouseY)
	{
		graphics.blit(texture, x, y, 0, 0, EntryPage.WIDTH, EntryPage.HEIGHT);
		if (index < pages.size())
		{
			// page textures (recipe grids) have see-through slot shading: blend it over the parchment
			com.mojang.blaze3d.systems.RenderSystem.enableBlend();
			com.mojang.blaze3d.systems.RenderSystem.defaultBlendFunc();
			pages.get(index).render(graphics, this, x, y, mouseX, mouseY);
			Component indicator = Component.translatable("book.pageIndicator", index + 1, pages.size());
			graphics.drawString(font, indicator, x + EntryPage.WIDTH / 2 - font.width(indicator) / 2, y + EntryPage.HEIGHT - 16, 0, false);
		}
	}

	/** Draws an item and remembers it for the tooltip when the mouse is over it */
	public void renderItem(GuiGraphics graphics, ItemStack stack, int x, int y, int mouseX, int mouseY)
	{
		if (stack.isEmpty())
			return;
		graphics.renderItem(stack, x, y);
		graphics.renderItemDecorations(font, stack, x, y);
		if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16)
			hoveredItem = stack;
	}

	/** One element per second; holding shift pauses the cycle (1.12.2 CycleTimer) */
	public <T> T cycle(List<T> list)
	{
		long now = System.currentTimeMillis();
		if (hasShiftDown())
		{
			if (pausedAt < 0)
				pausedAt = now;
			now = pausedAt;
		}
		else
			pausedAt = -1;
		return list.get((int) (((now - cycleStart) / CYCLE_MS) % list.size()));
	}

	@Override
	public void onClose()
	{
		minecraft.setScreen(parent);
	}

	@Override
	public boolean keyPressed(int keyCode, int scanCode, int modifiers)
	{
		if (minecraft.options.keyInventory.matches(keyCode, scanCode))
		{
			onClose();
			return true;
		}
		return super.keyPressed(keyCode, scanCode, modifiers);
	}

	@Override
	public boolean isPauseScreen()
	{
		return false;
	}

	/** Page arrows and the close button, drawn from book.png */
	private static class BookButton extends Button {

		private final int u;
		private final int v;
		private final int hoverOffset;

		BookButton(int x, int y, int width, int height, int u, int v, int hoverOffset, OnPress onPress)
		{
			super(x, y, width, height, Component.empty(), onPress, DEFAULT_NARRATION);
			this.u = u;
			this.v = v;
			this.hoverOffset = hoverOffset;
		}

		@Override
		protected void renderWidget(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
		{
			graphics.blit(BOOK, getX(), getY(), u + (isHoveredOrFocused() ? hoverOffset : 0), v, width, height);
		}

		@Override
		public void playDownSound(SoundManager sounds)
		{
			sounds.play(SimpleSoundInstance.forUI(MFRSounds.FLIP_PAGE.get(), 1.0F));
		}
	}
}
