package com.keida.becomecrab;

import java.awt.*;
import javax.inject.Inject;
import net.runelite.api.GameObject;
import net.runelite.api.NPC;
import net.runelite.client.ui.overlay.*;

/** After the crab leaves: its shell in gold, the tunnels in blue. */
class WayOutOverlay extends Overlay
{
	private static final Color SHELL = new Color(255, 200, 80);
	private static final Color TUNNEL = new Color(90, 200, 255);

	private final BecomeCrabPlugin plugin;
	private final BecomeCrabConfig config;

	@Inject
	WayOutOverlay(BecomeCrabPlugin plugin, BecomeCrabConfig config)
	{
		super(plugin);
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
		NPC shell = plugin.shell();
		if (shell != null)
		{
			mark(graphics, shell.getConvexHull(), SHELL);
		}
		for (GameObject tunnel : plugin.tunnels())
		{
			mark(graphics, tunnel.getConvexHull(), TUNNEL);
		}
		return null;
	}

	private static void mark(Graphics2D graphics, Shape shape, Color color)
	{
		if (shape != null)
		{
			OverlayUtil.renderPolygon(graphics, shape, color);
		}
	}
}
