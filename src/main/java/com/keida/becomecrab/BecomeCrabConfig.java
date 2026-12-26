package com.keida.becomecrab;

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
		OFF(null), BABY_CRAB(CrabForm.BABY_CRAB), CLAW(CrabForm.CLAW), HELMET(CrabForm.HELMET), BLUE_CRAB(CrabForm.BLUE_CRAB),
		RAINBOW_CRAB(CrabForm.RAINBOW_CRAB), FULL_CRAB(CrabForm.FULL_CRAB), GEMSTONE_CRAB(CrabForm.GEMSTONE_CRAB);

		final CrabForm form;

		TryOn(CrabForm form)
		{
			this.form = form;
		}

		@Override
		public String toString()
		{
			return form == null ? "Off" : form.title;
		}
	}

	@ConfigSection(name = "Crab form", description = "How you look. Only you can see it.", position = 0)
	String FORM = "form";

	@ConfigSection(name = "Fight box and alerts", description = "The box on screen and the notifications.", position = 1)
	String FIGHT = "fight";

	@ConfigSection(name = "Fun", description = "Extras.", position = 2)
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

	@ConfigItem(keyName = "where", name = "Show my form", description = "Where you look like a crab.", position = 3, section = FORM)
	default Where where()
	{
		return Where.EVERYWHERE;
	}

	@ConfigItem(keyName = "tryOn", name = "Try a form", description = "See a form before you unlock it. Your crab count does not change.", position = 4, section = FORM)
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

	@ConfigItem(keyName = "showWay", name = "Mark shell and tunnel", description = "After the crab leaves, marks its shell and the tunnel to the next spot.", position = 4, section = FIGHT)
	default boolean showWay()
	{
		return true;
	}

	@ConfigItem(keyName = "summary", name = "Crab summary", description = "A chat line with your damage after each crab.", position = 5, section = FIGHT)
	default boolean summary()
	{
		return true;
	}

	@ConfigItem(keyName = "trashTalk", name = "Trash talk", description = "The crab has opinions about your damage.", position = 0, section = FUN)
	default boolean trashTalk()
	{
		return true;
	}

	@ConfigItem(keyName = "importKills", name = "Use Gemstone Crab count", description = "If the Gemstone Crab plugin counted more crabs than this one, use its number.", position = 1, section = FUN)
	default boolean importKills()
	{
		return true;
	}
}
