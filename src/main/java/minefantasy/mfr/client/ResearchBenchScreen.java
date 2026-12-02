/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.menu.ResearchBenchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Research bench (1.12.2 GuiResearchBench) */
public class ResearchBenchScreen extends AbstractContainerScreen<ResearchBenchMenu> {

	private static final ResourceLocation TEXTURE = MineFantasyReforged.id("textures/gui/knowledge/research.png");

	public ResearchBenchScreen(ResearchBenchMenu menu, Inventory inventory, Component title)
	{
		super(menu, inventory, title);
		imageWidth = 178;
		imageHeight = 158;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		graphics.blit(TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		graphics.blit(TEXTURE, leftPos + 10, topPos + 33, 0, 158, (int) Math.ceil(161 * menu.getProgress()), 3);
	}

	/** 1.12.2 drew no labels on this screen */
	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
	}
}
