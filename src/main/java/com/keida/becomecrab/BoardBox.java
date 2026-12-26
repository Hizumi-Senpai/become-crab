package com.keida.becomecrab;

import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.util.List;
import javax.inject.Inject;
import net.runelite.client.ui.overlay.OverlayPanel;
import net.runelite.client.ui.overlay.OverlayPosition;
import net.runelite.client.ui.overlay.components.LineComponent;
import net.runelite.client.ui.overlay.components.TitleComponent;

/** The live board on screen, while you are on it. */
class BoardBox extends OverlayPanel
{
	private static final int ROWS = 10;
	private static final Color GOLD = new Color(255, 200, 80);

	private final BecomeCrabPlugin plugin;
	private final BecomeCrabConfig config;

	@Inject
	BoardBox(BecomeCrabPlugin plugin, BecomeCrabConfig config)
	{
		super(plugin);
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.TOP_LEFT);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		List<Crabmate> ranking = plugin.ranking();
		if (!config.showBoard() || ranking.isEmpty())
		{
			return null;
		}
		panelComponent.getChildren().add(TitleComponent.builder().text("Crab board").color(GOLD).build());
		for (int place = 1; place <= ranking.size(); place++)
		{
			Crabmate mate = ranking.get(place - 1);
			boolean me = mate.id == 0;
			if (place <= ROWS || me)
			{
				Color color = me ? GOLD : Color.WHITE;
				panelComponent.getChildren().add(LineComponent.builder().left(place + ". " + mate.name).leftColor(color)
					.right(String.format("%.1f", mate.dps)).rightColor(color).build());
			}
		}
		return super.render(graphics);
	}
}
