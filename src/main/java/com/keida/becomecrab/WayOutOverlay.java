package com.keida.becomecrab;

import java.awt.*;
import javax.inject.Inject;
import net.runelite.api.Client;
import net.runelite.api.GameObject;
import net.runelite.api.NPC;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.overlay.*;

/** Boxes on the cave and the crab's shell, with the time left on them. */
class WayOutOverlay extends Overlay
{
	private static final Color SHELL = new Color(255, 200, 80);

	private final Client client;
	private final BecomeCrabPlugin plugin;
	private final BecomeCrabConfig config;

	@Inject
	WayOutOverlay(Client client, BecomeCrabPlugin plugin, BecomeCrabConfig config)
	{
		super(plugin);
		this.client = client;
		this.plugin = plugin;
		this.config = config;
		setPosition(OverlayPosition.DYNAMIC);
		setLayer(OverlayLayer.ABOVE_SCENE);
	}

	@Override
	public Dimension render(Graphics2D graphics)
	{
		if (!config.showWay())
		{
			return null;
		}
		net.runelite.api.Point mouse = client.getMouseCanvasPosition();
		graphics.setFont(FontManager.getRunescapeBoldFont());
		NPC shell = plugin.shell();
		if (shell != null)
		{
			mark(graphics, mouse, shell.getConvexHull(), SHELL, "Shell " + FightBox.time(plugin.shellSeconds()));
		}
		for (GameObject cave : plugin.caves())
		{
			Shape shape = cave.getClickbox();
			mark(graphics, mouse, shape == null ? cave.getConvexHull() : shape, config.caveColor(), config.caveTimer() ? plugin.caveText() : null);
		}
		return null;
	}

	private static void mark(Graphics2D graphics, net.runelite.api.Point mouse, Shape shape, Color color, String text)
	{
		if (shape == null)
		{
			return;
		}
		boolean hovered = mouse != null && shape.contains(mouse.getX(), mouse.getY());
		graphics.setColor(hovered ? color.darker() : color);
		graphics.draw(shape);
		graphics.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(), color.getAlpha() / 5));
		graphics.fill(shape);
		if (text != null)
		{
			Rectangle box = shape.getBounds();
			int x = box.x + (box.width - graphics.getFontMetrics().stringWidth(text)) / 2;
			int y = box.y + box.height / 2;
			graphics.setColor(Color.BLACK);
			graphics.drawString(text, x + 1, y + 1);
			graphics.setColor(Color.WHITE);
			graphics.drawString(text, x, y);
		}
	}
}
