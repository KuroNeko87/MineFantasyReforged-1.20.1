/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.tool;

import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;

/**
 * The forged digging tools (1.12.2 ItemPickMFR, ItemAxeMFR, ItemSpade, ItemHoeMFR, ItemHeavyPick, ItemHeavyShovel,
 * ItemHandpick, ItemTrow, ItemScythe, ItemMattock, ItemLumberAxe): what they mine, how fast (the material's
 * 2 + 2 x sharpness times this modifier), base damage (plus sharpness) and attack speed.
 */
public enum DigTool {
	PICK(BlockTags.MINEABLE_WITH_PICKAXE, null, 0.5F, 2F, -2.8F, 1),
	AXE(BlockTags.MINEABLE_WITH_AXE, null, 0.5F, 3F, -3F, 1),
	SPADE(BlockTags.MINEABLE_WITH_SHOVEL, null, 1F, 1F, -3F, 1),
	HOE(BlockTags.MINEABLE_WITH_HOE, null, 1F, 0F, -1F, 1),
	/** Digs out a 3x3x3 block beyond what it breaks */
	HEAVY_PICK(BlockTags.MINEABLE_WITH_PICKAXE, null, 1F / 8F, 2F, -3F, 1),
	/** Digs out a disc of radius 2 at the level it breaks */
	HEAVY_SHOVEL(BlockTags.MINEABLE_WITH_SHOVEL, null, 1F / 8F, 2F, -3F, 1),
	/** More ore drops and random finds in stone */
	HANDPICK(BlockTags.MINEABLE_WITH_PICKAXE, null, 1F / 3F, 1F, -3F, 1),
	/** Random finds in dirt, always flint from gravel */
	TROW(BlockTags.MINEABLE_WITH_SHOVEL, null, 1F / 4F, 1F, -3F, 1),
	/** Right-click cuts plants in a radius of 5, leaves in 3 */
	SCYTHE(BlockTags.MINEABLE_WITH_HOE, null, 1F / 10F, 3F, -3F, 1),
	/** Pick and shovel in one; right-click turns ground and cobble into roads */
	MATTOCK(BlockTags.MINEABLE_WITH_PICKAXE, BlockTags.MINEABLE_WITH_SHOVEL, 0.5F, 1F, -3F, 1),
	/** Fells the whole tree; five times the durability */
	LUMBER(BlockTags.MINEABLE_WITH_AXE, null, 1F / 8F, 3F, -3F, 5);

	private final TagKey<Block> mineable;
	private final TagKey<Block> alsoMineable;
	private final float speedModifier;
	private final float baseDamage;
	private final float attackSpeed;
	private final int durabilityMultiplier;

	DigTool(TagKey<Block> mineable, TagKey<Block> alsoMineable, float speedModifier, float baseDamage, float attackSpeed,
			int durabilityMultiplier)
	{
		this.mineable = mineable;
		this.alsoMineable = alsoMineable;
		this.speedModifier = speedModifier;
		this.baseDamage = baseDamage;
		this.attackSpeed = attackSpeed;
		this.durabilityMultiplier = durabilityMultiplier;
	}

	public TagKey<Block> getMineable()
	{
		return mineable;
	}

	public boolean mines(net.minecraft.world.level.block.state.BlockState state)
	{
		return state.is(mineable) || alsoMineable != null && state.is(alsoMineable);
	}

	public float getSpeedModifier()
	{
		return speedModifier;
	}

	public float getBaseDamage()
	{
		return baseDamage;
	}

	public float getAttackSpeed()
	{
		return attackSpeed;
	}

	public int getDurabilityMultiplier()
	{
		return durabilityMultiplier;
	}
}
