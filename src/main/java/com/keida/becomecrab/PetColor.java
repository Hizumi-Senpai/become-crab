package com.keida.becomecrab;

/** Colors for your pet. All but the first belong to a secret. */
public enum PetColor
{
	NORMAL("Normal", 0, 0, 0, 0), GOLD("Gold", 8, 7, 100, 10), MIDNIGHT("Midnight", 43, 3, 45, 0), GHOST("Ghost white", 36, 1, 40, 62),
	PINK("Pink", 57, 6, 80, 28);

	private static final int LIGHTEST = 112;

	final String title;
	private final int hue;
	private final int saturation;
	/** How much of the old light and dark stays, in percent, and how much light is added. */
	private final int contrast;
	private final int light;

	PetColor(String title, int hue, int saturation, int contrast, int light)
	{
		this.title = title;
		this.hue = hue;
		this.saturation = saturation;
		this.contrast = contrast;
		this.light = light;
	}

	/** The secret that unlocks it, or null. */
	CrabSecret secret()
	{
		for (CrabSecret secret : CrabSecret.values())
		{
			if (secret.color == this)
			{
				return secret;
			}
		}
		return null;
	}

	/** A color the way the game stores it: 6 bits hue, 3 bits saturation and 7 bits light. */
	short paint(short color)
	{
		if (this == NORMAL)
		{
			return color;
		}
		return paint(color, hue, saturation, contrast, light);
	}

	static short paint(short color, int hue, int saturation, int contrast, int light)
	{
		int lightness = Math.min(LIGHTEST, (color & 127) * contrast / 100 + light);
		return (short) (hue << 10 | saturation << 7 | Math.max(2, lightness));
	}

	@Override
	public String toString()
	{
		return this == NORMAL ? title : title + " (secret)";
	}
}
