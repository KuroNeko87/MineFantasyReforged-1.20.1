/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.bomb;

import minefantasy.mfr.item.MFRItem;
import minefantasy.mfr.material.MFRRarity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

import java.util.List;

/**
 * A part for the bomb bench (1.12.2 ItemBombComponent): a bomb, mine, arrow or bolt casing, a powder, a filling or
 * a fuse, named as the explosive will record it.
 */
public class BombComponentItem extends MFRItem {

	public enum Type {
		BOMB_CASE("bombcase"),
		MINE_CASE("minecase"),
		ARROW_CASE("arrow"),
		BOLT_CASE("bolt"),
		POWDER("powder"),
		FILLING("filling"),
		FUSE("fuse");

		public final String name;

		Type(String name)
		{
			this.name = name;
		}

		public boolean isCasing()
		{
			return this == BOMB_CASE || this == MINE_CASE || this == ARROW_CASE || this == BOLT_CASE;
		}
	}

	private final Type type;
	private final String component;

	public BombComponentItem(Properties properties, MFRRarity rarity, Type type, String component)
	{
		super(properties, rarity);
		this.type = type;
		this.component = component;
	}

	public Type getType()
	{
		return type;
	}

	/** "ceramic", "black_powder", "shrapnel", "long"... */
	public String getComponent()
	{
		return component;
	}

	@Override
	public void appendHoverText(ItemStack stack, @Nullable Level level, List<Component> tooltip, TooltipFlag flag)
	{
		tooltip.add(Component.translatable("bomb.component.name").withStyle(ChatFormatting.GOLD));
		tooltip.add(Component.translatable("bomb.component." + type.name).withStyle(ChatFormatting.ITALIC));
	}
}
