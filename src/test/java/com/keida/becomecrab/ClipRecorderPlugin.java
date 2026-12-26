package com.keida.becomecrab;

import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.Graphics2D;
import java.awt.GridLayout;
import java.awt.Image;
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
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicInteger;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;
import javax.inject.Inject;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JSlider;
import javax.swing.SwingUtilities;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import net.runelite.api.Client;
import net.runelite.api.GameState;
import net.runelite.api.NPC;
import net.runelite.client.callback.ClientThread;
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
 * Films short clips of the plugin for the home page. It only exists in the test
 * client: it lives in the test sources, so it is never part of Become Crab.
 */
@PluginDescriptor(name = "Crab Clips (test only)", description = "Films short clips of Become Crab for the home page.")
public class ClipRecorderPlugin extends Plugin
{
	private static final int WIDTH = 800;
	private static final int HEIGHT = 450;
	private static final int FPS = 15;
	private static final float QUALITY = 0.85f;
	/** More pictures than this waiting means the computer can not keep up, so some are skipped. */
	private static final int MOST_WAITING = 10;
	private static final int LEAD_IN = 1_000;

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
	private final List<JButton> buttons = new ArrayList<>();
	private final Overlay frame = new Overlay()
	{
		@Override
		public Dimension render(Graphics2D graphics)
		{
			if (showFrame.isSelected() && !filming)
			{
				Rectangle box = box(client.getCanvasWidth(), client.getCanvasHeight());
				graphics.setColor(Color.RED);
				graphics.draw(box);
				graphics.drawString("This is what gets filmed", box.x + 6, box.y + 16);
			}
			return null;
		}
	};

	private volatile boolean filming;
	private String name;
	private long start;
	private long end;
	private long nextFrame;
	/** Only touched by the worker. */
	private List<byte[]> pictures = new ArrayList<>();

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
		filming = false;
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
		say("Stand at the crab, zoom in, and press a button. It starts the scene and films it.");
		size = new JSlider(30, 100, 60);
		showFrame = new JCheckBox("Show what gets filmed", true);
		buttons.clear();
		JPanel list = new JPanel(new GridLayout(0, 1, 0, 6));
		scene(list, "The summoning", "summoning", 11, true, 0, () -> call("summon"));
		scene(list, "First crab show", "first-crab", 21, false, 0, () ->
		{
			call("say", List.class, Collections.singletonList(CrabTalk.Mood.WELCOME), int.class, 0);
			((WelcomeShow) get("show")).start();
		});
		scene(list, "A talk with him", "talk", 15, true, 0, () -> call("startChat", NPC.class, get("crab"), String.class, CrabChats.BIG));
		scene(list, "Three voice lines", "voice-lines", 14, true, 4_300,
			() -> call("say", List.class, Collections.singletonList(CrabTalk.Mood.CHAT), int.class, 0));
		scene(list, "Film 10 seconds of anything", "free", 10, false, 0, () -> { });
		list.add(new JLabel("How much of the screen to film:"));
		list.add(size);
		list.add(showFrame);
		panel.add(status, BorderLayout.NORTH);
		panel.add(list, BorderLayout.CENTER);
		return panel;
	}

	/** With a repeat time, the action happens three times. */
	private void scene(JPanel list, String title, String file, int seconds, boolean needsCrab, int repeat, Runnable action)
	{
		JButton scene = new JButton(title);
		scene.setFocusPainted(false);
		scene.addActionListener(event ->
		{
			if (client.getGameState() != GameState.LOGGED_IN)
			{
				say("Log in first.");
				return;
			}
			if (needsCrab && !crabPlugin().crabHere())
			{
				say("Go to the Gemstone Crab first.");
				return;
			}
			film(file, seconds);
			for (int i = 0; i < (repeat > 0 ? 3 : 1); i++)
			{
				Timer timer = new Timer(LEAD_IN + i * repeat, done -> clientThread.invoke(action));
				timer.setRepeats(false);
				timer.start();
			}
		});
		buttons.add(scene);
		list.add(scene);
	}

	private void say(String text)
	{
		SwingUtilities.invokeLater(() -> status.setText("<html><div style='width:150px'>" + text + "</div></html>"));
	}

	// Filming

	private void film(String file, int seconds)
	{
		buttons.forEach(each -> each.setEnabled(false));
		say("Filming for " + seconds + " seconds...");
		name = file;
		worker.execute(() -> pictures = new ArrayList<>());
		start = System.nanoTime();
		nextFrame = start;
		end = start + seconds * 1_000_000_000L;
		filming = true;
	}

	/** After every picture the game draws. Client thread. */
	private void onFrame()
	{
		long now = System.nanoTime();
		if (!filming || now < nextFrame)
		{
			return;
		}
		if (now >= end)
		{
			filming = false;
			double seconds = (now - start) / 1e9;
			worker.execute(() -> save(seconds));
			return;
		}
		nextFrame = Math.max(nextFrame + 1_000_000_000L / FPS, now - 1_000_000_000L / FPS);
		if (waiting.get() < MOST_WAITING)
		{
			waiting.incrementAndGet();
			drawManager.requestNextFrameListener(image -> worker.execute(() -> keep(image)));
		}
	}

	/** The middle of the screen, away from the chat box and the inventory. */
	private Rectangle box(int width, int height)
	{
		int high = height * size.getValue() / 100;
		int wide = Math.min(width, high * WIDTH / HEIGHT);
		high = wide * HEIGHT / WIDTH;
		return new Rectangle((width - wide) / 2, (height - high) / 2, wide, high);
	}

	private void keep(Image image)
	{
		try
		{
			Rectangle box = box(image.getWidth(null), image.getHeight(null));
			BufferedImage small = new BufferedImage(WIDTH, HEIGHT, BufferedImage.TYPE_INT_RGB);
			Graphics2D graphics = small.createGraphics();
			graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
			graphics.drawImage(image, 0, 0, WIDTH, HEIGHT, box.x, box.y, box.x + box.width, box.y + box.height, null);
			graphics.dispose();
			pictures.add(jpeg(small));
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

	private void save(double seconds)
	{
		try
		{
			if (pictures.isEmpty())
			{
				say("No pictures came in. Is the game window visible?");
				return;
			}
			Path folder = Paths.get("clips").toAbsolutePath();
			Files.createDirectories(folder);
			int number = 1;
			while (Files.exists(folder.resolve(name + "-" + number + ".avi")))
			{
				number++;
			}
			Path file = folder.resolve(name + "-" + number + ".avi");
			AviFile.write(file, pictures, WIDTH, HEIGHT, pictures.size() / seconds);
			say("Saved " + file.getFileName() + " (" + Math.max(1, Files.size(file) / 1_000_000) + " MB) in " + folder);
		}
		catch (IOException e)
		{
			say("Could not save the clip: " + e.getMessage());
		}
		finally
		{
			pictures = new ArrayList<>();
			SwingUtilities.invokeLater(() -> buttons.forEach(each -> each.setEnabled(true)));
		}
	}

	// Starting the scenes. The plugin has no buttons for these, so this reaches in from the test side.

	private BecomeCrabPlugin crabPlugin()
	{
		return plugins.getPlugins().stream().filter(BecomeCrabPlugin.class::isInstance).map(BecomeCrabPlugin.class::cast).findFirst()
			.orElseThrow(() -> new IllegalStateException("Become Crab is not running"));
	}

	private Object get(String field)
	{
		try
		{
			Field found = BecomeCrabPlugin.class.getDeclaredField(field);
			found.setAccessible(true);
			return found.get(crabPlugin());
		}
		catch (ReflectiveOperationException e)
		{
			throw new IllegalStateException(e);
		}
	}

	/** The name of the method, and then the type and value of each argument. */
	private void call(String method, Object... typesAndValues)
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
			found.invoke(crabPlugin(), values);
		}
		catch (ReflectiveOperationException e)
		{
			say("The scene did not start: " + e);
		}
	}
}
