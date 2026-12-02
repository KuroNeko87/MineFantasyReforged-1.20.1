/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.menu.CrossbowBenchMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Crossbow bench (1.12.2 GuiCrossbowBench); the build progress shows on the HUD while looking at the bench */
public class CrossbowBenchScreen extends AbstractContainerScreen<CrossbowBenchMenu> {

	private static final ResourceLocation TEXTURE = MineFantasyReforged.id("textures/gui/crossbow_bench.png");

	public CrossbowBenchScreen(CrossbowBenchMenu menu, Inventory inventory, Component title)
	{
		super(menu, inventory, title);
		imageWidth = 176;
		imageHeight = 208;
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
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
		graphics.drawString(font, title, (imageWidth - font.width(title)) / 2, 6, 0x404040, false);
	}
}
