/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.menu;

import minefantasy.mfr.blockentity.CarpenterBlockEntity;
import minefantasy.mfr.init.MFRMenus;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.player.Inventory;

import javax.annotation.Nullable;

/** Kitchen bench: the carpenter bench's layout (1.12.2 ContainerKitchenBench) */
public class KitchenBenchMenu extends CarpenterMenu {

	/** Client side */
	public KitchenBenchMenu(int id, Inventory inventory, FriendlyByteBuf buf)
	{
		this(id, inventory, find(inventory, buf));
	}

	public KitchenBenchMenu(int id, Inventory inventory, @Nullable CarpenterBlockEntity bench)
	{
		super(MFRMenus.KITCHEN_BENCH.get(), id, inventory, bench);
	}
}
