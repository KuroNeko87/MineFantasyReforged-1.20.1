/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import com.google.gson.JsonObject;
import minefantasy.mfr.material.CustomMaterial;
import minefantasy.mfr.material.CustomMaterialRegistry;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraftforge.common.crafting.CraftingHelper;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * One research entry (1.12.2 InformationBase). Loaded from JSON by {@link KnowledgeRegistry}; pages stay JSON and are
 * interpreted by the client page renderers, so pages for recipe types that aren't ported yet are simply skipped.
 */
public class KnowledgeEntry {

	private final String name;
	private final KnowledgeCategory category;
	private final int x;
	private final int y;
	private final int artefacts;
	private final JsonObject iconJson;
	@Nullable
	private final String parentName;
	private final boolean startsUnlocked;
	private final boolean special;
	private final boolean perk;
	private final Map<Skill, Integer> skills;
	@Nullable
	private final String metalTier;
	private final List<JsonObject> pages;

	@Nullable
	private KnowledgeEntry parent;
	@Nullable
	private ItemStack icon;

	public KnowledgeEntry(String name, KnowledgeCategory category, int x, int y, int artefacts, JsonObject iconJson,
			@Nullable String parentName, boolean startsUnlocked, boolean special, boolean perk, Map<Skill, Integer> skills,
			@Nullable String metalTier, List<JsonObject> pages)
	{
		this.name = name;
		this.category = category;
		this.x = x;
		this.y = y;
		this.artefacts = artefacts;
		this.iconJson = iconJson;
		this.parentName = parentName;
		this.startsUnlocked = startsUnlocked;
		this.special = special;
		this.perk = perk;
		this.skills = skills;
		this.metalTier = metalTier;
		this.pages = pages;
	}

	void resolveParent(Map<String, KnowledgeEntry> all)
	{
		parent = parentName != null ? all.get(parentName) : null;
	}

	public String getName()
	{
		return name;
	}

	public KnowledgeCategory getCategory()
	{
		return category;
	}

	public int getX()
	{
		return x;
	}

	public int getY()
	{
		return y;
	}

	/** Artefacts that have to be studied at a research bench to unlock this entry */
	public int getArtefactCount()
	{
		return artefacts;
	}

	@Nullable
	public KnowledgeEntry getParent()
	{
		return parent;
	}

	public boolean startsUnlocked()
	{
		return startsUnlocked;
	}

	/** Special entries get the spiked frame */
	public boolean isSpecial()
	{
		return special;
	}

	/** Perks are bought with skill levels (mastery page) */
	public boolean isPerk()
	{
		return perk;
	}

	public Map<Skill, Integer> getSkillRequirements()
	{
		return skills;
	}

	public List<JsonObject> getPages()
	{
		return pages;
	}

	/** Item shown in the research tree; a book when the item doesn't exist (yet) */
	public ItemStack getIcon()
	{
		if (icon == null)
		{
			try
			{
				icon = CraftingHelper.getItemStack(iconJson, true);
			}
			catch (Exception e)
			{
				icon = new ItemStack(Items.BOOK);
			}
		}
		return icon;
	}

	public Component getTitle()
	{
		return Component.translatable("knowledge." + name);
	}

	/** 1.12.2 setDescriptValues(getMetalTier(...)): the crafting tier of the metal this entry teaches */
	public Component getDescription()
	{
		if (metalTier != null)
		{
			CustomMaterial material = CustomMaterialRegistry.getMaterial(metalTier);
			Object tier = material != CustomMaterialRegistry.NONE ? material.getCrafterTier() : "?";
			return Component.translatable("knowledge." + name + ".desc", tier);
		}
		return Component.translatable("knowledge." + name + ".desc");
	}
}
