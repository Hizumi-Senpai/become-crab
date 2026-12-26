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
		CHAT, MELEE, RANGED, MAGIC, WEAPON, LEVEL, ALONE, CROWD, TOP_PLAYER, TOP_IS_YOU, LAST_WINNER, RICH, GARY, RAVE, NIGHT, CRABMAS, HALF_CRAB, FULL_CRAB, SON,
		MISS, BIG_HIT, RECORD, LEAVING, RISING,
		/** Goodbye to someone who just beat their first crab, and to someone who just reached a new form. */
		WELCOME, PINCH,
		/** The answer to everyone who summoned the crab. */
		SUMMONED,
		/** Said by the players on the board, not by the crab. */
		CHANT,
		/** Said by a player who is a Gemstone Crab, back to the big one. */
		CHILD,
		/** Said by a player who got pinched. */
		OUCH
	}

	private static final int QUIET_TICKS = 50;
	private static final int EXTRA_QUIET_TICKS = 50;
	private static final int REMEMBERED = 25;
	private static final int JUST_NOW = 3;

	private final Map<Mood, List<String>> lines = new EnumMap<>(Mood.class);
	private final Random random;
	/** The latest lines before filling in facts, so none comes back too soon. */
	private final Deque<String> recent = new ArrayDeque<>();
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
		Map<String, String> choices = new LinkedHashMap<>();
		for (String line : lines.get(moods.get(random.nextInt(moods.size()))))
		{
			String filled = line;
			for (Map.Entry<String, String> fact : facts.entrySet())
			{
				filled = filled.replace("{" + fact.getKey() + "}", fact.getValue());
			}
			if (filled.indexOf('{') < 0)
			{
				choices.put(line, filled);
			}
		}
		if (choices.isEmpty())
		{
			return null;
		}
		List<String> fresh = new ArrayList<>(choices.keySet());
		fresh.removeAll(recent);
		if (fresh.isEmpty())
		{
			// All were said lately, so take the one said longest ago, unless that was only just now.
			List<String> said = new ArrayList<>(recent);
			said.subList(Math.max(0, said.size() - JUST_NOW), said.size()).clear();
			said.retainAll(choices.keySet());
			if (said.isEmpty())
			{
				return null;
			}
			fresh.add(said.get(0));
		}
		String line = fresh.get(random.nextInt(fresh.size()));
		recent.remove(line);
		recent.add(line);
		if (recent.size() > REMEMBERED)
		{
			recent.remove();
		}
		nextTick = tick + QUIET_TICKS + random.nextInt(EXTRA_QUIET_TICKS);
		return choices.get(line);
	}

	/** A line for a player: a chant when the crab rises, or an answer to their father. */
	String playerLine(Mood mood)
	{
		List<String> choices = lines.get(mood);
		return choices.get(random.nextInt(choices.size()));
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
