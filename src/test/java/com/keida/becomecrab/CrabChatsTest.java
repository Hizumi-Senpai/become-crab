package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Random;
import java.util.Set;
import org.junit.Test;

public class CrabChatsTest
{
	@Test
	public void everyTalkIsBetweenTheTwoOfYou()
	{
		for (CrabChats.Chat chat : new CrabChats(new Random(1)).all())
		{
			assertTrue(chat.from <= chat.to);
			assertTrue("short enough", chat.lines.size() >= 1 && chat.lines.size() <= 4);
			for (int i = 0; i < chat.lines.size(); i++)
			{
				String words = chat.lines.get(i).words;
				assertTrue(words, !words.isEmpty() && words.length() <= 60 && words.equals(words.trim()));
				assertFalse(words, words.replace("{name}", "Bob").contains("{"));
				assertTrue("they take turns", i == 0 || chat.lines.get(i).crab != chat.lines.get(i - 1).crab);
			}
		}
	}

	@Test
	public void hearsThemAllBeforeOneComesBack()
	{
		List<String> everyone = new ArrayList<>(Arrays.asList(CrabChats.BIG, CrabChats.THANKS, CrabChats.HI));
		for (CrabCousins.Family family : CrabCousins.Family.values())
		{
			everyone.add(family.name());
		}
		for (String who : everyone)
		{
			for (int kills : new int[]{0, 1, 9, 10, 49, 50, 99, 100, 250, 500, 999, 1_000, 9_999, 10_000, 1_000_000})
			{
				CrabChats chats = new CrabChats(new Random(kills));
				Set<List<CrabChats.Line>> heard = new HashSet<>();
				while (heard.add(chats.pick(who, kills)))
				{
					assertTrue(heard.size() < 100);
				}
				assertTrue(who + " needs more to talk about at " + kills, heard.size() >= (who.equals(CrabChats.BIG) && kills > 0 ? 8 : 3));
			}
		}
	}

	@Test
	public void keepsTheTalksApart()
	{
		CrabChats chats = new CrabChats(new Random(1));
		for (CrabChats.Chat chat : chats.all())
		{
			assertTrue(chat.who, Arrays.asList("ANY", "BIG", "HI", "THANKS").contains(chat.who) || CrabCousins.Family.valueOf(chat.who) != null);
		}
		for (int i = 0; i < 200; i++)
		{
			List<CrabChats.Line> picked = chats.pick("FROST", 10);
			String who = chats.all().stream().filter(chat -> chat.lines == picked).findFirst().get().who;
			assertTrue(who, who.equals("ANY") || who.equals("FROST"));
		}
	}

	@Test
	public void worksInEveryLanguage()
	{
		Locale before = Locale.getDefault();
		try
		{
			// Turkish has its own small letter for I.
			Locale.setDefault(new Locale("tr", "TR"));
			assertEquals(CrabCousins.Family.KING, CrabCousins.family("KING SAND CRAB"));
			assertEquals(CrabCousins.Family.HERMIT, CrabCousins.family("Hermit crab"));
			assertEquals(CrabGem.SAPPHIRE, CrabGem.in("You mine an uncut sapphire."));
		}
		finally
		{
			Locale.setDefault(before);
		}
	}

	@Test
	public void knowsTheFamily()
	{
		assertEquals(CrabCousins.Family.ROCK, CrabCousins.family("Giant Rock Crab"));
		assertEquals(CrabCousins.Family.SAND, CrabCousins.family("Sand Crab"));
		assertEquals(CrabCousins.Family.KING, CrabCousins.family("King Sand Crab"));
		assertEquals(CrabCousins.Family.HERMIT, CrabCousins.family("Hermit crab"));
		assertEquals(CrabCousins.Family.OTHER, CrabCousins.family("Crab"));
		for (String nobody : new String[]{null, "", "Rocks", "Gemstone Crab", "Jewelled Crab (red)", "Jewelled Crab", "Goblin", "Gemstone Crab Shell"})
		{
			assertNull(nobody, CrabCousins.family(nobody));
		}
	}

	@Test
	public void everyFormHasAChapter()
	{
		for (CrabForm form : CrabForm.values())
		{
			assertTrue(form.title, form.lore.length() > 80);
		}
	}
}
