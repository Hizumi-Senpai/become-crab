package com.keida.becomecrab;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

/** The box on screen during a fight. */
class FightBox extends OverlayPanel
{
	private static final Color SOON = new Color(255, 120, 90);
	private static final Color GOLD = new Color(255, 200, 80);

	private final BecomeCrabPlugin plugin;
	private final BecomeCrabConfig config;

	@Inject
	FightBox(BecomeCrabPlugin plugin, BecomeCrabConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		CrabFight fight = plugin.fight();
		if (!config.showBox() || fight == null || !plugin.crabHere())
		{
			return null;
		}
		CrabForm trying = config.tryOn().look();
		panelComponent.getChildren().add(TitleComponent.builder()
			.text(trying == null ? "Become Crab" : "Trying: " + trying.title).color(GOLD).build());
		int seconds = plugin.clock().secondsLeft();
		line("Burrows in", seconds < 0 ? "?" : (plugin.clock().exact() ? "" : "~") + time(seconds),
			seconds >= 0 && seconds <= config.burrowSeconds() ? SOON : Color.WHITE);
		if (fight.started())
		{
			line("Your damage", String.format("%,d", fight.damage()), Color.WHITE);
			line("XP", String.format("%,d", fight.xp()), Color.WHITE);
			line("Of this crab", percent(fight.share()), Color.WHITE);
			line("DPS", String.format("%.1f", fight.dps(plugin.tick())), Color.WHITE);
			line("Biggest hit", String.valueOf(fight.biggestHit()), Color.WHITE);
			line("Hits landed", percent(fight.accuracy()), Color.WHITE);
		}
		line("Players", String.valueOf(plugin.attackers()), Color.WHITE);
		int kills = plugin.records().kills;
		CrabForm next = CrabForm.next(kills);
		line("Crabs", String.format("%,d", kills) + (next == null ? "" : String.format(" / %,d", next.kills)), GOLD);
		return super.render(graphics);
	}

	private void line(String left, String right, Color color)
	{
		panelComponent.getChildren().add(LineComponent.builder().left(left).right(right).rightColor(color).build());
	}

	static String time(int seconds)
	{
		return String.format("%d:%02d", seconds / 60, seconds % 60);
	}

	static String percent(double part)
	{
		return String.format("%.1f%%", part * 100);
	}
}
