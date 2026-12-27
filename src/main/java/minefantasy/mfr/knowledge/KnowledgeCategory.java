/*==============================================================================
 = This file is part of MineFantasy Reforged (1.20.1 port)
 = Original source: https://github.com/TeamMFR/MineFantasyReforged
 = Original authors: AnonymousProductions (MineFantasy 2), TeamMFR
 = This code is licensed under GNU GPLv3
 =============================================================================*/

package minefantasy.mfr.knowledge;

import net.minecraft.network.chat.Component;

import javax.annotation.Nullable;

/** Tabs of the research book (1.12.2 InformationPage + the unpaged "basic" list) */
public enum KnowledgeCategory {
	BASICS("basics", "infoPage.basic", null),
	ARTISANRY("artisanry", "infoPage.artisanry", Skill.ARTISANRY),
	CONSTRUCTION("construction", "infoPage.construction", Skill.CONSTRUCTION),
	PROVISIONING("provisioning", "infoPage.provisioning", Skill.PROVISIONING),
	ENGINEERING("engineering", "infoPage.engineering", Skill.ENGINEERING),
	MASTERY("mastery", "infoPage.mastery", null);

	private final String id;
	private final String translationKey;
	@Nullable
	private final Skill skill;

	KnowledgeCategory(String id, String translationKey, @Nullable Skill skill)
	{
		this.id = id;
		this.translationKey = translationKey;
		this.skill = skill;
	}

	public String getId()
	{
		return id;
	}

	public Component getTitle()
	{
		return Component.translatable(translationKey);
	}

	@Nullable
	public Skill getSkill()
	{
		return skill;
	}

	public KnowledgeCategory next()
	{
		return values()[(ordinal() + 1) % values().length];
	}

	public static KnowledgeCategory byId(String id)
	{
		for (KnowledgeCategory category : values())
			if (category.id.equals(id))
				return category;
		return BASICS;
	}
}
