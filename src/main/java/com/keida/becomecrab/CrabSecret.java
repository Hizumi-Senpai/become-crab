package com.keida.becomecrab;

/** Things to find by yourself. Each gives your pet a new color. */
enum CrabSecret
{
	MESSENGER("Crab messenger", "He has family everywhere.", PetColor.GOLD),
	DANCE("Crab rave", "He loves a good dance.", PetColor.PINK),
	ALONE("Just you and him", "Some moments are better without a crowd.", PetColor.MIDNIGHT),
	UNCLE_GARY("Uncle Gary", "Careful what you wear around him.", PetColor.GHOST);

	final String title;
	/** All you get to see until you find it. */
	final String hint;
	final PetColor color;

	CrabSecret(String title, String hint, PetColor color)
	{
		this.title = title;
		this.hint = hint;
		this.color = color;
	}
}
