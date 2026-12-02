/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.menu.BlastFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Blast furnace chamber and heater (1.12.2 GuiBlastChamber/GuiBlastHeater) */
public class BlastFurnaceScreen extends AbstractContainerScreen<BlastFurnaceMenu> {

	private static final ResourceLocation CHAMBER = MineFantasyReforged.id("textures/gui/blast_chamber.png");
	private static final ResourceLocation HEATER = MineFantasyReforged.id("textures/gui/blast_heater.png");

	public BlastFurnaceScreen(BlastFurnaceMenu menu, Inventory inventory, Component title)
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
		ResourceLocation texture = menu.isHeater() ? HEATER : CHAMBER;
		graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		if (menu.isHeater() && menu.getFuel() > 0 && menu.getMaxFuel() > 0)
		{
			int flame = menu.getFuel() * 12 / menu.getMaxFuel();
			graphics.blit(texture, leftPos + 82, topPos + 42 + 12 - flame, 243, 12 - flame, 14, flame + 1);
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
	}
}
