package app.runeshare;

import net.runelite.api.gameval.VarbitID;
import org.junit.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

public class AchievementDiaryTest
{
	@Test
	public void namesEachTierAsTheUnlockPlannerDoes()
	{
		assertEquals("Ardougne Diary (Easy)", AchievementDiary.ARDOUGNE_EASY.getName());
		assertEquals("Kourend & Kebos Diary (Elite)", AchievementDiary.KOUREND_ELITE.getName());
		assertEquals("Lumbridge & Draynor Diary (Medium)", AchievementDiary.LUMBRIDGE_MEDIUM.getName());
		assertEquals("Western Provinces Diary (Hard)", AchievementDiary.WESTERN_PROVINCES_HARD.getName());
		assertEquals(48, AchievementDiary.values().length);
	}

	@Test
	public void listsTheTiersWhoseVarbitSaysTheyAreDone()
	{
		final Map<Integer, Integer> varbits = new HashMap<>();
		varbits.put(VarbitID.ARDOUGNE_DIARY_EASY_COMPLETE, 1);
		varbits.put(VarbitID.VARROCK_DIARY_ELITE_COMPLETE, 1);
		varbits.put(VarbitID.ATJUN_EASY_DONE, 2);
		varbits.put(VarbitID.ATJUN_MED_DONE, 1);
		varbits.put(VarbitID.KARAMJA_DIARY_ELITE_COMPLETE, 1);

		assertEquals(
				Arrays.asList("Ardougne Diary (Easy)", "Karamja Diary (Easy)", "Karamja Diary (Elite)", "Varrock Diary (Elite)"),
				AchievementDiary.completedNames(varbit -> varbits.getOrDefault(varbit, 0)));
	}

	@Test
	public void listsNoTiersForAFreshCharacter()
	{
		assertEquals(Collections.emptyList(), AchievementDiary.completedNames(varbit -> 0));
	}

	@Test
	public void tracksOnlyTheDiaryCompletionVarbits()
	{
		assertTrue(AchievementDiary.tracksCompletion(VarbitID.FALADOR_DIARY_HARD_COMPLETE));
		assertTrue(AchievementDiary.tracksCompletion(VarbitID.ATJUN_HARD_DONE));
		assertFalse(AchievementDiary.tracksCompletion(VarbitID.STARTED_FALADOR_DIARY));
	}
}
