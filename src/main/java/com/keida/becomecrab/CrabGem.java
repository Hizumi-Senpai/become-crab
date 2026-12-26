package com.keida.becomecrab;

import java.util.Locale;

/** What a shell can give you. */
enum CrabGem
{
	OPAL("Opals", "opals"), JADE("Jades", "jades"), RED_TOPAZ("Red topaz", "redTopaz"), SAPPHIRE("Sapphires", "sapphires"),
	EMERALD("Emeralds", "emeralds"), RUBY("Rubies", "rubies"), DIAMOND("Diamonds", "diamonds"), DRAGONSTONE("Dragonstones", "dragonstones");

	final String title;
	/** The name it is saved under, the same as in the Gemstone Crab plugin. */
	final String key;

	CrabGem(String title, String key)
	{
		this.title = title;
		this.key = key;
	}

	/** Which gem the game's message is about, or null. */
	static CrabGem in(String message)
	{
		String text = message.toLowerCase(Locale.ENGLISH);
		for (CrabGem gem : values())
		{
			if (text.contains(gem.name().toLowerCase(Locale.ENGLISH).replace('_', ' ')))
			{
				return gem;
			}
		}
		return null;
	}
}
