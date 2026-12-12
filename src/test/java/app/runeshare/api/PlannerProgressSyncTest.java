package app.runeshare.api;

import com.google.gson.FieldNamingPolicy;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

public class PlannerProgressSyncTest
{
	private static final String PLANNER_URL = "https://osrs.runeshare.app/planners?planner=12";

	private static class SentRequest
	{
		final PlannerProgress progress;
		final Consumer<PlannerProgressSync.Reply> reply;

		SentRequest(PlannerProgress progress, Consumer<PlannerProgressSync.Reply> reply)
		{
			this.progress = progress;
			this.reply = reply;
		}

		void respond(int statusCode)
		{
			reply.accept(new PlannerProgressSync.Reply(new ApiResponse(statusCode, null), statusCode < 300 ? PLANNER_URL : null));
		}
	}

	private static class ScheduledRetry
	{
		final Runnable task;
		final long delayMs;
		final CompletableFuture<Void> future = new CompletableFuture<>();

		ScheduledRetry(Runnable task, long delayMs)
		{
			this.task = task;
			this.delayMs = delayMs;
		}
	}

	private final List<SentRequest> sent = new ArrayList<>();
	private final List<ScheduledRetry> scheduled = new ArrayList<>();
	private PlannerProgressSync plannerProgressSync;

	@Before
	public void setUp()
	{
		plannerProgressSync = new PlannerProgressSync(
				(progress, reply) -> sent.add(new SentRequest(progress, reply)),
				(task, delayMs) -> {
					final ScheduledRetry retry = new ScheduledRetry(task, delayMs);
					scheduled.add(retry);
					return retry.future;
				});
	}

	@Test
	public void showsTheSyncAndPlannerLinkOnceRuneShareAccepts()
	{
		plannerProgressSync.sync(progress("Kandarin Kid", 70));
		assertEquals(PlannerProgressSync.State.SYNCING, plannerProgressSync.getStatus().getState());

		sent.get(0).respond(201);

		assertEquals(PlannerProgressSync.State.SYNCED, plannerProgressSync.getStatus().getState());
		assertEquals(PLANNER_URL, plannerProgressSync.getStatus().getPlannerUrl());
	}

	@Test
	public void sendsOneSnapshotAtATimeAndOnlyTheNewestThatWaited()
	{
		plannerProgressSync.sync(progress("Kandarin Kid", 70));
		plannerProgressSync.sync(progress("Kandarin Kid", 71));
		plannerProgressSync.sync(progress("Kandarin Kid", 72));

		assertEquals(1, sent.size());

		sent.get(0).respond(200);

		assertEquals(2, sent.size());
		assertEquals(Integer.valueOf(72), sent.get(1).progress.getLevels().get("Attack"));
		assertEquals(PlannerProgressSync.State.SYNCING, plannerProgressSync.getStatus().getState());
	}

	@Test
	public void dropsAFailedSnapshotWhenANewerOneIsWaiting()
	{
		plannerProgressSync.sync(progress("Kandarin Kid", 70));
		plannerProgressSync.sync(progress("Kandarin Kid", 71));

		sent.get(0).reply.accept(new PlannerProgressSync.Reply(ApiResponse.noResponse(), null));

		assertTrue(scheduled.isEmpty());
		assertEquals(2, sent.size());
		assertEquals(Integer.valueOf(71), sent.get(1).progress.getLevels().get("Attack"));
	}

	@Test
	public void retriesATransientFailureWhileNothingNewerExists()
	{
		plannerProgressSync.sync(progress("Kandarin Kid", 70));
		sent.get(0).respond(503);

		assertEquals(PlannerProgressSync.State.RETRYING, plannerProgressSync.getStatus().getState());
		assertEquals(30_000, scheduled.get(0).delayMs);

		scheduled.get(0).task.run();
		sent.get(1).respond(200);

		assertEquals(PlannerProgressSync.State.SYNCED, plannerProgressSync.getStatus().getState());
	}

	@Test
	public void aNewerSnapshotReplacesAPendingRetry()
	{
		plannerProgressSync.sync(progress("Kandarin Kid", 70));
		sent.get(0).respond(503);

		plannerProgressSync.sync(progress("Kandarin Kid", 71));
		scheduled.get(0).task.run();

		assertTrue(scheduled.get(0).future.isCancelled());
		assertEquals(2, sent.size());
		assertEquals(Integer.valueOf(71), sent.get(1).progress.getLevels().get("Attack"));
	}

	@Test
	public void showsWhyRuneShareRefusedIt()
	{
		plannerProgressSync.sync(progress("Kandarin Kid", 70));
		sent.get(0).reply.accept(new PlannerProgressSync.Reply(new ApiResponse(409, null, "Syncing is stopped for Kandarin Kid's planner."), null));

		assertEquals(PlannerProgressSync.State.FAILED, plannerProgressSync.getStatus().getState());
		assertEquals("Syncing is stopped for Kandarin Kid's planner.", plannerProgressSync.getStatus().getFailure());
		assertTrue(scheduled.isEmpty());
	}

	@Test
	public void keepsThePlannerLinkWhileTheSamePlannerSyncsAgain()
	{
		plannerProgressSync.sync(progress("Kandarin Kid", 70));
		sent.get(0).respond(201);

		plannerProgressSync.sync(progress("Kandarin Kid", 71));
		assertEquals(PLANNER_URL, plannerProgressSync.getStatus().getPlannerUrl());

		plannerProgressSync.sync(progress("Zezima", 99));
		assertNull(plannerProgressSync.getStatus().getPlannerUrl());
	}

	@Test
	public void cancelForgetsEverythingAndIgnoresTheReplyInFlight()
	{
		plannerProgressSync.sync(progress("Kandarin Kid", 70));
		plannerProgressSync.sync(progress("Kandarin Kid", 71));

		plannerProgressSync.cancel();
		sent.get(0).respond(200);

		assertNull(plannerProgressSync.getStatus());
		assertEquals(1, sent.size());

		plannerProgressSync.sync(progress("Kandarin Kid", 72));
		assertEquals(2, sent.size());
	}

	@Test
	public void sendsTheBodyTheApiDocuments()
	{
		final Gson runeshareGson = new GsonBuilder().setFieldNamingPolicy(FieldNamingPolicy.LOWER_CASE_WITH_UNDERSCORES).create();
		final Map<String, Integer> levels = new LinkedHashMap<>();
		levels.put("Attack", 70);
		final PlannerProgress progress = PlannerProgress.builder()
				.characterName("Kandarin Kid")
				.accountType("ironman")
				.completedQuests(List.of("Dragon Slayer I"))
				.levels(levels)
				.build();

		final String json = runeshareGson.toJson(progress);

		assertEquals("{\"character_name\":\"Kandarin Kid\",\"account_type\":\"ironman\",\"completed_quests\":[\"Dragon Slayer I\"],\"levels\":{\"Attack\":70}}", json);
		assertFalse(json.contains("league_name"));
	}

	private static PlannerProgress progress(String characterName, int attackLevel)
	{
		final Map<String, Integer> levels = new LinkedHashMap<>();
		levels.put("Attack", attackLevel);
		return PlannerProgress.builder()
				.characterName(characterName)
				.completedQuests(List.of())
				.levels(levels)
				.build();
	}
}
