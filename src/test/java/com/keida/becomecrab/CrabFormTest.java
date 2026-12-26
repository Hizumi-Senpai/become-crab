package com.keida.becomecrab;

import static org.junit.Assert.*;
import org.junit.Test;

public class CrabFormTest
{
	@Test
	public void formsUnlockInOrder()
	{
		int before = 0;
		for (CrabForm form : CrabForm.values())
		{
			assertTrue(form.kills > before);
			assertFalse(form.unlockedAt(form.kills - 1));
			assertTrue(form.unlockedAt(form.kills));
			assertEquals(form, CrabForm.next(form.kills - 1));
			assertEquals(form, CrabForm.reachedAt(form.kills));
			assertNull(CrabForm.reachedAt(form.kills + 1));
			before = form.kills;
		}
		assertNull(CrabForm.next(10_000));
	}

	@Test
	public void youChangeBitByBit()
	{
		CrabLook human = CrabLook.at(9, true, true, true);
		assertNull(human.pet);
		assertFalse(human.claw || human.helmet || human.body != null);

		CrabLook claw = CrabLook.at(60, true, true, true);
		assertEquals(CrabForm.BABY_CRAB, claw.pet);
		assertTrue(claw.claw && !claw.helmet);

		CrabLook half = CrabLook.at(500, true, true, true);
		assertEquals(CrabForm.RAINBOW_CRAB, half.pet);
		assertTrue(half.claw && half.helmet && half.body == null);

		CrabLook full = CrabLook.at(1_000, true, true, true);
		assertEquals(CrabForm.FULL_CRAB, full.body);
		assertFalse("a whole crab does not need a helmet", full.claw || full.helmet);
		assertEquals(CrabForm.GEMSTONE_CRAB, CrabLook.at(12_345, true, true, true).body);
	}

	@Test
	public void everyPartCanBeSwitchedOff()
	{
		CrabLook look = CrabLook.at(12_345, false, false, false);
		assertNull(look.pet);
		assertNull(look.body);
		assertFalse(look.claw || look.helmet);
		assertTrue("parts come back when the body is off", CrabLook.at(12_345, false, true, false).helmet);
	}

	@Test
	public void settingsOfferEveryForm()
	{
		assertEquals(CrabForm.values().length + 1, BecomeCrabConfig.TryOn.values().length);
		for (CrabForm form : CrabForm.values())
		{
			assertEquals(form, BecomeCrabConfig.TryOn.valueOf(form.name()).form);
			assertEquals("the show does not hide your own form", form == CrabForm.PINCH ? null : form, BecomeCrabConfig.TryOn.valueOf(form.name()).look());
		}
	}

	@Test
	public void looksSurviveBeingSent()
	{
		for (int kills : new int[]{0, 10, 50, 100, 250, 500, 1_000, 10_000})
		{
			for (int off = 0; off < 8; off++)
			{
				CrabLook look = CrabLook.at(kills, (off & 1) == 0, (off & 2) == 0, (off & 4) == 0);
				CrabLook sent = CrabLook.fromCode(look.code());
				assertEquals(look.pet, sent.pet);
				assertEquals(look.body, sent.body);
				assertEquals(look.claw, sent.claw);
				assertEquals(look.helmet, sent.helmet);
				assertEquals(look.human(), sent.human());
			}
		}
		assertTrue(CrabLook.fromCode(0).human());
		assertNull("a claw is not a pet", CrabLook.fromCode(CrabForm.CLAW.ordinal() + 1).pet);
	}
}
