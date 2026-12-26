package com.keida.becomecrab;

/**
 * What happens to you after your very first crab: it pinches you, and for a few
 * seconds you turn into the forms you could unlock, one after the other. Counts in game ticks.
 */
final class WelcomeShow
{
	/** From which tick you look like what, and what you say about it. */
	private enum Scene
	{
		OUCH(2, null, "OW! It pinched me!"),
		BRAVE(5, null, "It is only a small pinch. I am fine."),
		PINCHY(8, null, "Why do I feel so pinchy?"),
		BABY_CRAB(11, CrabForm.BABY_CRAB, "Aww, hello little guy!"),
		CLAW(13, CrabForm.CLAW, "Wait... my hand!"),
		HELMET(16, CrabForm.HELMET, "I can see behind me!"),
		RAINBOW_CRAB(18, CrabForm.RAINBOW_CRAB, null),
		FULL_CRAB(20, CrabForm.FULL_CRAB, "I can only walk sideways!"),
		GEMSTONE_CRAB(23, CrabForm.GEMSTONE_CRAB, "I AM THE CRAB!"),
		HUMAN(27, null, "What... was THAT?!");

		final int from;
		final CrabForm form;
		final String words;

		Scene(int from, CrabForm form, String words)
		{
			this.from = from;
			this.form = form;
			this.words = words;
		}
	}

	private int tick;
	private Scene scene;

	void start()
	{
		tick = 1;
		scene = null;
	}

	void stop()
	{
		tick = 0;
		scene = null;
	}

	/** One game tick later. Returns true when the show is over, once. */
	boolean advance()
	{
		if (tick == 0)
		{
			return false;
		}
		for (Scene next : Scene.values())
		{
			if (next.from == tick)
			{
				scene = next;
			}
		}
		tick++;
		return scene == Scene.HUMAN;
	}

	/** What you look like in the show, or null for your own look. */
	CrabForm form()
	{
		return scene == null ? null : scene.form;
	}

	/** True at the tick the pinch hurts. */
	boolean hurts()
	{
		return scene == Scene.OUCH && tick - 1 == Scene.OUCH.from;
	}

	/** What you say at this tick, or null. */
	String words()
	{
		return scene != null && scene.from == tick - 1 ? scene.words : null;
	}
}
