/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.knowledge;

import minefantasy.mfr.MineFantasyReforged;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;

/** Furnace input -> output (1.12.2 EntryPageSmelting) */
public record SmeltingPage(ItemStack input, ItemStack output) implements EntryPage {

	private static final ResourceLocation GRID = MineFantasyReforged.id("textures/gui/knowledge/furnance_grid.png");

	@Override
	public void render(GuiGraphics graphics, KnowledgeEntryScreen screen, int x, int y, int mouseX, int mouseY)
	{
		graphics.blit(GRID, x, y, 0, 0, WIDTH, HEIGHT);
		Component method = Component.literal("<").append(Component.translatable("method.furnace")).append(">");
		graphics.drawString(screen.font(), method, x + WIDTH / 2 - screen.font().width(method) / 2, y + 150, 0, false);
		screen.renderItem(graphics, input, x + 80, y + 41, mouseX, mouseY);
		screen.renderItem(graphics, output, x + 80, y + 41 + 74, mouseX, mouseY);
	}
}
