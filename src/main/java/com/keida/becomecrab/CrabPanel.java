package com.keida.becomecrab;

import java.awt.*;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/** The side panel: your crab count, the forms and your best crabs. */
class CrabPanel extends PluginPanel
{
	private static final Color GOLD = new Color(255, 200, 80);
	private static final Color DONE = new Color(110, 210, 120);
	private static final Color SOFT = new Color(165, 165, 165);
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM", Locale.ENGLISH);

	/** A copy of the records, safe to read outside the client thread. */
	static final class View
	{
		final int kills;
		final int topFinishes;
		final int biggestHit;
		final List<CrabRun> board;

		View(CrabRecords records)
		{
			kills = records.kills;
			topFinishes = records.topFinishes;
			biggestHit = records.biggestHit;
			board = new ArrayList<>(records.board());
		}
	}

	CrabPanel()
	{
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBorder(new EmptyBorder(10, 10, 10, 10));
		show(new View(new CrabRecords()));
	}

	void show(View view)
	{
		removeAll();
		add(text("Become Crab", GOLD, true));
		add(Box.createVerticalStrut(8));
		add(count(view));
		add(Box.createVerticalStrut(12));
		add(text("Crab forms", GOLD, true));
		add(Box.createVerticalStrut(4));
		for (CrabForm form : CrabForm.values())
		{
			boolean done = form.unlockedAt(view.kills);
			JPanel row = row(form.title, String.format("%,d", form.kills), done ? DONE : SOFT);
			row.setToolTipText(done ? form.story : String.format("%,d more crabs", form.kills - view.kills));
			add(row);
		}
		add(Box.createVerticalStrut(12));
		add(text("Your records", GOLD, true));
		add(Box.createVerticalStrut(4));
		add(row("Biggest hit", String.format("%,d", view.biggestHit), Color.WHITE));
		add(row("Top 3 finishes", String.format("%,d", view.topFinishes), Color.WHITE));
		add(Box.createVerticalStrut(12));
		add(text("Best crabs by DPS", GOLD, true));
		add(Box.createVerticalStrut(4));
		if (view.board.isEmpty())
		{
			add(text("<html><div style='width:145px'>Fight a crab for over 5 minutes, until it burrows, to get on the board.</div></html>", SOFT, false));
		}
		int place = 1;
		for (CrabRun run : view.board)
		{
			JPanel row = row(place + ".  " + String.format("%.1f", run.dps) + " DPS", FightBox.percent(run.share) + "  " + DAY.format(run.day),
				place == 1 ? GOLD : Color.WHITE);
			row.setToolTipText(String.format("%,d damage", run.damage));
			add(row);
			place++;
		}
		revalidate();
		repaint();
	}

	private static JPanel count(View view)
	{
		CrabForm next = CrabForm.next(view.kills);
		JPanel card = new JPanel(new BorderLayout(0, 6));
		card.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		card.setBorder(new EmptyBorder(8, 8, 8, 8));
		card.setAlignmentX(LEFT_ALIGNMENT);
		card.add(text(String.format("%,d", view.kills) + (view.kills == 1 ? " crab" : " crabs"), Color.WHITE, true), BorderLayout.NORTH);
		JProgressBar bar = new JProgressBar(0, next == null ? 1 : next.kills);
		bar.setValue(next == null ? 1 : view.kills);
		bar.setForeground(GOLD);
		bar.setBackground(ColorScheme.DARK_GRAY_COLOR);
		bar.setBorderPainted(false);
		bar.setPreferredSize(new Dimension(0, 8));
		card.add(bar, BorderLayout.CENTER);
		card.add(text(next == null ? "You are the crab." : String.format("%,d more to %s", next.kills - view.kills, next.title), SOFT, false),
			BorderLayout.SOUTH);
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
		return card;
	}

	private static JLabel text(String text, Color color, boolean bold)
	{
		JLabel label = new JLabel(text);
		label.setForeground(color);
		label.setFont(bold ? FontManager.getRunescapeBoldFont() : FontManager.getRunescapeSmallFont());
		label.setAlignmentX(LEFT_ALIGNMENT);
		return label;
	}

	private static JPanel row(String left, String right, Color color)
	{
		JPanel row = new JPanel(new BorderLayout());
		row.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		row.setBorder(new EmptyBorder(4, 8, 4, 8));
		row.add(text(left, color, false), BorderLayout.WEST);
		row.add(text(right, color, false), BorderLayout.EAST);
		row.setAlignmentX(LEFT_ALIGNMENT);
		row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
		return row;
	}
}
