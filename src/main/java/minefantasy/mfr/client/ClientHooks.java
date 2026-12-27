/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.client;

import minefantasy.mfr.client.knowledge.KnowledgeScreen;
import net.minecraft.client.Minecraft;

/** Client only entry points called from common code through DistExecutor */
public final class ClientHooks {

	private ClientHooks() {}

	public static void openResearchBook()
	{
		Minecraft.getInstance().setScreen(new KnowledgeScreen());
	}
}
