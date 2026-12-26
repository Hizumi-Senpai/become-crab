package com.keida.becomecrab;

import static org.junit.Assert.*;
import java.util.HashSet;
import java.util.List;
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
			assertTrue("short enough", chat.lines.size() >= 2 && chat.lines.size() <= 4);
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
		for (int kills : new int[]{0, 1, 9, 10, 49, 50, 99, 100, 250, 500, 999, 1_000, 9_999, 10_000, 1_000_000})
		{
			CrabChats chats = new CrabChats(new Random(kills));
			long fitting = chats.all().stream().filter(chat -> kills >= chat.from && kills <= chat.to).count();
			assertTrue("enough to talk about at " + kills, fitting >= (kills == 0 ? 3 : 8));
			Set<List<CrabChats.Line>> heard = new HashSet<>();
			for (int i = 0; i < fitting; i++)
			{
				assertTrue("new at " + kills, heard.add(chats.pick(kills)));
			}
			assertFalse("then the oldest again", heard.add(chats.pick(kills)));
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
