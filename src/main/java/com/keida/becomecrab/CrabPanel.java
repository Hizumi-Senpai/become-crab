package com.keida.becomecrab;

import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.List;
import java.util.function.IntFunction;
import javax.swing.*;
import javax.swing.border.EmptyBorder;
import net.runelite.client.game.ItemManager;
import net.runelite.client.ui.ColorScheme;
import net.runelite.client.ui.FontManager;
import net.runelite.client.ui.PluginPanel;

/** The side panel: your crab count, the forms and your best crabs. */
class CrabPanel extends PluginPanel
{
	private static final Color GOLD = new Color(255, 200, 80);
	private static final Color DONE = new Color(110, 210, 120);
	private static final Color SOFT = new Color(165, 165, 165);
	private static final DateTimeFormatter DAY = DateTimeFormatter.ofPattern("d MMM yyyy", Locale.ENGLISH);

	/** A copy of the records, safe to read outside the client thread. */
	static final class View
	{
		final int kills;
		final int topFinishes;
		final int biggestHit;
		final int[] styleKills;
		final long xp;
		final int shells;
		final int failedShells;
		final int allGems;
		final int[] gems;
		final Set<CrabSecret> secrets;
		final List<CrabRun> board;
		final Map<Integer, String> names = new HashMap<>();

		/** Item names can only be looked up on the client thread, so do it here. */
		View(CrabRecords records, IntFunction<String> itemName)
		{
			kills = records.kills;
			topFinishes = records.topFinishes;
			biggestHit = records.biggestHit;
			styleKills = records.styleKills.clone();
			xp = records.xp;
			shells = records.shells;
			failedShells = records.failedShells;
			allGems = records.allGems;
			gems = records.gems.clone();
			secrets = records.secrets.isEmpty() ? EnumSet.noneOf(CrabSecret.class) : EnumSet.copyOf(records.secrets);
			board = new ArrayList<>(records.board());
			for (CrabRun run : board)
			{
				for (int id : run.gear)
				{
					names.computeIfAbsent(id, itemName::apply);
				}
			}
		}
	}

	/** A copy of the live board. */
	static final class LiveView
	{
		final boolean atTheCrab;
		final boolean joined;
		final int world;
		final List<Crabmate> ranking;
		final Map<Integer, String> names = new HashMap<>();

		LiveView(boolean atTheCrab, boolean joined, int world, List<Crabmate> ranking, IntFunction<String> itemName)
		{
			this.atTheCrab = atTheCrab;
			this.joined = joined;
			this.world = world;
			this.ranking = ranking;
			for (Crabmate mate : ranking)
			{
				for (int id : mate.gear)
				{
					names.computeIfAbsent(id, itemName::apply);
				}
			}
		}
	}

	private final JPanel live = column();
	private final JPanel mine = column();
	private final Runnable join;
	private final Runnable leave;
	/** The player whose gear is open on the live board, or null. */
	private Long openMate;
	private final ItemManager items;
	/** The form whose story is open, or null. */
	private CrabForm openForm;
	/** The board row that is open, by place, or 0. */
	private int open;

	CrabPanel(ItemManager items, Runnable join, Runnable leave)
	{
		this.items = items;
		this.join = join;
		this.leave = leave;
		setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
		setBorder(new EmptyBorder(10, 10, 10, 10));
		add(text("Become Crab", GOLD, true));
		add(Box.createVerticalStrut(8));
		add(live);
		add(Box.createVerticalStrut(12));
		add(mine);
		showLive(new LiveView(false, false, 0, Collections.emptyList(), id -> ""));
		show(new View(new CrabRecords(), id -> ""));
	}

	private static JPanel column()
	{
		JPanel column = new JPanel();
		column.setLayout(new BoxLayout(column, BoxLayout.Y_AXIS));
		column.setAlignmentX(LEFT_ALIGNMENT);
		column.setBackground(ColorScheme.DARK_GRAY_COLOR);
		return column;
	}

	/** Asks once, the first time, before anything is shared. */
	boolean confirmJoin()
	{
		String message = "<html><div style='width:320px'><b>Join the live crab board?</b><br><br>"
			+ "Others on the board will see your name, crab count, crab form, combat style and level, the gear you wear, and your damage.<br><br>"
			+ "It works through a RuneLite party that anyone at this crab can join. Your other plugins may share more with a party, "
			+ "like your health, prayer and place on the map. If you are in a party now, you leave it and return to it afterwards.<br><br>"
			+ "You leave the board when you walk away, hop worlds or log out.</div></html>";
		return JOptionPane.showConfirmDialog(this, message, "Become Crab", JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
	}

	void showLive(LiveView view)
	{
		live.removeAll();
		live.add(text("Live crab board", GOLD, true));
		live.add(Box.createVerticalStrut(4));
		if (view.joined)
		{
			int others = view.ranking.size() - 1;
			live.add(text("World " + view.world + (others < 1 ? ", nobody else yet" : others == 1 ? ", you and 1 other" : ", you and " + others + " others"), SOFT, false));
			live.add(Box.createVerticalStrut(4));
			for (int place = 1; place <= view.ranking.size(); place++)
			{
				addMate(view, place);
			}
		}
		else
		{
			live.add(text(wide(view.atTheCrab ? "See everyone's DPS, level and gear. They will see yours too."
				: "Go to the Gemstone Crab to join. You can compare DPS and gear with others there."), SOFT, false));
		}
		live.add(Box.createVerticalStrut(6));
		JButton button = new JButton(view.joined ? "Leave crab board" : "Join crab board");
		button.setFont(FontManager.getRunescapeBoldFont());
		button.setFocusPainted(false);
		button.setEnabled(view.joined || view.atTheCrab);
		button.addActionListener(event -> (view.joined ? leave : join).run());
		button.setAlignmentX(LEFT_ALIGNMENT);
		button.setMaximumSize(new Dimension(Integer.MAX_VALUE, button.getPreferredSize().height));
		live.add(button);
		live.revalidate();
		live.repaint();
	}

	private void addMate(LiveView view, int place)
	{
		Crabmate mate = view.ranking.get(place - 1);
		JPanel row = row(place + ".  " + mate.name, String.format("%.1f DPS", mate.dps), mate.id == 0 ? GOLD : Color.WHITE);
		onClick(row, "Click to see the gear", () ->
		{
			openMate = openMate != null && openMate == mate.id ? null : mate.id;
			showLive(view);
		});
		live.add(row);
		if (openMate == null || openMate != mate.id)
		{
			return;
		}
		live.add(row(mate.style.title + " level", String.valueOf(mate.level), SOFT));
		live.add(row("Damage", String.format("%,d", mate.damage) + " (" + FightBox.percent(mate.share) + ")", SOFT));
		live.add(row("Biggest hit", String.valueOf(mate.biggestHit), SOFT));
		live.add(row("Crabs", String.format("%,d", mate.kills), SOFT));
		live.add(gear(mate.gear, view.names));
	}

	private static void onClick(JPanel row, String hint, Runnable action)
	{
		row.setToolTipText(hint);
		row.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
		row.addMouseListener(new MouseAdapter()
		{
			@Override
			public void mousePressed(MouseEvent event)
			{
				action.run();
			}
		});
	}

	private static String wide(String text)
	{
		return "<html><div style='width:145px'>" + text + "</div></html>";
	}

	void show(View view)
	{
		mine.removeAll();
		mine.add(count(view));
		mine.add(Box.createVerticalStrut(12));
		mine.add(text("Crab forms and their story", GOLD, true));
		mine.add(Box.createVerticalStrut(4));
		for (CrabForm form : CrabForm.values())
		{
			boolean done = form.unlockedAt(view.kills);
			JPanel row = row(form.title, String.format("%,d", form.kills), done ? DONE : SOFT);
			mine.add(row);
			if (!done)
			{
				row.setToolTipText(String.format("%,d more crabs", form.kills - view.kills));
				continue;
			}
			onClick(row, "Click to read the story", () ->
			{
				openForm = openForm == form ? null : form;
				show(view);
			});
			if (openForm == form)
			{
				mine.add(story(form));
			}
		}
		mine.add(Box.createVerticalStrut(12));
		mine.add(text("Your records", GOLD, true));
		mine.add(Box.createVerticalStrut(4));
		mine.add(row("XP from crabs", String.format("%,d", view.xp), Color.WHITE));
		mine.add(row("Biggest hit", String.format("%,d", view.biggestHit), Color.WHITE));
		mine.add(row("Top 3 finishes", String.format("%,d", view.topFinishes), Color.WHITE));
		for (CrabStyle style : CrabStyle.values())
		{
			if (view.styleKills[style.ordinal()] > 0)
			{
				mine.add(row(style.title + " crabs", String.format("%,d", view.styleKills[style.ordinal()]), Color.WHITE));
			}
		}
		addGems(view);
		if (view.kills > 0)
		{
			addSecrets(view);
		}
		mine.add(Box.createVerticalStrut(12));
		mine.add(text("Best crabs by DPS", GOLD, true));
		mine.add(Box.createVerticalStrut(4));
		if (view.board.isEmpty())
		{
			mine.add(text(wide("Fight a crab for over 5 minutes, until it burrows, to get on this list."), SOFT, false));
		}
		for (int place = 1; place <= view.board.size(); place++)
		{
			addRun(view, place);
		}
		mine.revalidate();
		mine.repaint();
	}

	private static JPanel story(CrabForm form)
	{
		JPanel card = new JPanel(new BorderLayout());
		card.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		card.setBorder(new EmptyBorder(2, 8, 8, 8));
		card.setAlignmentX(LEFT_ALIGNMENT);
		card.add(text(wide(form.story + "<br><br>" + form.lore), SOFT, false));
		card.setMaximumSize(new Dimension(Integer.MAX_VALUE, card.getPreferredSize().height));
		return card;
	}

	private void addSecrets(View view)
	{
		mine.add(Box.createVerticalStrut(12));
		mine.add(text("Secrets", GOLD, true));
		mine.add(Box.createVerticalStrut(4));
		for (CrabSecret secret : CrabSecret.values())
		{
			boolean known = view.secrets.contains(secret);
			mine.add(known ? row(secret.title, secret.color.title, DONE) : row(wide(secret.hint), "", SOFT));
		}
	}

	private void addGems(View view)
	{
		int tries = view.shells + view.failedShells;
		if (tries + view.allGems == 0)
		{
			return;
		}
		mine.add(Box.createVerticalStrut(12));
		mine.add(text("Shells and gems", GOLD, true));
		mine.add(Box.createVerticalStrut(4));
		mine.add(row("Shells mined", String.format(view.failedShells == 0 ? "%,d" : "%,d of %,d", view.shells, tries), Color.WHITE));
		mine.add(row("Gems", String.format("%,d", view.allGems), Color.WHITE));
		for (CrabGem gem : CrabGem.values())
		{
			int count = view.gems[gem.ordinal()];
			if (count > 0)
			{
				mine.add(row(gem.title, String.format("%,d", count) + " (" + FightBox.percent((double) count / Math.max(count, view.allGems)) + ")", SOFT));
			}
		}
	}

	private void addRun(View view, int place)
	{
		CrabRun run = view.board.get(place - 1);
		JPanel row = row(place + ".  " + String.format("%.1f", run.dps) + " DPS", run.style.title + " " + run.level, place == 1 ? GOLD : Color.WHITE);
		onClick(row, "Click to see the gear", () ->
		{
			open = open == place ? 0 : place;
			show(view);
		});
		mine.add(row);
		if (open != place)
		{
			return;
		}
		mine.add(row("Damage", String.format("%,d", run.damage) + " (" + FightBox.percent(run.share) + ")", SOFT));
		mine.add(row("Biggest hit", String.valueOf(run.biggestHit), SOFT));
		mine.add(row("Day", DAY.format(run.day), SOFT));
		mine.add(gear(run.gear, view.names));
	}

	private JPanel gear(int[] ids, Map<Integer, String> names)
	{
		JPanel gear = new JPanel(new GridLayout(0, 5));
		gear.setBackground(ColorScheme.DARKER_GRAY_COLOR);
		gear.setBorder(new EmptyBorder(4, 8, 8, 8));
		gear.setAlignmentX(LEFT_ALIGNMENT);
		for (int id : ids)
		{
			JLabel item = new JLabel();
			item.setPreferredSize(new Dimension(36, 34));
			item.setToolTipText(names.get(id));
			items.getImage(id).addTo(item);
			gear.add(item);
		}
		gear.setMaximumSize(new Dimension(Integer.MAX_VALUE, gear.getPreferredSize().height));
		return gear;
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
