package com.keida.becomecrab;

/** The steps from human to crab, by crabs killed. */
enum CrabForm
{
	DANCE(1, "Crab dance", "You dance after every crab."),
	BABY_CRAB(10, "Baby crab pet", "A little red crab follows you around."),
	CLAW(50, "Crab claw", "One of your hands is a claw now."),
	HELMET(100, "Crab helmet", "You grew eyestalks."),
	BLUE_CRAB(250, "Blue crab pet", "Your crab grew up. It is also blue."),
	RAINBOW_CRAB(500, "Rainbow crab pet", "Too many gems. Your crab is a rainbow."),
	FULL_CRAB(1_000, "Full crab", "There is no human left."),
	GEMSTONE_CRAB(10_000, "Gemstone Crab", "You are the crab they come to fight.");

	final int kills;
	final String title;
	final String story;

	CrabForm(int kills, String title, String story)
	{
		this.kills = kills;
		this.title = title;
		this.story = story;
	}

	boolean unlockedAt(int kills)
	{
		return kills >= this.kills;
	}

	/** The next step, or null once you are the Gemstone Crab. */
	static CrabForm next(int kills)
	{
		for (CrabForm form : values())
		{
			if (!form.unlockedAt(kills))
			{
				return form;
			}
		}
		return null;
	}

	/** The step reached by exactly this kill, or null. */
	static CrabForm reachedAt(int kills)
	{
		for (CrabForm form : values())
		{
			if (form.kills == kills)
			{
				return form;
			}
		}
		return null;
	}

	@Override
	public String toString()
	{
		return title;
	}
}
