package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.util.EnumSet;
import java.util.Set;
import org.junit.Test;

public class CrabSecretTest
{
	@Test
	public void everyColorHasItsOwnSecret()
	{
		Set<PetColor> colors = EnumSet.of(PetColor.NORMAL);
		for (CrabSecret secret : CrabSecret.values())
		{
			assertTrue(colors.add(secret.color));
			assertEquals(secret, secret.color.secret());
		}
		assertEquals(EnumSet.allOf(PetColor.class), colors);
		assertNull(PetColor.NORMAL.secret());
	}

	@Test
	public void paintKeepsLightAndDarkApart()
	{
		for (PetColor color : PetColor.values())
		{
			for (int old = 0; old < 65_536; old += 7)
			{
				short painted = color.paint((short) old);
				if (color == PetColor.NORMAL)
				{
					assertEquals((short) old, painted);
				}
				else
				{
					assertTrue((painted & 127) >= 2 && (painted & 127) <= 112);
				}
			}
			assertTrue(color.name(), (color.paint((short) 90) & 127) > (color.paint((short) 20) & 127));
		}
	}
}
