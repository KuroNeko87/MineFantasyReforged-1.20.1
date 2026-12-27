/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.knowledge;

import net.minecraft.client.gui.GuiGraphics;

/** A page of text (1.12.2 EntryPageText) */
public record TextPage(String key) implements EntryPage {

	@Override
	public void render(GuiGraphics graphics, KnowledgeEntryScreen screen, int x, int y, int mouseX, int mouseY)
	{
		if (!key.isEmpty())
			BookText.draw(graphics, screen.font(), key, x + 14, y + 12, 155);
	}
}
