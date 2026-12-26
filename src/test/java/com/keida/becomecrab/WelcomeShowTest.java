package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.junit.Test;

public class WelcomeShowTest
{
	/** The next crab climbs out about this many ticks after the last one left. */
	private static final int NEXT_CRAB = 30;

	@Test
	public void showsWhatYouCanBecomeAndEndsInTime()
	{
		WelcomeShow show = new WelcomeShow();
		assertFalse("nothing before it starts", show.advance());
		assertNull(show.form());
		for (int again = 0; again < 2; again++)
		{
			show.start();
			Set<CrabForm> seen = new LinkedHashSet<>();
			List<String> said = new ArrayList<>();
			int ticks = 1;
			while (!show.advance())
			{
				ticks++;
				seen.add(show.form());
				if (show.words() != null)
				{
					said.add(show.words());
				}
				assertTrue("ends before the next crab", ticks < NEXT_CRAB);
			}
			assertEquals(new ArrayList<>(Arrays.asList(null, CrabForm.BABY_CRAB, CrabForm.CLAW, CrabForm.HELMET, CrabForm.RAINBOW_CRAB, CrabForm.FULL_CRAB,
				CrabForm.GEMSTONE_CRAB)), new ArrayList<>(seen));
			assertEquals("each line once", 8, said.size());
			assertNull("yourself again", show.form());
			assertEquals("What... was THAT?!", show.words());
			show.stop();
			assertFalse(show.advance());
			assertNull(show.words());
		}
	}
}
