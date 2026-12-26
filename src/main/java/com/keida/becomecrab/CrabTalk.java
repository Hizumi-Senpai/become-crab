package com.keida.becomecrab;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

/** What the crab says to you, and when. Lines live in trash-talk.txt. */
final class CrabTalk
{
	enum Mood
	{
		CHAT, MISS, BIG_HIT, LEAVING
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

	/** A line for this moment, or null when the crab is keeping quiet. */
	String say(int tick, Mood mood)
	{
		if (tick < nextTick && mood != Mood.LEAVING)
		{
			return null;
		}
		List<String> choices = lines.get(mood);
		String line = choices.get(random.nextInt(choices.size()));
		if (line.equals(last))
		{
			line = choices.get((choices.indexOf(line) + 1) % choices.size());
		}
		last = line;
		nextTick = tick + QUIET_TICKS + random.nextInt(EXTRA_QUIET_TICKS);
		return line;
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
