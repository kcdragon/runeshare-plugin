package app.runeshare;

import org.junit.Before;
import org.junit.Test;

import java.util.ArrayList;
import java.util.List;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

public class SkillingActivityLookupsTest
{
	private static final ClickedTarget YEW_TREE = ClickedTarget.gameObject(10822, "Chop down");

	private static final ClickedTarget FISHING_SPOT = ClickedTarget.npc(1510, "Cage");

	private final List<ClickedTarget> askedFor = new ArrayList<>();
	private final List<SkillingActivityLookups.Answer> pendingAnswers = new ArrayList<>();
	private final List<SkillingActivity> found = new ArrayList<>();
	private long nowMs = 0;

	private SkillingActivityLookups lookups;

	@Before
	public void setUp()
	{
		lookups = new SkillingActivityLookups((target, answer) -> {
			askedFor.add(target);
			pendingAnswers.add(answer);
		}, () -> nowMs);
	}

	private void lookUp(ClickedTarget target)
	{
		lookups.lookUp(target, found::add);
	}

	private SkillingActivityLookups.Answer lastAnswer()
	{
		return pendingAnswers.get(pendingAnswers.size() - 1);
	}

	@Test
	public void aKnownActivityIsAskedForOnceAndRemembered()
	{
		lookUp(YEW_TREE);
		lastAnswer().found("Woodcutting: Yew trees");
		lookUp(YEW_TREE);

		assertEquals(List.of(YEW_TREE), askedFor);
		assertEquals(2, found.size());
		assertEquals(new SkillingActivity(YEW_TREE, "Woodcutting: Yew trees"), found.get(1));
	}

	@Test
	public void aPendingLookupIsNotAskedAgainAndAnswersTheLatestCaller()
	{
		final List<String> answeredCallers = new ArrayList<>();
		lookups.lookUp(YEW_TREE, activity -> answeredCallers.add("first"));
		lookups.lookUp(YEW_TREE, activity -> answeredCallers.add("second"));

		lastAnswer().found("Woodcutting: Yew trees");

		assertEquals(List.of(YEW_TREE), askedFor);
		assertEquals(List.of("second"), answeredCallers);
	}

	@Test
	public void eachTargetIsAskedAboutSeparately()
	{
		lookUp(YEW_TREE);
		lastAnswer().unknown();
		lookUp(FISHING_SPOT);

		assertEquals(List.of(YEW_TREE, FISHING_SPOT), askedFor);
	}

	@Test
	public void anUnknownTargetIsAskedAgainOnlyAfterAWhile()
	{
		lookUp(YEW_TREE);
		lastAnswer().unknown();

		nowMs += SkillingActivityLookups.RECHECK_UNKNOWN_AFTER_MS - 1;
		lookUp(YEW_TREE);
		assertEquals(1, askedFor.size());

		nowMs += 1;
		lookUp(YEW_TREE);
		assertEquals(2, askedFor.size());
		assertTrue(found.isEmpty());
	}

	@Test
	public void aFailedLookupIsRetriedOnTheNextGain()
	{
		lookUp(YEW_TREE);
		lastAnswer().failed();
		lookUp(YEW_TREE);

		assertEquals(2, askedFor.size());
	}
}
