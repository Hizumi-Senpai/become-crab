package com.keida.becomecrab;

import java.awt.Color;
import net.runelite.client.config.*;

@ConfigGroup(BecomeCrabConfig.GROUP)
public interface BecomeCrabConfig extends Config
{
	String GROUP = "becomecrab";

	enum Where
	{
		EVERYWHERE("Everywhere"), AT_THE_CRAB("Only at the crab");

		private final String text;

		Where(String text)
		{
			this.text = text;
		}

		@Override
		public String toString()
		{
			return text;
		}
	}

	enum TryOn
	{
		OFF(null), PINCH(CrabForm.PINCH), BABY_CRAB(CrabForm.BABY_CRAB), CLAW(CrabForm.CLAW), HELMET(CrabForm.HELMET), BLUE_CRAB(CrabForm.BLUE_CRAB),
		RAINBOW_CRAB(CrabForm.RAINBOW_CRAB), FULL_CRAB(CrabForm.FULL_CRAB), GEMSTONE_CRAB(CrabForm.GEMSTONE_CRAB);

		final CrabForm form;

		TryOn(CrabForm form)
		{
			this.form = form;
		}

		/** The form to show instead of your own, or null. The first crab show is only played once. */
		CrabForm look()
		{
			return this == PINCH ? null : form;
		}

		@Override
		public String toString()
		{
			return this == PINCH ? "First crab show" : form == null ? "Off" : form.title;
		}
	}

	@ConfigSection(name = "Crab form", description = "How you look. Only you can see it.", position = 0)
	String FORM = "form";

	@ConfigSection(name = "Fight box and alerts", description = "The box on screen and the notifications.", position = 1)
	String FIGHT = "fight";

	@ConfigSection(name = "Live board", description = "Compare with others at the crab. Join with the button in the side panel.", position = 2)
	String LIVE = "live";

	@ConfigSection(name = "Fun", description = "Extras.", position = 3)
	String FUN = "fun";

	@ConfigItem(keyName = "showPet", name = "Crab pet", description = "A crab follows you, from 10 crabs.", position = 0, section = FORM)
	default boolean showPet()
	{
		return true;
	}

	@ConfigItem(keyName = "showParts", name = "Claw and helmet", description = "Your claw from 50 crabs and your helmet from 100.", position = 1, section = FORM)
	default boolean showParts()
	{
		return true;
	}

	@ConfigItem(keyName = "showBody", name = "Full crab body", description = "Turn into a crab, from 1,000 crabs.", position = 2, section = FORM)
	default boolean showBody()
	{
		return true;
	}

	@Range(min = 50, max = 300)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "petSize", name = "Crab pet size", description = "Makes crab pets smaller or bigger.", position = 3, section = FORM)
	default int petSize()
	{
		return 100;
	}

	@ConfigItem(keyName = "petColor", name = "Pet color", description = "Other colors belong to secrets. Find a secret to use its color.", position = 4, section = FORM)
	default PetColor petColor()
	{
		return PetColor.NORMAL;
	}

	@Range(min = 15, max = 100)
	@Units(Units.PERCENT)
	@ConfigItem(keyName = "gemstoneSize", name = "Gemstone Crab size", description = "How big you are as the Gemstone Crab. 100% is as big as the real one.", position = 5, section = FORM)
	default int gemstoneSize()
	{
		return 35;
	}

	@ConfigItem(keyName = "sideways", name = "Walk sideways", description = "The Gemstone Crab walks like a real crab. Turn off to walk forwards.", position = 6, section = FORM)
	default boolean sideways()
	{
		return true;
	}

	@ConfigItem(keyName = "where", name = "Show my form", description = "Where you look like a crab.", position = 7, section = FORM)
	default Where where()
	{
		return Where.EVERYWHERE;
	}

	@ConfigItem(keyName = "tryOn", name = "Try a form", description = "See a form before you unlock it. First crab show plays what happens after your first crab. Your crab count does not change.", position = 8, section = FORM)
	default TryOn tryOn()
	{
		return TryOn.OFF;
	}

	@ConfigItem(keyName = "showBox", name = "Fight box", description = "Time left, your damage and your share of the crab.", position = 0, section = FIGHT)
	default boolean showBox()
	{
		return true;
	}

	@ConfigItem(keyName = "burrowSoon", name = "Burrow warning", description = "Notifies you before the crab leaves.", position = 1, section = FIGHT)
	default Notification burrowSoon()
	{
		return Notification.ON;
	}

	@Range(min = 5, max = 300)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = "burrowSeconds", name = "Warn before", description = "How long before the crab leaves.", position = 2, section = FIGHT)
	default int burrowSeconds()
	{
		return 20;
	}

	@ConfigItem(keyName = "burrowed", name = "Burrowed", description = "Notifies you when the crab has left.", position = 3, section = FIGHT)
	default Notification burrowed()
	{
		return Notification.ON;
	}

	@ConfigItem(keyName = "showWay", name = "Mark cave and shell", description = "Draws a box on the cave to the next spot, and on the crab's shell after it leaves.", position = 4, section = FIGHT)
	default boolean showWay()
	{
		return true;
	}

	@Range(max = 600)
	@Units(Units.SECONDS)
	@ConfigItem(keyName = "caveSeconds", name = "Mark cave before", description = "How long before the crab leaves the cave gets its box.", position = 5, section = FIGHT)
	default int caveSeconds()
	{
		return 30;
	}

	@ConfigItem(keyName = "caveTimer", name = "Timer on the cave", description = "Shows the time left on the cave.", position = 6, section = FIGHT)
	default boolean caveTimer()
	{
		return true;
	}

	@Alpha
	@ConfigItem(keyName = "caveColor", name = "Cave color", description = "The color of the box on the cave.", position = 7, section = FIGHT)
	default Color caveColor()
	{
		return new Color(90, 200, 255);
	}

	@ConfigItem(keyName = "summary", name = "Crab summary", description = "A chat line with your damage after each crab.", position = 8, section = FIGHT)
	default boolean summary()
	{
		return true;
	}

	@ConfigItem(keyName = "showBoard", name = "Board on screen", description = "Shows the live board on screen while you are on it.", position = 0, section = LIVE)
	default boolean showBoard()
	{
		return true;
	}

	@ConfigItem(keyName = "showOthers", name = "See other crabs", description = "Shows the crab forms of others on the board.", position = 1, section = LIVE)
	default boolean showOthers()
	{
		return true;
	}

	@ConfigItem(keyName = "trashTalk", name = "Trash talk", description = "The crab has opinions about your damage.", position = 0, section = FUN)
	default boolean trashTalk()
	{
		return true;
	}

	@ConfigItem(keyName = "talkInChat", name = "Trash talk in chat", description = "Also puts what the crab says in your chat box. Only you see it.", position = 1, section = FUN)
	default boolean talkInChat()
	{
		return true;
	}

	@ConfigItem(keyName = "chants", name = "Players talk back", description = "You chat with the crab. You and the others on the live board summon the crab with your arms up when it rises, and Gemstone Crabs answer their father. Only on your screen, nothing is really said.", position = 2, section = FUN)
	default boolean chants()
	{
		return true;
	}

	@ConfigItem(keyName = "otherCrabs", name = "Other crabs talk", description = "Crabs elsewhere in the world, like Rock Crabs and Sand Crabs, sometimes talk to you about the big one. Only on your screen, and only while you talk back.", position = 3, section = FUN)
	default boolean otherCrabs()
	{
		return true;
	}

	@ConfigItem(keyName = "everyoneSummons", name = "Everyone summons", description = "Players without this plugin raise their arms for the crab too. Only on your screen. Turn it on next to the crab to see it right away.", position = 4, section = FUN)
	default boolean everyoneSummons()
	{
		return true;
	}

	@ConfigItem(keyName = "dance", name = "Victory dance", description = "You do the crab dance when you reach a new form, and every 100 crabs. Only on your screen.", position = 5, section = FUN)
	default boolean dance()
	{
		return true;
	}

	@ConfigItem(keyName = "importKills", name = "Bring over old counts", description = "Uses your crabs, XP, top 3 finishes and gems from the Gemstone Crab and Gemstone Crab KC plugins when those are higher. Also works after you remove them.", position = 6, section = FUN)
	default boolean importKills()
	{
		return true;
	}
}
