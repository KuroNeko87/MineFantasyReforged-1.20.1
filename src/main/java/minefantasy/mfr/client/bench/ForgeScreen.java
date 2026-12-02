/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.bench;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.blockentity.ForgeBlockEntity;
import minefantasy.mfr.menu.ForgeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/** Forge (1.12.2 GuiForge): fuel gauge, fire temperature marker and the current temperature */
public class ForgeScreen extends AbstractContainerScreen<ForgeMenu> {

	public ForgeScreen(ForgeMenu menu, Inventory inventory, Component title)
	{
		super(menu, inventory, title);
		imageWidth = 176;
		imageHeight = 175;
	}

	private ResourceLocation texture()
	{
		String name = "forge_" + (menu.isMetal() ? "metal" : "stone") + (menu.isLit() ? "_active" : "");
		return MineFantasyReforged.id("textures/gui/" + name + ".png");
	}

	@Override
	public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick)
	{
		renderBackground(graphics);
		super.render(graphics, mouseX, mouseY, partialTick);
		renderTooltip(graphics, mouseX, mouseY);
		if (isHovering(32, 5, 16, 72, mouseX, mouseY))
			graphics.renderTooltip(font, Component.literal(menu.getTemperature() + "°C / " + menu.getFuelTemperature() + "°C"), mouseX, mouseY);
	}

	@Override
	protected void renderBg(GuiGraphics graphics, float partialTick, int mouseX, int mouseY)
	{
		ResourceLocation texture = texture();
		graphics.blit(texture, leftPos, topPos, 0, 0, imageWidth, imageHeight);
		if (menu.getFuel() > 0 && menu.getMaxFuel() > 0)
		{
			int scale = (int) (12F / menu.getMaxFuel() * menu.getFuel());
			graphics.blit(texture, leftPos + 33, topPos + 63 + 11 - scale, 176, 11 - scale + 8, 14, scale + 1);
		}
		if (menu.getTemperature() > 0)
		{
			if (menu.isLit())
			{
				int fire = Math.min(53, (int) (53F / ForgeBlockEntity.MAX_TEMPERATURE * menu.getFuelTemperature()));
				graphics.blit(texture, leftPos + 32, topPos + 58 - fire, 176, 0, 16, 3);
			}
			int current = Math.min(53, (int) (53F / ForgeBlockEntity.MAX_TEMPERATURE * menu.getTemperature()));
			graphics.blit(texture, leftPos + 35, topPos + 58 - current, 176, 3, 10, 5);
		}
	}

	/** 1.12.2 drew no labels on the forge */
	@Override
	protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY)
	{
	}
}
