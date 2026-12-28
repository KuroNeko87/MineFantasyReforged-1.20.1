/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.compat.ponder;

import minefantasy.mfr.MineFantasyReforged;
import net.createmod.ponder.api.registration.PonderPlugin;
import net.createmod.ponder.api.registration.PonderSceneRegistrationHelper;
import net.minecraft.resources.ResourceLocation;

/** MineFantasy's scenes, handed to Ponder through its plugin mechanism */
public final class MFRPonderPlugin implements PonderPlugin {

	@Override
	public String getModId()
	{
		return MineFantasyReforged.MOD_ID;
	}

	@Override
	public void registerScenes(PonderSceneRegistrationHelper<ResourceLocation> helper)
	{
		MFRPonderScenes.register(helper);
	}
}
