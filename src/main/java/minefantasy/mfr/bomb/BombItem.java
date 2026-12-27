/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.bomb;

import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.level.Level;

import java.util.function.Consumer;

/** A bomb: light it (hold right-click for 3/4 of a second) and it's thrown (1.12.2 ItemBomb) */
public class BombItem extends ExplosiveItem {

	public BombItem(Properties properties)
	{
		this(properties, 15);
	}

	protected BombItem(Properties properties, int useTime)
	{
		super(properties, "bomb", useTime);
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TNT_PRIMED, SoundSource.PLAYERS, 1F, 1F);
		return super.use(level, player, hand);
	}

	@Override
	protected void release(Level level, LivingEntity user, ItemStack stack)
	{
		level.addFreshEntity(new BombEntity(level, user, stack));
	}

	/** The crude paper bomb: always a basic, black powder, paper-cased bomb (1.12.2 ItemCrudeBomb) */
	public static class Crude extends BombItem {

		private static final Explosive CRUDE = new Explosive(Explosive.Casing.CRUDE, Explosive.Filling.BASIC, Explosive.Fuse.BASIC,
				Explosive.Powder.BLACK, false);

		public Crude(Properties properties)
		{
			super(properties, 20);
		}

		@Override
		public Explosive getExplosive(ItemStack stack)
		{
			return CRUDE;
		}

		@Override
		public Component getName(ItemStack stack)
		{
			return Component.translatable(getDescriptionId(stack));
		}

		@Override
		public Rarity getRarity(ItemStack stack)
		{
			return Rarity.COMMON;
		}

		@Override
		public void fillVariants(Consumer<ItemStack> output)
		{
			output.accept(new ItemStack(this));
		}
	}
}
