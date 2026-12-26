package com.keida.becomecrab;

/** The steps from human to crab, by crabs killed. */
enum CrabForm
{
	PINCH(1, "The pinch", "It was only a small pinch.",
		"The crab said it was tradition. It did not say whose. Since then your hand itches, and the sea sounds like someone calling your name."),
	BABY_CRAB(10, "Baby crab pet", "A little red crab follows you around.",
		"You found it in your bag. You never packed a crab. It looks at you as if you are its mother. You have started saving it the best bits of your lunch."),
	CLAW(50, "Crab claw", "One of your hands is a claw now.",
		"You woke up and could not hold your weapon. Then you noticed you did not need one. When people ask, you say you were born with it. It feels true."),
	HELMET(100, "Crab helmet", "You grew eyestalks.",
		"You can see behind you now. It is mostly other people, hitting the crab. From up here they look so soft. And they walk so strangely, always forwards."),
	BLUE_CRAB(250, "Blue crab pet", "Your crab grew up. It is also blue.",
		"Your little crab molted. It came back blue, and twice as proud. That night you felt a draft on your own back, and the window was closed."),
	RAINBOW_CRAB(500, "Rainbow crab pet", "Too many gems. Your crab is a rainbow.",
		"There are gems in your boots. There are gems under your pillow. You did not mine them. The crab says everyone who stays long enough starts to grow a few."),
	FULL_CRAB(1_000, "Full crab", "There is no human left.",
		"There was no flash of light. You bent down to tie your boots, and there were no boots. The others still talk to you, but all you hear is clicking. It is a nice sound."),
	GEMSTONE_CRAB(10_000, "Gemstone Crab", "You are the crab they come to fight.",
		"Long ago an adventurer came here to hit a crab. The crab pinched them, and they never left. You always thought that story was about someone else. "
			+ "You dig down, count to eighteen, and climb out into the light. A stranger is waiting, with a new weapon and soft hands. You raise your claw. It is tradition.");

	final int kills;
	final String title;
	final String story;
	/** A chapter of the tale, to read once you got this far. */
	final String lore;

	CrabForm(int kills, String title, String story, String lore)
	{
		this.kills = kills;
		this.title = title;
		this.story = story;
		this.lore = lore;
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
