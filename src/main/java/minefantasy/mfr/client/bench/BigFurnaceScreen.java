/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.BigFurnaceBlockEntity;
import minefantasy.mfr.menu.BigFurnaceMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Big furnace (1.12.2 GuiBigFurnace): heater fuel and heat gauge, or the furnace's progress arrow */
public class BigFurnaceScreen extends AbstractContainerScreen<BigFurnaceMenu> {

	private static final ResourceLocation HEATER = MineFantasyReforged.id("textures/gui/furnace_heater.png");
	private static final ResourceLocation FURNACE = MineFantasyReforged.id("textures/gui/furnace_top.png");

	public BigFurnaceScreen(BigFurnaceMenu menu, Inventory inventory, Component title)
	{
		super(menu, inventory, title);
		imageWidth = 176;
		imageHeight = 166;
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
	}

	private static int scaleTemperature(int temperature, int height)
	{
		return temperature <= 0 ? 0 : Math.min(height, (int) ((float) height / BigFurnaceBlockEntity.MAX_TEMPERATURE * temperature));
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		ResourceLocation texture = menu.isHeater() ? HEATER : FURNACE;
		graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		if (menu.isHeater())
		{
			if (menu.getHeat() <= 0)
				return;
			if (menu.getFuel() > 0)
			{
				int fuel = menu.getFuel() * 12 / Math.max(1, menu.getMaxFuel());
				graphics.blit(texture, leftPos + 59, topPos + 27 + 12 - fuel, 176, 12 - fuel, 14, fuel + 2);
			}
			graphics.blit(texture, leftPos + 104, topPos + 69 - scaleTemperature(menu.getMaxHeat(), 68), 176, 14, 16, 3);
			graphics.blit(texture, leftPos + 107, topPos + 69 - scaleTemperature(menu.getHeat(), 68), 176, 17, 10, 5);
		}
		else if (menu.getProgress() > 0)
		{
			int progress = menu.getProgress() * 10 * 24 / BigFurnaceBlockEntity.MAX_PROGRESS;
			graphics.blit(texture, leftPos + 76, topPos + 34, 176, 0, progress + 1, 16);
		}
	}

	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
	}
}
