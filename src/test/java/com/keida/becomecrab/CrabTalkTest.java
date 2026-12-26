package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.util.*;
import org.junit.Test;

public class CrabTalkTest
{
	private static final Map<String, String> FACTS = new HashMap<>();

	static
	{
		for (String[] fact : new String[][]{{"name", "Crab Lord"}, {"weapon", "Abyssal whip"}, {"style", "Strength"}, {"level", "85"}, {"left", "14"},
			{"players", "21"}, {"kills", "1,234"}, {"hit", "55"}, {"top", "Zezima"}, {"winner", "Iron Pinch"}, {"gp", "12.3m gp"}})
		{
			FACTS.put(fact[0], fact[1]);
		}
	}

	@Test
	public void everyMoodHasLinesThatFit()
	{
		new CrabTalk(new Random(1)).lines().forEach((mood, lines) ->
		{
			assertTrue(mood + " needs more lines", lines.size() >= 3);
			for (String line : lines)
			{
				String filled = line;
				for (Map.Entry<String, String> fact : FACTS.entrySet())
				{
					filled = filled.replace("{" + fact.getKey() + "}", fact.getValue());
				}
				assertFalse("unknown word in " + line, filled.contains("{"));
				assertTrue(filled, filled.length() <= 70 && line.equals(line.trim()));
			}
		});
	}

	@Test
	public void neverSaysAnUnfilledLineOrRepeats()
	{
		CrabTalk talk = new CrabTalk(new Random(1));
		assertNull("needs a weapon", talk.say(0, Collections.singletonList(CrabTalk.Mood.WEAPON), Collections.emptyMap()));
		assertTrue("silence is not a break", talk.ready(0));
		String last = null;
		int said = 0;
		for (int tick = 0; tick < 10_000; tick++)
		{
			if (talk.ready(tick))
			{
				String line = talk.say(tick, Arrays.asList(CrabTalk.Mood.values()), said % 2 == 0 ? FACTS : Collections.singletonMap("name", "Bob"));
				if (line != null)
				{
					assertNotEquals(last, line);
					assertFalse(line, line.contains("{"));
					last = line;
					said++;
				}
			}
		}
		assertTrue("about once a minute at most, was " + said, said > 90 && said <= 210);
	}
}
