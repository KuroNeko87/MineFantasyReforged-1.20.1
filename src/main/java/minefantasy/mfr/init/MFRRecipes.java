/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.init;

import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.recipe.AlloyRecipe;
import minefantasy.mfr.recipe.AnvilRecipe;
import minefantasy.mfr.recipe.BigFurnaceRecipe;
import minefantasy.mfr.recipe.BlastFurnaceRecipe;
import minefantasy.mfr.recipe.BloomeryRecipe;
import minefantasy.mfr.recipe.CarpenterRecipe;
import minefantasy.mfr.recipe.ConfigCondition;
import minefantasy.mfr.recipe.MaterialIngredient;
import minefantasy.mfr.recipe.KitchenBenchRecipe;
import minefantasy.mfr.recipe.QuernRecipe;
import minefantasy.mfr.recipe.RoastRecipe;
import minefantasy.mfr.recipe.SalvageRecipe;
import minefantasy.mfr.recipe.SmeltRecipe;
import minefantasy.mfr.recipe.TannerRecipe;
import minefantasy.mfr.recipe.TimberRecipe;
import minefantasy.mfr.recipe.TransformationRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraftforge.common.crafting.CraftingHelper;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

/** Recipe types and serializers. The 1.12.2 crafting managers become recipe types milestone by milestone. */
public final class MFRRecipes {

	public static final DeferredRegister<RecipeSerializer<?>> SERIALIZERS = DeferredRegister.create(ForgeRegistries.RECIPE_SERIALIZERS, MineFantasyReforged.MOD_ID);

	public static final DeferredRegister<RecipeType<?>> TYPES = DeferredRegister.create(ForgeRegistries.RECIPE_TYPES, MineFantasyReforged.MOD_ID);

	public static final RegistryObject<RecipeSerializer<TimberRecipe>> TIMBER =
			SERIALIZERS.register("timber", () -> new SimpleCraftingRecipeSerializer<>(TimberRecipe::new));
	public static final RegistryObject<RecipeSerializer<minefantasy.mfr.recipe.SyringeRecipe>> SYRINGE =
			SERIALIZERS.register("syringe", () -> new SimpleCraftingRecipeSerializer<>(minefantasy.mfr.recipe.SyringeRecipe::new));

	// ------------------------------------------------------------------ benches (M3)
	public static final RegistryObject<RecipeType<AnvilRecipe>> ANVIL = TYPES.register("anvil",
			() -> RecipeType.simple(MineFantasyReforged.id("anvil")));
	public static final RegistryObject<RecipeSerializer<AnvilRecipe>> ANVIL_SERIALIZER = SERIALIZERS.register("anvil",
			AnvilRecipe.Serializer::new);
	public static final RegistryObject<RecipeType<CarpenterRecipe>> CARPENTER = TYPES.register("carpenter",
			() -> RecipeType.simple(MineFantasyReforged.id("carpenter")));
	public static final RegistryObject<RecipeSerializer<CarpenterRecipe>> CARPENTER_SERIALIZER = SERIALIZERS.register("carpenter",
			CarpenterRecipe.Serializer::new);

	// ------------------------------------------------------------------ metallurgy (M4)
	public static final RegistryObject<RecipeType<BloomeryRecipe>> BLOOMERY = TYPES.register("bloomery",
			() -> RecipeType.simple(MineFantasyReforged.id("bloomery")));
	public static final RegistryObject<RecipeSerializer<BloomeryRecipe>> BLOOMERY_SERIALIZER = SERIALIZERS.register("bloomery",
			() -> new SmeltRecipe.Serializer<>(BloomeryRecipe::new));
	public static final RegistryObject<RecipeType<AlloyRecipe>> ALLOY = TYPES.register("alloy",
			() -> RecipeType.simple(MineFantasyReforged.id("alloy")));
	public static final RegistryObject<RecipeSerializer<AlloyRecipe>> ALLOY_SERIALIZER = SERIALIZERS.register("alloy",
			AlloyRecipe.Serializer::new);
	public static final RegistryObject<RecipeType<BigFurnaceRecipe>> BIG_FURNACE = TYPES.register("big_furnace",
			() -> RecipeType.simple(MineFantasyReforged.id("big_furnace")));
	public static final RegistryObject<RecipeSerializer<BigFurnaceRecipe>> BIG_FURNACE_SERIALIZER = SERIALIZERS.register("big_furnace",
			() -> new SmeltRecipe.Serializer<>(BigFurnaceRecipe::new));
	public static final RegistryObject<RecipeType<BlastFurnaceRecipe>> BLAST_FURNACE = TYPES.register("blast_furnace",
			() -> RecipeType.simple(MineFantasyReforged.id("blast_furnace")));
	public static final RegistryObject<RecipeSerializer<BlastFurnaceRecipe>> BLAST_FURNACE_SERIALIZER = SERIALIZERS.register("blast_furnace",
			() -> new SmeltRecipe.Serializer<>(BlastFurnaceRecipe::new));

	// ------------------------------------------------------------------ cooking (M6b)
	public static final RegistryObject<RecipeType<KitchenBenchRecipe>> KITCHEN_BENCH = TYPES.register("kitchen_bench",
			() -> RecipeType.simple(MineFantasyReforged.id("kitchen_bench")));
	public static final RegistryObject<RecipeSerializer<KitchenBenchRecipe>> KITCHEN_BENCH_SERIALIZER = SERIALIZERS.register("kitchen_bench",
			KitchenBenchRecipe.Serializer::new);
	public static final RegistryObject<RecipeType<RoastRecipe>> ROAST = TYPES.register("roast",
			() -> RecipeType.simple(MineFantasyReforged.id("roast")));
	public static final RegistryObject<RecipeSerializer<RoastRecipe>> ROAST_SERIALIZER = SERIALIZERS.register("roast",
			RoastRecipe.Serializer::new);

	public static final RegistryObject<RecipeType<QuernRecipe>> QUERN = TYPES.register("quern",
			() -> RecipeType.simple(MineFantasyReforged.id("quern")));
	public static final RegistryObject<RecipeSerializer<QuernRecipe>> QUERN_SERIALIZER = SERIALIZERS.register("quern",
			QuernRecipe.Serializer::new);
	public static final RegistryObject<RecipeType<TannerRecipe>> TANNER = TYPES.register("tanner",
			() -> RecipeType.simple(MineFantasyReforged.id("tanner")));
	public static final RegistryObject<RecipeSerializer<TannerRecipe>> TANNER_SERIALIZER = SERIALIZERS.register("tanner",
			TannerRecipe.Serializer::new);
	public static final RegistryObject<RecipeType<SalvageRecipe>> SALVAGE = TYPES.register("salvage",
			() -> RecipeType.simple(MineFantasyReforged.id("salvage")));
	public static final RegistryObject<RecipeSerializer<SalvageRecipe>> SALVAGE_SERIALIZER = SERIALIZERS.register("salvage",
			SalvageRecipe.Serializer::new);
	public static final RegistryObject<RecipeType<minefantasy.mfr.recipe.SpecialRecipe>> SPECIAL = TYPES.register("special",
			() -> RecipeType.simple(MineFantasyReforged.id("special")));
	public static final RegistryObject<RecipeSerializer<minefantasy.mfr.recipe.SpecialRecipe>> SPECIAL_SERIALIZER = SERIALIZERS.register("special",
			minefantasy.mfr.recipe.SpecialRecipe.Serializer::new);
	public static final RegistryObject<RecipeType<TransformationRecipe>> TRANSFORMATION = TYPES.register("transformation",
			() -> RecipeType.simple(MineFantasyReforged.id("transformation")));
	public static final RegistryObject<RecipeSerializer<TransformationRecipe>> TRANSFORMATION_SERIALIZER = SERIALIZERS.register("transformation",
			TransformationRecipe.Serializer::new);

	private MFRRecipes() {}

	public static void register(IEventBus bus)
	{
		SERIALIZERS.register(bus);
		TYPES.register(bus);
		CraftingHelper.register(ConfigCondition.Serializer.INSTANCE);
		CraftingHelper.register(MaterialIngredient.ID, MaterialIngredient.Serializer.INSTANCE);
	}
}
