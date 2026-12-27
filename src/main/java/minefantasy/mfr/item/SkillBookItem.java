/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.item;

import minefantasy.mfr.init.MFRSounds;
import minefantasy.mfr.knowledge.Skill;
import minefantasy.mfr.knowledge.Skills;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;

import javax.annotation.Nullable;
import java.util.List;

/**
 * Skill books (1.12.2 ItemSkillBook): a normal book gives a random part of the current level's XP, a "max" book sets
 * the skill to 100.
 */
public class SkillBookItem extends MFRItem {

	private final Skill skill;
	private final boolean max;

	public SkillBookItem(Properties properties, Skill skill, boolean max)
	{
		super(max ? properties.stacksTo(1) : properties.stacksTo(16), max ? MFRRarity.EPIC : MFRRarity.COMMON);
		this.skill = skill;
		this.max = max;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		tooltip.add(max ? Component.translatable("item.skillbook_" + skill.getName() + "_max.desc")
				: Component.translatable("item.skillbook_" + skill.getName() + ".desc", 1));
	}

	@Override
	public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand)
	{
		ItemStack stack = player.getItemInHand(hand);
		if (!Skills.isEnabled() || Skills.getLevel(player, skill) >= Skill.MAX_LEVEL)
			return InteractionResultHolder.pass(stack);
		if (!level.isClientSide)
		{
			if (max)
				Skills.setLevel(player, skill, Skill.MAX_LEVEL);
			else
				Skills.addXP(player, skill, level.random.nextInt(Math.max(1, Skill.getLevelXP(Skills.getLevel(player, skill)))));
			if (!player.getAbilities().instabuild)
				stack.shrink(1);
		}
		level.playSound(player, player.blockPosition(), MFRSounds.UPDATE_RESEARCH.get(), SoundSource.NEUTRAL, 1.0F, 1.0F);
		return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
	}
}
