package com.keida.becomecrab;

final class Names
{
	private Names()
	{
	}

	/** Player names have up to 12 letters, digits, spaces, dashes or underscores. */
	static String clean(String name)
	{
		String clean = name == null ? "" : name.replace('\u00A0', ' ').replaceAll("[^A-Za-z0-9 _-]", "").trim();
		return clean.length() > 12 ? clean.substring(0, 12) : clean;
	}
}
