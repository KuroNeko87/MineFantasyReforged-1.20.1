/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/


package minefantasy.mfr.world.structure;

import com.google.common.base.Suppliers;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import it.unimi.dsi.fastutil.objects.ObjectArrayList;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.storage.loot.LootContext;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.predicates.LootItemCondition;
import net.minecraftforge.common.loot.IGlobalLootModifier;
import net.minecraftforge.common.loot.LootModifier;

import java.util.function.Supplier;

/**
 * Adds a roll of an MFR loot table to vanilla chests (1.12.2 MineFantasyLoot.lootLoad's injected pools): see
 * data/minefantasyreforged/loot_modifiers. One roll, plus a second half the time, as in 1.12.2.
 */
public class InjectLootModifier extends LootModifier {

	public static final Supplier<Codec<InjectLootModifier>> CODEC = Suppliers.memoize(() -> RecordCodecBuilder.create(instance ->
			codecStart(instance).and(ResourceLocation.CODEC.fieldOf("table").forGetter(m -> m.table)).apply(instance, InjectLootModifier::new)));

	private final ResourceLocation table;

	public InjectLootModifier(LootItemCondition[] conditions, ResourceLocation table)
	{
		super(conditions);
		this.table = table;
	}

	@Override
	protected ObjectArrayList<ItemStack> doApply(ObjectArrayList<ItemStack> loot, LootContext context)
	{
		LootTable extra = context.getResolver().getLootTable(table);
		int rolls = 1 + context.getRandom().nextInt(2);
		for (int i = 0; i < rolls; i++)
			extra.getRandomItemsRaw(context, LootTable.createStackSplitter(context.getLevel(), loot::add));
		return loot;
	}

	@Override
	public Codec<? extends IGlobalLootModifier> codec()
	{
		return CODEC.get();
	}
}
