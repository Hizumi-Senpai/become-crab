package com.keida.becomecrab;

/** Which crab parts to show right now. */
final class CrabLook
{
	private static final CrabForm[] PETS = {CrabForm.RAINBOW_CRAB, CrabForm.BLUE_CRAB, CrabForm.BABY_CRAB};
	private static final CrabForm[] BODIES = {CrabForm.GEMSTONE_CRAB, CrabForm.FULL_CRAB};
	static final CrabLook HUMAN = new CrabLook(null, false, false, null);

	/** The crab that follows you, or null. */
	final CrabForm pet;
	final boolean claw;
	final boolean helmet;
	/** The whole crab you turn into, or null. It hides the claw and helmet. */
	final CrabForm body;
	final PetColor petColor;

	private CrabLook(CrabForm pet, boolean claw, boolean helmet, CrabForm body)
	{
		this(pet, claw, helmet, body, PetColor.NORMAL);
	}

	private CrabLook(CrabForm pet, boolean claw, boolean helmet, CrabForm body, PetColor petColor)
	{
		this.petColor = petColor;
		this.pet = pet;
		this.claw = claw;
		this.helmet = helmet;
		this.body = body;
	}

	static CrabLook at(int kills, boolean showPet, boolean showParts, boolean showBody)
	{
		CrabForm body = !showBody ? null : best(kills, BODIES);
		boolean parts = showParts && body == null;
		return new CrabLook(
			showPet ? best(kills, PETS) : null,
			parts && CrabForm.CLAW.unlockedAt(kills),
			parts && CrabForm.HELMET.unlockedAt(kills),
			body);
	}

	CrabLook with(PetColor color)
	{
		return new CrabLook(pet, claw, helmet, body, color);
	}

	boolean human()
	{
		return pet == null && !claw && !helmet && body == null;
	}

	/** This look as one number, to send to others. */
	int code()
	{
		return (pet == null ? 0 : pet.ordinal() + 1) | (claw ? 1 << 4 : 0) | (helmet ? 1 << 5 : 0) | (body == null ? 0 : body.ordinal() + 1 << 8);
	}

	/** Reads a look from someone else. Parts that make no sense are left out. */
	static CrabLook fromCode(int code)
	{
		return new CrabLook(form(code & 15, PETS), (code >> 4 & 1) == 1, (code >> 5 & 1) == 1, form(code >> 8 & 15, BODIES));
	}

	private static CrabForm form(int number, CrabForm[] allowed)
	{
		for (CrabForm form : allowed)
		{
			if (form.ordinal() + 1 == number)
			{
				return form;
			}
		}
		return null;
	}

	private static CrabForm best(int kills, CrabForm[] bestFirst)
	{
		for (CrabForm form : bestFirst)
		{
			if (form.unlockedAt(kills))
			{
				return form;
			}
		}
		return null;
	}
}
