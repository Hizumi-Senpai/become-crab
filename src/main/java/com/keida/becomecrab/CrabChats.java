package com.keida.becomecrab;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.*;

/**
 * Short talks between you and the crabs. They change as you turn into a crab.
 * Each line of crab-chats.txt is one talk: who it is with, from which to which
 * crab count, and then what the crab (C) and you (Y) say.
 */
final class CrabChats
{
	static final class Line
	{
		final boolean crab;
		final String words;

		Line(boolean crab, String words)
		{
			this.crab = crab;
			this.words = words;
		}
	}

	/** Talks with the Gemstone Crab. */
	static final String BIG = "BIG";
	/** You did what it asked, and tell it so. */
	static final String THANKS = "THANKS";
	/** You bring its greetings to another crab. */
	static final String HI = "HI";
	/** What every other crab could say. */
	private static final String ANY = "ANY";

	static final class Chat
	{
		final String who;
		final int from;
		final int to;
		final List<Line> lines = new ArrayList<>();

		Chat(String who, int from, int to)
		{
			this.who = who;
			this.from = from;
			this.to = to;
		}
	}

	private final List<Chat> chats = new ArrayList<>();
	/** What you heard, longest ago first. */
	private final List<Chat> heard = new ArrayList<>();
	private final Random random;

	CrabChats(Random random)
	{
		this.random = random;
		try (InputStream in = CrabChats.class.getResourceAsStream("crab-chats.txt");
			BufferedReader reader = new BufferedReader(new InputStreamReader(in, StandardCharsets.UTF_8)))
		{
			for (String text = reader.readLine(); text != null; text = reader.readLine())
			{
				String[] parts = text.split("\\|");
				String[] range = parts[1].split("-");
				Chat chat = new Chat(parts[0], Integer.parseInt(range[0]), range.length < 2 ? Integer.MAX_VALUE : Integer.parseInt(range[1]));
				for (int i = 2; i < parts.length; i++)
				{
					chat.lines.add(new Line(parts[i].startsWith("C:"), parts[i].substring(2)));
				}
				chats.add(chat);
			}
		}
		catch (IOException e)
		{
			throw new IllegalStateException("Could not read crab-chats.txt", e);
		}
	}

	/** A talk with this crab that fits your crab count: a new one if there is any, or else the one from longest ago. */
	List<Line> pick(String who, int kills)
	{
		List<Chat> fitting = new ArrayList<>();
		for (Chat chat : chats)
		{
			if (kills >= chat.from && kills <= chat.to && fits(chat, who))
			{
				fitting.add(chat);
			}
		}
		List<Chat> fresh = new ArrayList<>(fitting);
		fresh.removeAll(heard);
		Chat chat;
		if (fresh.isEmpty())
		{
			List<Chat> old = new ArrayList<>(heard);
			old.retainAll(fitting);
			chat = old.get(0);
		}
		else
		{
			chat = fresh.get(random.nextInt(fresh.size()));
		}
		heard.remove(chat);
		heard.add(chat);
		return chat.lines;
	}

	private static boolean fits(Chat chat, String who)
	{
		return chat.who.equals(who) || chat.who.equals(ANY) && !who.equals(BIG) && !who.equals(THANKS) && !who.equals(HI);
	}

	List<Chat> all()
	{
		return chats;
	}
}
