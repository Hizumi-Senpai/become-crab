package com.keida.becomecrab;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
import java.awt.Insets;
import java.awt.Rectangle;
import java.awt.RenderingHints;
import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.Queue;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;
import java.util.stream.Collectors;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import javax.inject.Inject;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Actor;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.api.Perspective;
import net.runelite.api.Player;
import net.runelite.api.Point;
import net.runelite.api.events.GameTick;
import net.runelite.client.callback.ClientThread;
import net.runelite.client.eventbus.Subscribe;
import net.runelite.client.plugins.Plugin;
import net.runelite.client.plugins.PluginDescriptor;
import net.runelite.client.plugins.PluginManager;
import net.runelite.client.ui.ClientToolbar;
import net.runelite.client.ui.DrawManager;
import net.runelite.client.ui.NavigationButton;
import net.runelite.client.ui.PluginPanel;
import net.runelite.client.ui.overlay.Overlay;
import net.runelite.client.ui.overlay.OverlayLayer;
import net.runelite.client.ui.overlay.OverlayManager;
import net.runelite.client.ui.overlay.OverlayPosition;

/**
 * A shot list for the home page. It watches what happens, films each moment on
 * the list by itself and ticks it off. It only films, it never plays. It only
 * exists in the test client: it lives in the test sources, so it is never part
 * of Become Crab.
 */
@PluginDescriptor(name = "Crab Clips (test only)", description = "A shot list that films Become Crab for the home page by itself.")
public class ClipRecorderPlugin extends Plugin
{
	private static final int WIDTH = 800;
	private static final int HEIGHT = 450;
	private static final int FPS = 15;
	private static final float QUALITY = 0.85f;
	/** More pictures than this waiting means the computer can not keep up, so some are skipped. */
	private static final int MOST_WAITING = 10;
	/** How much more the frame looks at him than at you. */
	private static final double HIS_PART = 0.65;
	private static final double LOST = 0.12;
	private static final int LEAD_IN = 1_000;
	/** This much from before a moment is always kept, so the start is never missed. */
	private static final int BEFORE = 3;
	private static final long SECOND = 1_000_000_000L;

	@Inject
	private Client client;
	@Inject
	private ClientThread clientThread;
	@Inject
	private DrawManager drawManager;
	@Inject
	private ClientToolbar toolbar;
	@Inject
	private OverlayManager overlays;
	@Inject
	private PluginManager plugins;

	private final Runnable everyFrame = this::onFrame;
	private final AtomicInteger waiting = new AtomicInteger();
	private ExecutorService worker;
	private NavigationButton button;
	private JLabel status;
	private JSlider size;
	private JCheckBox showFrame;
	private JCheckBox auto;
	private JPanel list;
	private final List<Shot> shots = new ArrayList<>();
	private final Overlay frame = new Overlay()
	{
		@Override
		public Dimension render(Graphics2D graphics)
		{
			if (showFrame.isSelected() && filming == null)
			{
				aim();
				Rectangle box = box(client.getCanvasWidth(), client.getCanvasHeight());
				graphics.setColor(Color.RED);
				graphics.draw(box);
				graphics.drawString("This is what gets filmed", box.x + 6, box.y + 16);
			}
			return null;
		}
	};

	/** One thing on the list. */
	private static final class Shot
	{
		final String file;
		final String title;
		final String tip;
		final int seconds;
		/** How many of it we want. */
		final int wanted;
		/** True while it happens. Asked once per game tick. */
		final BooleanSupplier happens;
		/** Starts it right away, or null if only playing can. */
		final Runnable start;
		boolean happened = true;
		int have;

		Shot(String file, String title, String tip, int seconds, int wanted, BooleanSupplier happens, Runnable start)
		{
			this.file = file;
			this.title = title;
			this.tip = tip;
			this.seconds = seconds;
			this.wanted = wanted;
			this.happens = happens;
			this.start = start;
		}

		boolean done()
		{
			return have >= wanted;
		}
	}

	private static final class Picture
	{
		final long time;
		final byte[] jpeg;

		Picture(long time, byte[] jpeg)
		{
			this.time = time;
			this.jpeg = jpeg;
		}
	}

	/** The shot being filmed, or null. */
	private volatile Shot filming;
	private volatile long from;
	private volatile long end;
	private long nextFrame;
	private String lastLine;
	/** Where the middle of the frame is, as a part of the screen. */
	private volatile double aimX = 0.5;
	private volatile double aimY = 0.5;
	/** Only touched by the worker. */
	private final Deque<Picture> pictures = new ArrayDeque<>();

	@Override
	protected void startUp()
	{
		worker = Executors.newSingleThreadExecutor();
		BufferedImage icon = new BufferedImage(16, 16, BufferedImage.TYPE_INT_ARGB);
		Graphics2D graphics = icon.createGraphics();
		graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
		graphics.setColor(Color.RED);
		graphics.fillOval(2, 2, 12, 12);
		graphics.dispose();
		button = NavigationButton.builder().tooltip("Crab Clips (test only)").priority(9).icon(icon).panel(panel()).build();
		toolbar.addNavigation(button);
		frame.setPosition(OverlayPosition.DYNAMIC);
		frame.setLayer(OverlayLayer.ALWAYS_ON_TOP);
		overlays.add(frame);
		drawManager.registerEveryFrameListener(everyFrame);
	}

	@Override
	protected void shutDown()
	{
		filming = null;
		drawManager.unregisterEveryFrameListener(everyFrame);
		overlays.remove(frame);
		toolbar.removeNavigation(button);
		worker.shutdown();
	}

	private PluginPanel panel()
	{
		PluginPanel panel = new PluginPanel()
		{
		};
		panel.setLayout(new BorderLayout(0, 10));
		panel.setBorder(new EmptyBorder(10, 10, 10, 10));
		status = new JLabel();
		size = new JSlider(25, 100, 40);
		showFrame = new JCheckBox("Show the frame (pauses)", false);
		auto = new JCheckBox("Film by itself", true);
		list = new JPanel();
		list.setLayout(new BoxLayout(list, BoxLayout.Y_AXIS));
		JPanel options = new JPanel(new GridLayout(0, 1, 0, 4));
		options.add(auto);
		options.add(showFrame);
		options.add(new JLabel("Size of the frame (small = bigger text):"));
		options.add(size);
		JButton free = new JButton("Film 10 seconds of anything");
		free.addActionListener(event -> clientThread.invoke(() -> film(new Shot("free", "Anything", "", 10, 1, () -> false, null), 0)));
		options.add(free);
		JPanel top = new JPanel(new BorderLayout(0, 6));
		top.add(status, BorderLayout.NORTH);
		top.add(options, BorderLayout.CENTER);
		panel.add(top, BorderLayout.NORTH);
		panel.add(list, BorderLayout.CENTER);
		makeList();
		count();
		say("The frame follows the crab by itself. Just play. Each moment gets filmed and ticked off.");
		return panel;
	}

	private void makeList()
	{
		shots.clear();
		// The rarest first. If two things happen at once, the first on the list wins.
		shots.add(new Shot("first-crab", "The first pinch", "Your next crab that counts does this.", 21, 1,
			() -> running((WelcomeShow) get("show")), () ->
			{
				call("say", List.class, Collections.singletonList(CrabTalk.Mood.WELCOME), int.class, 0);
				((WelcomeShow) get("show")).start();
			}));
		shots.add(new Shot("summoning", "The summoning", "Take the cave after a burrow, best with a crowd.", 11, 1,
			() -> (int) get("ritual") > 0, () -> atTheCrab(() -> call("summon"))));
		shots.add(new Shot("my-son", "Is that my son?!", "Be the Gemstone Crab and attack him.", 8, 1, () -> crab().crabHere() && (boolean) get("metSon"), null));
		shots.add(new Shot("last-words", "Burrowing and last words", "Stay until he burrows.", 6, 1, changes(() -> get("burrowTick")), null));
		shots.add(new Shot("cave-timer", "Cave box counting down", "Point the camera at the cave in the last 10 seconds.", 9, 1,
			() -> crab().crabHere() && !crab().caves().isEmpty() && crab().clock().secondsLeft() >= 0 && crab().clock().secondsLeft() <= 10, null));
		shots.add(new Shot("gemstone-walk", "Walking as the Gemstone Crab", "Try a form: Gemstone Crab. Then walk around.", 8, 1,
			() -> look().body == CrabForm.GEMSTONE_CRAB && walking(), null));
		shots.add(new Shot("full-crab", "Fighting as a full crab", "Try a form: Full crab. Then attack him.", 7, 1,
			() -> look().body == CrabForm.FULL_CRAB && fighting(), null));
		shots.add(new Shot("claw-helmet", "Fighting with claw and helmet", "Try a form: Crab helmet. Then attack him.", 7, 1,
			() -> look().claw && look().helmet && fighting(), null));
		shots.add(new Shot("pet", "Rainbow pet following you", "Try a form: Rainbow crab pet. Then walk around.", 8, 1,
			() -> look().pet == CrabForm.RAINBOW_CRAB && look().body == null && walking(), null));
		shots.add(new Shot("other-crab", "Another crab talks", "Visit Rock Crabs or Sand Crabs and wait next to one.", 15, 1,
			() -> talking() && get("talker") != get("crab"), null));
		shots.add(new Shot("talk", "A talk with him", "Happens by itself while you fight.", 15, 2,
			() -> talking() && get("talker") == get("crab"), () -> atTheCrab(() -> call("startChat", NPC.class, get("crab"), String.class, CrabChats.BIG))));
		shots.add(new Shot("voice-line", "Voice lines", "Happens by itself while you fight.", 5, 3, this::newVoiceLine,
			() -> atTheCrab(() -> call("say", List.class, Collections.singletonList(CrabTalk.Mood.CHAT), int.class, 0))));
		shots.add(new Shot("fight-box", "Picture: fight box", "Fight for a minute.", 0, 1, () -> crab().crabHere() && crab().fight() != null && crab().fight().damage() > 500, null));
		shots.add(new Shot("side-panel", "Picture: side panel", "Open the Become Crab panel and click a green form.", 0, 1, this::storyOpen, null));
	}

	private void showList()
	{
		list.removeAll();
		long done = shots.stream().filter(Shot::done).count();
		JLabel title = new JLabel("Shot list: " + done + " of " + shots.size());
		title.setForeground(new Color(255, 200, 80));
		title.setBorder(new EmptyBorder(0, 0, 6, 0));
		title.setAlignmentX(JPanel.LEFT_ALIGNMENT);
		list.add(title);
		for (Shot shot : shots)
		{
			JPanel row = new JPanel(new BorderLayout(4, 0));
			row.setAlignmentX(JPanel.LEFT_ALIGNMENT);
			row.setBorder(new EmptyBorder(3, 0, 5, 0));
			String count = shot.wanted > 1 ? " (" + Math.min(shot.have, shot.wanted) + " of " + shot.wanted + ")" : "";
			JLabel text = new JLabel("<html><div style='width:105px'>" + (shot.done() ? "<font color='#6ed278'>[x] " + shot.title + count + "</font>"
				: "[ ] " + shot.title + count + "<br><font color='#a5a5a5'>" + shot.tip + "</font>") + "</div></html>");
			row.add(text, BorderLayout.CENTER);
			if (shot.done() || shot.start != null)
			{
				JButton button = new JButton(shot.done() ? "Redo" : "Start");
				button.setMargin(new Insets(2, 4, 2, 4));
				button.setFocusPainted(false);
				button.addActionListener(event ->
				{
					if (shot.done())
					{
						redo(shot);
					}
					else
					{
						start(shot);
					}
				});
				JPanel corner = new JPanel(new BorderLayout());
				corner.add(button, BorderLayout.NORTH);
				row.add(corner, BorderLayout.EAST);
			}
			row.setMaximumSize(new Dimension(Integer.MAX_VALUE, row.getPreferredSize().height));
			list.add(row);
		}
		list.revalidate();
		list.repaint();
	}

	/** Starts a scene by hand. The list notices it and films it. */
	private void start(Shot shot)
	{
		if (client.getGameState() != GameState.LOGGED_IN)
		{
			say("Log in first.");
			return;
		}
		auto.setSelected(true);
		showFrame.setSelected(false);
		Timer timer = new Timer(LEAD_IN, done -> clientThread.invoke(shot.start));
		timer.setRepeats(false);
		timer.start();
	}

	private void atTheCrab(Runnable action)
	{
		if (crab().crabHere())
		{
			action.run();
		}
		else
		{
			say("Go to the Gemstone Crab first.");
		}
	}

	private void say(String text)
	{
		SwingUtilities.invokeLater(() -> status.setText("<html><div style='width:150px'>" + text + "</div></html>"));
	}

	// What is on the list already: whatever is in the folder

	private static Path folder()
	{
		return Paths.get("clips").toAbsolutePath();
	}

	private static Path file(Shot shot, int number)
	{
		return folder().resolve(shot.file + "-" + number + (shot.seconds == 0 ? ".png" : ".avi"));
	}

	private static int next(Shot shot)
	{
		int number = 1;
		while (Files.exists(file(shot, number)))
		{
			number++;
		}
		return number;
	}

	private void count()
	{
		SwingUtilities.invokeLater(() ->
		{
			shots.forEach(shot -> shot.have = next(shot) - 1);
			showList();
			if (shots.stream().allMatch(Shot::done))
			{
				say("That is everything! Send me the files in " + folder());
			}
		});
	}

	/** Puts the old ones aside, so the next time it happens it is filmed again. */
	private void redo(Shot shot)
	{
		try
		{
			Path old = Files.createDirectories(folder().resolve("old"));
			for (int number = next(shot) - 1; number > 0; number--)
			{
				Path file = file(shot, number);
				Files.move(file, old.resolve(System.currentTimeMillis() + "-" + file.getFileName()));
			}
		}
		catch (IOException e)
		{
			say("Could not put the old one aside: " + e.getMessage());
		}
		count();
	}

	// Watching

	@Subscribe
	public void onGameTick(GameTick tick)
	{
		if (plugins.getPlugins().stream().noneMatch(BecomeCrabPlugin.class::isInstance) || client.getLocalPlayer() == null)
		{
			return;
		}
		for (Shot shot : shots)
		{
			boolean now = shot.happens.getAsBoolean();
			boolean starts = now && !shot.happened;
			shot.happened = now;
			if (shot.done() || !watching())
			{
				continue;
			}
			if (shot.seconds == 0 && now)
			{
				shot.have++;
				picture(shot);
			}
			else if (starts && (filming == null || shots.indexOf(shot) < shots.indexOf(filming)))
			{
				filming = null;
				film(shot, 1);
			}
		}
	}

	private boolean watching()
	{
		return auto.isSelected() && !showFrame.isSelected();
	}

	private static BooleanSupplier changes(Supplier<Object> value)
	{
		Object[] last = new Object[1];
		return () ->
		{
			Object now = value.get();
			boolean changed = last[0] != null && now != null && !now.equals(last[0]);
			last[0] = now == null ? last[0] == null ? "" : last[0] : now;
			return changed;
		};
	}

	/** He says something new, and it is not part of a talk or the summoning. */
	private boolean newVoiceLine()
	{
		NPC big = (NPC) get("crab");
		String now = big == null ? null : big.getOverheadText();
		boolean changed = now != null && !now.equals(lastLine);
		lastLine = now;
		return changed && !talking() && (int) get("chatTick") <= client.getTickCount() && (int) get("ritual") == 0;
	}

	private boolean talking()
	{
		return !((Queue<?>) get("chat")).isEmpty();
	}

	private static boolean running(WelcomeShow show)
	{
		try
		{
			Field tick = WelcomeShow.class.getDeclaredField("tick");
			tick.setAccessible(true);
			return tick.getInt(show) > 0;
		}
		catch (ReflectiveOperationException e)
		{
			throw new IllegalStateException(e);
		}
	}

	private CrabLook look()
	{
		return (CrabLook) call("look");
	}

	private boolean walking()
	{
		Player me = client.getLocalPlayer();
		return me != null && me.getPoseAnimation() != me.getIdlePoseAnimation();
	}

	private boolean fighting()
	{
		Player me = client.getLocalPlayer();
		return me != null && crab().crabHere() && me.getInteracting() == get("crab") && me.getAnimation() != -1;
	}

	private boolean storyOpen()
	{
		CrabPanel panel = (CrabPanel) get("panel");
		return panel.isShowing() && get(CrabPanel.class, panel, "openForm") != null;
	}

	// Filming

	/** Films a shot, with this many seconds from before. Client thread. */
	private void film(Shot shot, int before)
	{
		if (filming != null)
		{
			return;
		}
		say("Filming: " + shot.title + "...");
		long now = System.nanoTime();
		from = now - before * SECOND;
		end = from + shot.seconds * SECOND;
		filming = shot;
	}

	/** After every picture the game draws. Client thread. */
	private void onFrame()
	{
		long now = System.nanoTime();
		Shot shot = filming;
		if (shot != null && now >= end)
		{
			filming = null;
			long first = from;
			worker.execute(() -> save(shot, first));
			return;
		}
		if (shot == null && (!watching() || client.getGameState() != GameState.LOGGED_IN) || now < nextFrame)
		{
			return;
		}
		nextFrame = Math.max(nextFrame + SECOND / FPS, now - SECOND / FPS);
		aim();
		if (waiting.get() < MOST_WAITING)
		{
			waiting.incrementAndGet();
			// Decided now and not by the worker, which may still be busy when the filming is over.
			long oldest = shot == null ? now - BEFORE * SECOND : Math.min(from, now - BEFORE * SECOND);
			drawManager.requestNextFrameListener(image -> worker.execute(() -> keep(image, now, oldest)));
		}
	}

	/** A still picture. It waits a moment, so the box or panel is complete. */
	private void picture(Shot shot)
	{
		if (shot.file.equals("side-panel"))
		{
			SwingUtilities.invokeLater(() ->
			{
				CrabPanel panel = (CrabPanel) get("panel");
				BufferedImage image = new BufferedImage(panel.getWidth() * 2, panel.getHeight() * 2, BufferedImage.TYPE_INT_RGB);
				Graphics2D graphics = image.createGraphics();
				graphics.scale(2, 2);
				panel.printAll(graphics);
				graphics.dispose();
				worker.execute(() -> savePicture(shot, image));
			});
			return;
		}
		Rectangle bounds = ((FightBox) get("fightBox")).getBounds();
		if (bounds == null || bounds.isEmpty())
		{
			return;
		}
		int width = client.getCanvasWidth();
		drawManager.requestNextFrameListener(image -> worker.execute(() ->
		{
			double scale = (double) image.getWidth(null) / width;
			BufferedImage box = new BufferedImage((int) (bounds.width * scale), (int) (bounds.height * scale), BufferedImage.TYPE_INT_RGB);
			Graphics2D graphics = box.createGraphics();
			graphics.drawImage(image, (int) (-bounds.x * scale), (int) (-bounds.y * scale), null);
			graphics.dispose();
			savePicture(shot, box);
		}));
	}

	private void savePicture(Shot shot, BufferedImage image)
	{
		try
		{
			Files.createDirectories(folder());
			Path file = file(shot, next(shot));
			ImageIO.write(image, "png", file.toFile());
			say("Saved " + file.getFileName());
		}
		catch (IOException e)
		{
			say("Could not save the picture: " + e.getMessage());
		}
		count();
	}

	/** Points the frame at the crab and you. It holds still while filming, unless they get out of sight. Client thread. */
	private void aim()
	{
		Player me = client.getLocalPlayer();
		if (me == null)
		{
			return;
		}
		NPC other = crab().crabHere() ? (NPC) get("crab") : talking() ? (NPC) get("talker") : null;
		Point you = onScreen(me);
		Point him = other == null ? you : onScreen(other);
		if (you == null || him == null)
		{
			return;
		}
		double x = (him.getX() * HIS_PART + you.getX() * (1 - HIS_PART)) / client.getCanvasWidth();
		double y = (him.getY() * HIS_PART + you.getY() * (1 - HIS_PART)) / client.getCanvasHeight();
		boolean lost = Math.hypot(x - aimX, y - aimY) > LOST;
		if (filming == null || lost)
		{
			double speed = filming == null ? 0.15 : 0.05;
			aimX += (x - aimX) * speed;
			aimY += (y - aimY) * speed;
		}
	}

	private Point onScreen(Actor actor)
	{
		// A bit above the middle of the body, so the words above it fit too.
		return Perspective.localToCanvas(client, actor.getLocalLocation(), client.getTopLevelWorldView().getPlane(), actor.getLogicalHeight() * 2 / 3);
	}

	/** What to cut out of a screen of this size. */
	private Rectangle box(int width, int height)
	{
		int high = height * size.getValue() / 100;
		int wide = Math.min(width, high * WIDTH / HEIGHT);
		high = wide * HEIGHT / WIDTH;
		int x = (int) (aimX * width) - wide / 2;
		int y = (int) (aimY * height) - high / 2;
		return new Rectangle(Math.max(0, Math.min(width - wide, x)), Math.max(0, Math.min(height - high, y)), wide, high);
	}

	private void keep(Image image, long time, long oldest)
	{
		try
		{
			Rectangle box = box(image.getWidth(null), image.getHeight(null));
			BufferedImage small = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
			Graphics2D graphics = small.createGraphics();
			graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			graphics.drawImage(image, 0, 0, WIDTH, HEIGHT, box.x, box.y, box.x + box.width, box.y + box.height, null);
			graphics.dispose();
			pictures.add(new Picture(time, jpeg(small)));
			while (!pictures.isEmpty() && pictures.peek().time < oldest)
			{
				pictures.remove();
			}
		}
		catch (IOException | RuntimeException e)
		{
			say("Could not keep a picture: " + e);
		}
		finally
		{
			waiting.decrementAndGet();
		}
	}

	static byte[] jpeg(BufferedImage image) throws IOException
	{
		ImageWriter writer = ImageIO.getImageWritersByFormatName("jpg").next();
		ByteArrayOutputStream bytes = new ByteArrayOutputStream();
		try (ImageOutputStream out = ImageIO.createImageOutputStream(bytes))
		{
			ImageWriteParam param = writer.getDefaultWriteParam();
			param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
			param.setCompressionQuality(QUALITY);
			writer.setOutput(out);
			writer.write(null, new IIOImage(image, null, null), param);
		}
		finally
		{
			writer.dispose();
		}
		return bytes.toByteArray();
	}

	private void save(Shot shot, long first)
	{
		List<Picture> clip = pictures.stream().filter(picture -> picture.time >= first).collect(Collectors.toList());
		if (clip.size() < 2)
		{
			say("No pictures came in. Is the game window visible?");
			return;
		}
		try
		{
			Files.createDirectories(folder());
			Path file = file(shot, next(shot));
			double seconds = (double) (clip.get(clip.size() - 1).time - clip.get(0).time) / SECOND;
			AviFile.write(file, clip.stream().map(picture -> picture.jpeg).collect(Collectors.toList()), WIDTH, HEIGHT, (clip.size() - 1) / seconds);
			say("Saved " + file.getFileName() + " (" + Math.max(1, Files.size(file) / 1_000_000) + " MB)");
		}
		catch (IOException e)
		{
			say("Could not save the clip: " + e.getMessage());
		}
		count();
	}

	// The plugin does not tell others what happens, so this looks inside from the test side.

	private BecomeCrabPlugin crab()
	{
		return plugins.getPlugins().stream().filter(BecomeCrabPlugin.class::isInstance).map(BecomeCrabPlugin.class::cast).findFirst()
			.orElseThrow(() -> new IllegalStateException("Become Crab is not running"));
	}

	private Object get(String field)
	{
		return get(BecomeCrabPlugin.class, crab(), field);
	}

	private static Object get(Class<?> type, Object from, String field)
	{
		try
		{
			Field found = type.getDeclaredField(field);
			found.setAccessible(true);
			return found.get(from);
		}
		catch (ReflectiveOperationException e)
		{
			throw new IllegalStateException(e);
		}
	}

	/** The name of the method, and then the type and value of each argument. */
	private Object call(String method, Object... typesAndValues)
	{
		Class<?>[] types = new Class<?>[typesAndValues.length / 2];
		Object[] values = new Object[types.length];
		for (int i = 0; i < types.length; i++)
		{
			types[i] = (Class<?>) typesAndValues[i * 2];
			values[i] = typesAndValues[i * 2 + 1];
		}
		try
		{
			Method found = BecomeCrabPlugin.class.getDeclaredMethod(method, types);
			found.setAccessible(true);
			return found.invoke(crab(), values);
		}
		catch (ReflectiveOperationException e)
		{
			throw new IllegalStateException(e);
		}
	}
}
