/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.recipe;

import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import minefantasy.mfr.MineFantasyReforged;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import minefantasy.mfr.material.CustomMaterialType;
import minefantasy.mfr.material.MaterialHelper;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.GsonHelper;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraftforge.common.crafting.AbstractIngredient;
import net.minecraftforge.common.crafting.IIngredientSerializer;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Stream;

/**
 * {@code {"type": "minefantasyreforged:material", "item": "minefantasyreforged:bar", "material_type": "metal_material",
 * "excluded_materials": ["scrap_wood"]}}: the item made of any material of that type (1.12.2 item_material ingredient).
 */
public class MaterialIngredient extends AbstractIngredient {

	public static final ResourceLocation ID = MineFantasyReforged.id("material");

	private final Item item;
	private final CustomMaterialType type;
	private final Set<String> excluded;

	public MaterialIngredient(Item item, CustomMaterialType type, Set<String> excluded)
	{
		super(Stream.of(new Ingredient.ItemValue(new ItemStack(item))));
		this.item = item;
		this.type = type;
		this.excluded = Set.copyOf(excluded);
	}

	@Override
	public boolean test(@Nullable ItemStack stack)
	{
		if (stack == null || !stack.is(item))
			return false;
		CustomMaterial material = MaterialHelper.getMain(stack);
		return material != CustomMaterialRegistry.NONE && material.getType() == type && !excluded.contains(material.getName());
	}

	public Item getItem()
	{
		return item;
	}

	public CustomMaterialType getType()
	{
		return type;
	}

	/** Whether a material of this ingredient's type may be used here */
	public boolean allows(String material)
	{
		return !excluded.contains(material);
	}

	/** One stack per allowed material, for recipe viewers */
	@Override
	public ItemStack[] getItems()
	{
		List<ItemStack> stacks = new ArrayList<>();
		for (CustomMaterial material : CustomMaterialRegistry.getList(type))
			if (!excluded.contains(material.getName()))
				stacks.add(MaterialHelper.construct(item, material.getName()));
		return stacks.isEmpty() ? new ItemStack[] {new ItemStack(item)} : stacks.toArray(ItemStack[]::new);
	}

	@Override
	public boolean isSimple()
	{
		return false;
	}

	@Override
	public boolean isEmpty()
	{
		return false;
	}

	@Override
	public IIngredientSerializer<? extends Ingredient> getSerializer()
	{
		return Serializer.INSTANCE;
	}

	@Override
	public JsonElement toJson()
	{
		JsonObject json = new JsonObject();
		json.addProperty("type", ID.toString());
		json.addProperty("item", BuiltInRegistries.ITEM.getKey(item).toString());
		json.addProperty("material_type", type.getName());
		JsonArray array = new JsonArray();
		excluded.forEach(array::add);
		json.add("excluded_materials", array);
		return json;
	}

	public static final class Serializer implements IIngredientSerializer<MaterialIngredient> {

		public static final Serializer INSTANCE = new Serializer();

		@Override
		public MaterialIngredient parse(JsonObject json)
		{
			Item item = GsonHelper.getAsItem(json, "item");
			CustomMaterialType type = CustomMaterialType.byName(GsonHelper.getAsString(json, "material_type"));
			List<String> excluded = new ArrayList<>();
			for (JsonElement element : GsonHelper.getAsJsonArray(json, "excluded_materials", new JsonArray()))
				excluded.add(element.getAsString());
			return new MaterialIngredient(item, type, Set.copyOf(excluded));
		}

		@Override
		public MaterialIngredient parse(FriendlyByteBuf buffer)
		{
			Item item = buffer.readById(BuiltInRegistries.ITEM);
			CustomMaterialType type = buffer.readEnum(CustomMaterialType.class);
			List<String> excluded = buffer.readList(FriendlyByteBuf::readUtf);
			return new MaterialIngredient(item, type, Set.copyOf(excluded));
		}

		@Override
		public void write(FriendlyByteBuf buffer, MaterialIngredient ingredient)
		{
			buffer.writeId(BuiltInRegistries.ITEM, ingredient.item);
			buffer.writeEnum(ingredient.type);
			buffer.writeCollection(ingredient.excluded, FriendlyByteBuf::writeUtf);
		}
	}
}
