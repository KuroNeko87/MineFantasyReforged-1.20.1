/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.knowledge;

import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.resources.ResourceLocation;

/** A picture with a caption under it (1.12.2 EntryPageImage) */
public record ImagePage(ResourceLocation texture, int width, int height, int textureWidth, int textureHeight,
		String text) implements EntryPage {

	@Override
	public void render(GuiGraphics graphics, KnowledgeEntryScreen screen, int x, int y, int mouseX, int mouseY)
	{
		int left = x + (WIDTH - width) / 2;
		graphics.blit(texture, left, y + 15, width, height, 0, 0, textureWidth, textureHeight, textureWidth, textureHeight);
		if (!text.isEmpty())
			BookText.draw(graphics, screen.font(), text, x + 14, y + 117, 155);
	}
}
