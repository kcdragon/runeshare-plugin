package app.runeshare.ui;

import app.runeshare.ClickedTarget;
import app.runeshare.RuneShareConfig;
import app.runeshare.RuneShareSessionTracker;
import app.runeshare.SkillingActivity;
import app.runeshare.WorldMapLocation;
import app.runeshare.api.BankTabSync;
import app.runeshare.api.RuneShareApi;
import app.runeshare.api.RuneShareConnection;
import app.runeshare.api.StartTaskSession;
import app.runeshare.api.StartTaskSessionResponse;
import app.runeshare.api.StartTaskSessionResponseHandler;
import com.google.gson.Gson;
import okhttp3.OkHttpClient;
import org.junit.Before;
import org.junit.Test;

import javax.swing.AbstractButton;
import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.Executors;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class RuneSharePluginPanelTest
{
	private static final SkillingActivity CHOPPING_YEW = new SkillingActivity(ClickedTarget.gameObject(10822, "Chop down"), "Woodcutting: Yew trees");
	private static final SkillingActivity FISHING_LOBSTERS = new SkillingActivity(ClickedTarget.npc(1522, "Cage"), "Fishing: Lobsters");
	private static final WorldMapLocation EDGEVILLE = new WorldMapLocation(3087, 3481, 0);

	private boolean shareLocation;
	private CapturingApi api;
	private RuneSharePluginPanel panel;

	@Before
	public void setUp() throws Exception
	{
		System.setProperty("java.awt.headless", "true");
		shareLocation = true;
		final RuneShareConfig config = new RuneShareConfig()
		{
			@Override
			public String apiToken()
			{
				return "token";
			}

			@Override
			public boolean shareLocation()
			{
				return shareLocation;
			}
		};
		final RuneShareConnection connection = new RuneShareConnection(config);
		api = new CapturingApi(config, connection);
		final BankTabSync bankTabSync = new BankTabSync((bankTab, onResponse) -> {}, (task, delayMs) -> null);
		onEdt(() -> panel = new RuneSharePluginPanel(config, api, connection, new RuneShareSessionTracker(api), bankTabSync));
	}

	@Test
	public void aLocationThatArrivesAfterOptingOutIsNeverSent() throws Exception
	{
		shareLocation = false;
		onEdt(() -> {
			panel.clearLocation();
			panel.updateSkillingActivity(CHOPPING_YEW, EDGEVILLE);
		});

		clickButton("Start Session");

		assertNull(api.startedSession.getWorldMapXCoordinate());
		assertNull(api.startedSession.getWorldMapPlane());
	}

	@Test
	public void aLocationCapturedBeforeOptingOutIsNotSentEither() throws Exception
	{
		onEdt(() -> panel.updateNpc(8059, EDGEVILLE));
		shareLocation = false;

		clickButton("Start Session");

		assertEquals(Integer.valueOf(8059), api.startedSession.getNpcRunescapeId());
		assertNull(api.startedSession.getWorldMapXCoordinate());
	}

	@Test
	public void theSharedLocationIsSent() throws Exception
	{
		onEdt(() -> panel.updateSkillingActivity(CHOPPING_YEW, EDGEVILLE));

		clickButton("Start Session");

		assertEquals(Integer.valueOf(3087), api.startedSession.getWorldMapXCoordinate());
		assertEquals("Chop down", api.startedSession.getMenuOption());
	}

	@Test
	public void theLabelStaysOnTheStartedActivityWhileStartingAndRunning() throws Exception
	{
		onEdt(() -> panel.updateSkillingActivity(CHOPPING_YEW, null));
		clickButton("Start Session");

		onEdt(() -> panel.updateSkillingActivity(FISHING_LOBSTERS, null));
		assertTrue(texts().contains("Woodcutting: Yew trees"));
		assertFalse(texts().contains("Fishing: Lobsters"));

		api.succeed(77);
		onEdt(() -> panel.updateNpc(8059, null));
		assertTrue(texts().contains("Woodcutting: Yew trees"));
		assertTrue(buttonLabels().contains("Stop Session"));

		clickButton("Stop Session");
		assertFalse(texts().contains("Woodcutting: Yew trees"));
		assertTrue(buttonLabels().contains("Start Session"));
	}

	@Test
	public void aFailedStartShowsTheLatestTargetAgain() throws Exception
	{
		onEdt(() -> panel.updateSkillingActivity(CHOPPING_YEW, null));
		clickButton("Start Session");
		onEdt(() -> panel.updateSkillingActivity(FISHING_LOBSTERS, null));

		api.fail("Unknown skilling activity");

		assertTrue(texts().contains("Fishing: Lobsters"));
		assertTrue(texts().contains("Couldn't start the session: Unknown skilling activity."));
	}

	@Test
	public void loggingOutForgetsTheTarget() throws Exception
	{
		onEdt(() -> panel.updateSkillingActivity(CHOPPING_YEW, EDGEVILLE));

		onEdt(() -> panel.clearTarget());

		assertFalse(buttonLabels().contains("Start Session"));
	}

	private void clickButton(String label) throws Exception
	{
		onEdt(() -> {
			for (final AbstractButton button : components(panel, AbstractButton.class))
			{
				if (button.getText().equals(label))
				{
					button.doClick();
					return;
				}
			}
			throw new AssertionError("No \"" + label + "\" button in " + buttonLabels());
		});
	}

	private List<String> texts() throws Exception
	{
		final List<String> texts = new ArrayList<>();
		onEdt(() -> components(panel, JTextComponent.class).forEach(text -> texts.add(text.getText())));
		return texts;
	}

	private List<String> buttonLabels()
	{
		final List<String> labels = new ArrayList<>();
		components(panel, AbstractButton.class).forEach(button -> labels.add(button.getText()));
		return labels;
	}

	private static <T> List<T> components(Container container, Class<T> type)
	{
		final List<T> found = new ArrayList<>();
		for (final Component component : container.getComponents())
		{
			if (type.isInstance(component))
			{
				found.add(type.cast(component));
			}
			if (component instanceof Container)
			{
				found.addAll(components((Container) component, type));
			}
		}
		return found;
	}

	private static void onEdt(Runnable runnable) throws Exception
	{
		SwingUtilities.invokeAndWait(runnable);
	}

	@Test
	public void aStopThatFailsAfterLoggingOutStillShowsWhy() throws Exception
	{
		onEdt(() -> panel.updateSkillingActivity(CHOPPING_YEW, null));
		clickButton("Start Session");
		api.succeed(77);
		onEdt(() -> panel.clearTarget());

		clickButton("Stop Session");
		api.failStop("RuneShare couldn't be reached");

		assertTrue(texts().contains("Couldn't stop the session on RuneShare: RuneShare couldn't be reached."));
	}

	@Test
	public void aStartThatFailsAfterLoggingOutStillShowsWhy() throws Exception
	{
		onEdt(() -> panel.updateSkillingActivity(CHOPPING_YEW, null));
		clickButton("Start Session");
		onEdt(() -> panel.clearTarget());

		api.fail("Unknown skilling activity");

		assertTrue(texts().contains("Couldn't start the session: Unknown skilling activity."));
	}

	private static class CapturingApi extends RuneShareApi
	{
		private StartTaskSession startedSession;
		private StartTaskSessionResponseHandler startHandler;
		private app.runeshare.api.StopTaskSessionResponseHandler stopHandler;

		CapturingApi(RuneShareConfig config, RuneShareConnection connection)
		{
			super(new OkHttpClient(), new Gson(), config, connection, Executors.newSingleThreadScheduledExecutor());
		}

		@Override
		public void startTaskSession(StartTaskSession startTaskSession, StartTaskSessionResponseHandler startTaskSessionResponseHandler)
		{
			this.startedSession = startTaskSession;
			this.startHandler = startTaskSessionResponseHandler;
		}

		@Override
		public void stopTaskSession(app.runeshare.api.StopTaskSession stopTaskSession, app.runeshare.api.StopTaskSessionResponseHandler stopTaskSessionResponseHandler)
		{
			this.stopHandler = stopTaskSessionResponseHandler;
		}

		void failStop(String reason) throws Exception
		{
			stopHandler.onFailure(reason);
			onEdt(() -> {});
		}

		void succeed(int taskSessionId) throws Exception
		{
			startHandler.onSuccess(StartTaskSessionResponse.builder().taskSessionId(taskSessionId).build());
			onEdt(() -> {});
		}

		void fail(String reason) throws Exception
		{
			startHandler.onFailure(reason);
			onEdt(() -> {});
		}
	}
}
