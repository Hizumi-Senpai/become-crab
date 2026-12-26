package com.keida.becomecrab;

import java.util.Locale;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.coords.LocalPoint;

/** The other crabs in the world. They know the big one, and talk about him now and then. */
final class CrabCousins
{
	enum Family
	{
		/** King comes before sand, because he is both. */
		KING("the King Sand Crab"), ROCK("the Rock Crabs"), SAND("the Sand Crabs"), AMMONITE("the Ammonite Crabs"), SWAMP("the Swamp Crabs"), FROST("the Frost Crabs"),
		HERMIT(null), OTHER(null);

		/** What the Gemstone Crab calls them, or null if it never does. */
		final String title;

		Family(String title)
		{
			this.title = title;
		}
	}

	private static final int NEAR = 6 * Perspective.LOCAL_TILE_SIZE;
	private static final int FIRST_TICKS = 10;
	/** The wait after a talk. It gets longer each time, so nobody gets tired of it. */
	private static final int WAIT_TICKS = 100;
	private static final int LONGEST_WAIT_TICKS = 500;
	/** After this long without crabs they start over. */
	private static final int AWAY_TICKS = 200;

	private int nearTick = -AWAY_TICKS;
	private int nextTick;
	private int talks;

	/** The family of an NPC, or null if it is no crab that talks. */
	static Family family(String name)
	{
		String text = name == null ? "" : name.toLowerCase(Locale.ENGLISH);
		// The big one speaks for himself, and in the raid people are busy.
		if (!text.endsWith("crab") || text.startsWith("gemstone") || text.startsWith("jewelled"))
		{
			return null;
		}
		for (Family family : Family.values())
		{
			if (text.contains(family.name().toLowerCase(Locale.ENGLISH)))
			{
				return family;
			}
		}
		return Family.OTHER;
	}

	/** A crab close to you that wants to talk now, or null. The one you fight comes first. */
	NPC talker(Iterable<? extends NPC> npcs, Player me, int tick)
	{
		LocalPoint here = me.getLocalLocation();
		NPC best = null;
		int closest = NEAR + 1;
		for (NPC npc : npcs)
		{
			if (npc == null || npc.isDead() || family(npc.getName()) == null)
			{
				continue;
			}
			int far = npc.getLocalLocation().distanceTo(here);
			far = me.getInteracting() == npc ? 0 : far;
			if (far < closest)
			{
				best = npc;
				closest = far;
			}
		}
		if (best == null)
		{
			return null;
		}
		if (tick - nearTick >= AWAY_TICKS)
		{
			talks = 0;
			nextTick = tick + FIRST_TICKS;
		}
		nearTick = tick;
		if (tick < nextTick)
		{
			return null;
		}
		talks++;
		nextTick = tick + Math.min(LONGEST_WAIT_TICKS, WAIT_TICKS * talks);
		return best;
	}
}
