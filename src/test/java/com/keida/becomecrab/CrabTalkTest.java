package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.util.List;
import java.util.Random;
import org.junit.Test;

public class CrabTalkTest
{
	@Test
	public void everyMoodHasLinesThatFit()
	{
		for (List<String> lines : new CrabTalk(new Random(1)).lines().values())
		{
			assertTrue(lines.size() >= 5);
			for (String line : lines)
			{
				assertTrue(line, line.length() <= 60 && line.equals(line.trim()));
			}
		}
	}

	@Test
	public void takesBreaksAndDoesNotRepeat()
	{
		CrabTalk talk = new CrabTalk(new Random(1));
		String last = null;
		int said = 0;
		for (int tick = 0; tick < 10_000; tick++)
		{
			String line = talk.say(tick, CrabTalk.Mood.MISS);
			if (line != null)
			{
				assertNotEquals(last, line);
				last = line;
				said++;
			}
		}
		assertTrue("about once a minute at most, was " + said, said > 90 && said <= 200);
		assertNotNull("it always says goodbye", talk.say(10_000, CrabTalk.Mood.LEAVING));
	}
}
