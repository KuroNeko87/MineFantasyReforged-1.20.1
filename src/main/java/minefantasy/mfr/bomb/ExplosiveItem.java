/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.bomb;

import minefantasy.mfr.item.IMaterialItem;
import minefantasy.mfr.item.MFRItem;
import minefantasy.mfr.material.CustomMaterialType;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.text.DecimalFormat;
import java.util.List;
import java.util.function.Consumer;

/**
 * A bomb or mine (1.12.2 ItemBomb, ItemMine): hold right-click to light and throw it (or lay it). Its casing,
 * filling, fuse and powder come from the bomb bench and are kept on the item.
 */
public abstract class ExplosiveItem extends MFRItem implements IMaterialItem {

	private static final DecimalFormat FORMAT = new DecimalFormat("#.##");
	private final String prefix;
	private final int useTime;

	protected ExplosiveItem(Properties properties, String prefix, int useTime)
	{
		super(properties.stacksTo(16));
		this.prefix = prefix;
		this.useTime = useTime;
	}

	public Explosive getExplosive(ItemStack stack)
	{
		return Explosive.of(stack);
	}

	public ItemStack create(Explosive explosive, int count)
	{
		return explosive.write(new ItemStack(this, count));
	}

	protected abstract void release(Level level, LivingEntity user, ItemStack stack);

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.FIRECHARGE_USE, SoundSource.PLAYERS, 1F, 1F);
		player.startUsingItem(hand);
		return InteractionResultHolder.consume(player.getItemInHand(hand));
	}

	@Override
	public int getUseDuration(ItemStack stack)
	{
		return useTime;
	}

	@Override
	public UseAnim getUseAnimation(ItemStack stack)
	{
		return UseAnim.SPEAR;
	}

	@Override
	public ItemStack finishUsingItem(ItemStack stack, Level level, LivingEntity user)
	{
		user.swing(user.getUsedItemHand(), true);
		if (!level.isClientSide)
			release(level, user, stack);
		if (!(user instanceof Player player && player.getAbilities().instabuild))
			stack.shrink(1);
		return stack;
	}

	// ------------------------------------------------------------------ display

	@Override
	public Component getName(ItemStack stack)
	{
		return Component.translatable("item.minefantasyreforged." + prefix + "_" + getExplosive(stack).filling().name);
	}

	@Override
	public Rarity getRarity(ItemStack stack)
	{
		return getExplosive(stack).isUncommon() ? Rarity.UNCOMMON : Rarity.COMMON;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		Explosive explosive = getExplosive(stack);
		if (explosive.sticky())
			tooltip.add(Component.translatable("bomb.case.sticky").withStyle(ChatFormatting.GREEN));
		tooltip.add(Component.translatable("bomb.case." + explosive.casing().name + ".name"));
		tooltip.add(Component.translatable("bomb.powder." + explosive.powder().name + ".name"));
		tooltip.add(Component.translatable("bomb.fuse." + explosive.fuse().name + ".name"));
		tooltip.add(Component.empty());
		tooltip.add(Component.translatable("bomb.fusetime.name", FORMAT.format(explosive.getFuseTime() / 20F)));
		tooltip.add(Component.translatable("bomb.damage.name").append(": " + (int) explosive.getDamage()));
		tooltip.add(Component.translatable("bomb.range.metric.name", FORMAT.format(explosive.getRange())));
	}

	@Override
	public CustomMaterialType getMaterialType()
	{
		return CustomMaterialType.NONE;
	}

	/** Every casing with every filling, plain fuse and powder (1.12.2 getSubItems) */
	@Override
	public void fillVariants(Consumer<ItemStack> output)
	{
		for (Explosive.Casing casing : Explosive.Casing.values())
			if (casing != Explosive.Casing.CRUDE)
				for (Explosive.Filling filling : Explosive.Filling.values())
					output.accept(create(new Explosive(casing, filling, Explosive.Fuse.BASIC, Explosive.Powder.BLACK, false), 1));
	}
}
