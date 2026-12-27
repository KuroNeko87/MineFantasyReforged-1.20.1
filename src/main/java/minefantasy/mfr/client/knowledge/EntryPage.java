/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client.knowledge;

import net.minecraft.client.gui.GuiGraphics;

/** One page of a research entry (1.12.2 EntryPage). Pages are 178 x 227 px. */
public interface EntryPage {

	int WIDTH = 178;
	int HEIGHT = 227;

	/** x, y: top left corner of the page */
	void render(GuiGraphics graphics, KnowledgeEntryScreen screen, int x, int y, int mouseX, int mouseY);
}
