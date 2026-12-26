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
