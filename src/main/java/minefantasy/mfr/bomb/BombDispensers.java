/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.bomb;

import minefantasy.mfr.init.MFRItems;
import net.minecraft.core.BlockSource;
import net.minecraft.core.Direction;
import net.minecraft.core.Position;
import net.minecraft.core.dispenser.DefaultDispenseItemBehavior;
import net.minecraft.world.entity.projectile.Projectile;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.DispenserBlock;

/** Dispensers throw lit bombs and lay mines (1.12.2 ItemBomb.doDispense, ItemMine.doDispense) */
public final class BombDispensers {

	private BombDispensers() {}

	public static void register()
	{
		DispenserBlock.registerBehavior(MFRItems.BOMB_CUSTOM.get(), behaviour(true, 6F));
		DispenserBlock.registerBehavior(MFRItems.BOMB_CRUDE.get(), behaviour(true, 6F));
		DispenserBlock.registerBehavior(MFRItems.MINE_CUSTOM.get(), behaviour(false, 2F));
	}

	private static DefaultDispenseItemBehavior behaviour(boolean bomb, float spread)
	{
		return new DefaultDispenseItemBehavior() {
			@Override
			protected ItemStack execute(BlockSource source, ItemStack stack)
			{
				Level level = source.getLevel();
				Direction facing = source.getBlockState().getValue(DispenserBlock.FACING);
				Position position = DispenserBlock.getDispensePosition(source);
				ItemStack one = stack.split(1);
				double x = position.x() + facing.getStepX() / 2D;
				double y = position.y() + facing.getStepY() / 2D;
				double z = position.z() + facing.getStepZ() / 2D;
				Projectile thrown = bomb ? new BombEntity(level, x, y, z, one) : new MineEntity(level, x, y, z, one);
				thrown.shoot(facing.getStepX(), facing.getStepY(), facing.getStepZ(), 1F, spread);
				level.addFreshEntity(thrown);
				return stack;
			}
		};
	}
}
