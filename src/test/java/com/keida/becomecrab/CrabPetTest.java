package com.keida.becomecrab;

import static org.junit.Assert.*;
import org.junit.Test;

public class CrabPetTest
{
	@Test
	public void facesTheRightWay()
	{
		assertEquals("south", 0, CrabPet.angle(0, -128));
		assertEquals("west", 512, CrabPet.angle(-128, 0));
		assertEquals("north", 1024, CrabPet.angle(0, 128));
		assertEquals("east", 1536, CrabPet.angle(128, 0));
	}

	@Test
	public void turnsTheShortWay()
	{
		assertEquals(2000, CrabPet.turn(16, 1900));
		assertEquals(16, CrabPet.turn(2000, 100));
		assertEquals(100, CrabPet.turn(90, 100));
		for (int from = 0; from < 2048; from += 37)
		{
			int at = from;
			for (int i = 0; i < 16; i++)
			{
				at = CrabPet.turn(at, 700);
			}
			assertEquals(700, at);
		}
	}
}
