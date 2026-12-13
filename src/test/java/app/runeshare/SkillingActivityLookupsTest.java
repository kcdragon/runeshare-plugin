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

	private final List<String> askedFor = new ArrayList<>();
	private final List<SkillingActivityLookups.Answer> pendingAnswers = new ArrayList<>();
	private final List<SkillingActivity> found = new ArrayList<>();
	private long nowMs = 0;

	private SkillingActivityLookups lookups;

	@Before
	public void setUp()
	{
		lookups = new SkillingActivityLookups((target, skillName, answer) -> {
			askedFor.add(skillName);
			pendingAnswers.add(answer);
		}, () -> nowMs);
	}

	private void lookUp(String skillName)
	{
		lookups.lookUp(YEW_TREE, skillName, found::add);
	}

	private SkillingActivityLookups.Answer lastAnswer()
	{
		return pendingAnswers.get(pendingAnswers.size() - 1);
	}

	@Test
	public void aKnownActivityIsAskedForOnceAndRemembered()
	{
		lookUp("Woodcutting");
		lastAnswer().found("Woodcutting: Yew trees");
		lookUp("Woodcutting");

		assertEquals(List.of("Woodcutting"), askedFor);
		assertEquals(2, found.size());
		assertEquals(new SkillingActivity(YEW_TREE, "Woodcutting: Yew trees"), found.get(1));
	}

	@Test
	public void aPendingLookupIsNotAskedAgainAndAnswersTheLatestCaller()
	{
		final List<String> answeredCallers = new ArrayList<>();
		lookups.lookUp(YEW_TREE, "Woodcutting", activity -> answeredCallers.add("first"));
		lookups.lookUp(YEW_TREE, "Woodcutting", activity -> answeredCallers.add("second"));

		lastAnswer().found("Woodcutting: Yew trees");

		assertEquals(List.of("Woodcutting"), askedFor);
		assertEquals(List.of("second"), answeredCallers);
	}

	@Test
	public void eachSkillIsAskedAboutSeparately()
	{
		lookUp("Agility");
		lastAnswer().unknown();
		lookUp("Fishing");

		assertEquals(List.of("Agility", "Fishing"), askedFor);
	}

	@Test
	public void anUnknownTargetIsAskedAgainOnlyAfterAWhile()
	{
		lookUp("Woodcutting");
		lastAnswer().unknown();

		nowMs += SkillingActivityLookups.RECHECK_UNKNOWN_AFTER_MS - 1;
		lookUp("Woodcutting");
		assertEquals(1, askedFor.size());

		nowMs += 1;
		lookUp("Woodcutting");
		assertEquals(2, askedFor.size());
		assertTrue(found.isEmpty());
	}

	@Test
	public void aFailedLookupIsRetriedOnTheNextGain()
	{
		lookUp("Woodcutting");
		lastAnswer().failed();
		lookUp("Woodcutting");

		assertEquals(2, askedFor.size());
	}
}
