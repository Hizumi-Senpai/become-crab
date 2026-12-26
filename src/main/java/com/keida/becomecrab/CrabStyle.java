package com.keida.becomecrab;

import net.runelite.api.Skill;

/** What you trained on a crab, judged by the XP you got. */
enum CrabStyle
{
	ATTACK("Attack"), STRENGTH("Strength"), DEFENCE("Defence"), RANGED("Ranged"), MAGIC("Magic");

	final String title;

	CrabStyle(String title)
	{
		this.title = title;
	}

	/** Null for skills that are not a combat style. */
	static CrabStyle of(Skill skill)
	{
		for (CrabStyle style : values())
		{
			if (style.name().equals(skill.name()))
			{
				return style;
			}
		}
		return null;
	}

	Skill skill()
	{
		return Skill.valueOf(name());
	}
}
