package com.keida.becomecrab;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/** What the crab says to you, and when. Lines live in trash-talk.txt. */
final class CrabTalk
{
	enum Mood
	{
		CHAT, MELEE, RANGED, MAGIC, WEAPON, LEVEL, ALONE, CROWD, TOP_PLAYER, TOP_IS_YOU, LAST_WINNER, RICH, HALF_CRAB,
		MISS, BIG_HIT, RECORD, LEAVING, RISING,
		/** Said by the players on the board, not by the crab. */
		CHANT
	}

	private static final int QUIET_TICKS = 50;
	private static final int EXTRA_QUIET_TICKS = 50;

	private final Map<Mood, List<String>> lines = new EnumMap<>(Mood.class);
	private final Random random;
	private String last = "";
	private int nextTick;

	CrabTalk(Random random)
	{
		this.random = random;
		for (Mood mood : Mood.values())
		{
			lines.put(mood, new ArrayList<>());
		}
		try (InputStream in = CrabTalk.class.getResourceAsStream("trash-talk.txt");
			BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
		{
			for (String line = reader.readLine(); line != null; line = reader.readLine())
			{
				int split = line.indexOf('|');
				if (split > 0)
				{
					lines.get(Mood.valueOf(line.substring(0, split))).add(line.substring(split + 1));
				}
			}
		}
		catch (IOException e)
		{
			throw new IllegalStateException("Could not read trash-talk.txt", e);
		}
	}

	/** True when it is time to say something. */
	boolean ready(int tick)
	{
		return tick >= nextTick;
	}

	/**
	 * A line that fits one of these moods. Words in {braces} are filled in from
	 * the facts, and lines that need a missing fact are skipped.
	 */
	String say(int tick, List<Mood> moods, Map<String, String> facts)
	{
		List<String> choices = new ArrayList<>();
		for (String line : lines.get(moods.get(random.nextInt(moods.size()))))
		{
			String filled = line;
			for (Map.Entry<String, String> fact : facts.entrySet())
			{
				filled = filled.replace("{" + fact.getKey() + "}", fact.getValue());
			}
			if (filled.indexOf('{') < 0 && !filled.equals(last))
			{
				choices.add(filled);
			}
		}
		if (choices.isEmpty())
		{
			return null;
		}
		last = choices.get(random.nextInt(choices.size()));
		nextTick = tick + QUIET_TICKS + random.nextInt(EXTRA_QUIET_TICKS);
		return last;
	}

	/** One line players chant when the crab rises. */
	String chant()
	{
		List<String> chants = lines.get(Mood.CHANT);
		return chants.get(random.nextInt(chants.size()));
	}

	void hush(int untilTick)
	{
		nextTick = untilTick;
	}

	Map<Mood, List<String>> lines()
	{
		return lines;
	}
}
