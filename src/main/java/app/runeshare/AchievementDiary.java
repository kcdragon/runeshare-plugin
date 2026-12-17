package app.runeshare;

import net.runelite.api.gameval.VarbitID;

import java.util.ArrayList;
import java.util.List;
import java.util.function.IntUnaryOperator;

/**
 * Each achievement diary tier, named as RuneShare's Unlock Planner names it: the OSRS
 * Wiki's diary page with the tier in brackets.
 * <p>
 * Karamja's easy, medium and hard tiers predate the other diaries, and their varbits
 * hold 2, not 1, once the tier is done.
 */
public enum AchievementDiary
{
	ARDOUGNE_EASY("Ardougne Diary", "Easy", VarbitID.ARDOUGNE_DIARY_EASY_COMPLETE),
	ARDOUGNE_MEDIUM("Ardougne Diary", "Medium", VarbitID.ARDOUGNE_DIARY_MEDIUM_COMPLETE),
	ARDOUGNE_HARD("Ardougne Diary", "Hard", VarbitID.ARDOUGNE_DIARY_HARD_COMPLETE),
	ARDOUGNE_ELITE("Ardougne Diary", "Elite", VarbitID.ARDOUGNE_DIARY_ELITE_COMPLETE),
	DESERT_EASY("Desert Diary", "Easy", VarbitID.DESERT_DIARY_EASY_COMPLETE),
	DESERT_MEDIUM("Desert Diary", "Medium", VarbitID.DESERT_DIARY_MEDIUM_COMPLETE),
	DESERT_HARD("Desert Diary", "Hard", VarbitID.DESERT_DIARY_HARD_COMPLETE),
	DESERT_ELITE("Desert Diary", "Elite", VarbitID.DESERT_DIARY_ELITE_COMPLETE),
	FALADOR_EASY("Falador Diary", "Easy", VarbitID.FALADOR_DIARY_EASY_COMPLETE),
	FALADOR_MEDIUM("Falador Diary", "Medium", VarbitID.FALADOR_DIARY_MEDIUM_COMPLETE),
	FALADOR_HARD("Falador Diary", "Hard", VarbitID.FALADOR_DIARY_HARD_COMPLETE),
	FALADOR_ELITE("Falador Diary", "Elite", VarbitID.FALADOR_DIARY_ELITE_COMPLETE),
	FREMENNIK_EASY("Fremennik Diary", "Easy", VarbitID.FREMENNIK_DIARY_EASY_COMPLETE),
	FREMENNIK_MEDIUM("Fremennik Diary", "Medium", VarbitID.FREMENNIK_DIARY_MEDIUM_COMPLETE),
	FREMENNIK_HARD("Fremennik Diary", "Hard", VarbitID.FREMENNIK_DIARY_HARD_COMPLETE),
	FREMENNIK_ELITE("Fremennik Diary", "Elite", VarbitID.FREMENNIK_DIARY_ELITE_COMPLETE),
	KANDARIN_EASY("Kandarin Diary", "Easy", VarbitID.KANDARIN_DIARY_EASY_COMPLETE),
	KANDARIN_MEDIUM("Kandarin Diary", "Medium", VarbitID.KANDARIN_DIARY_MEDIUM_COMPLETE),
	KANDARIN_HARD("Kandarin Diary", "Hard", VarbitID.KANDARIN_DIARY_HARD_COMPLETE),
	KANDARIN_ELITE("Kandarin Diary", "Elite", VarbitID.KANDARIN_DIARY_ELITE_COMPLETE),
	KARAMJA_EASY("Karamja Diary", "Easy", VarbitID.ATJUN_EASY_DONE, 2),
	KARAMJA_MEDIUM("Karamja Diary", "Medium", VarbitID.ATJUN_MED_DONE, 2),
	KARAMJA_HARD("Karamja Diary", "Hard", VarbitID.ATJUN_HARD_DONE, 2),
	KARAMJA_ELITE("Karamja Diary", "Elite", VarbitID.KARAMJA_DIARY_ELITE_COMPLETE),
	KOUREND_EASY("Kourend & Kebos Diary", "Easy", VarbitID.KOUREND_DIARY_EASY_COMPLETE),
	KOUREND_MEDIUM("Kourend & Kebos Diary", "Medium", VarbitID.KOUREND_DIARY_MEDIUM_COMPLETE),
	KOUREND_HARD("Kourend & Kebos Diary", "Hard", VarbitID.KOUREND_DIARY_HARD_COMPLETE),
	KOUREND_ELITE("Kourend & Kebos Diary", "Elite", VarbitID.KOUREND_DIARY_ELITE_COMPLETE),
	LUMBRIDGE_EASY("Lumbridge & Draynor Diary", "Easy", VarbitID.LUMBRIDGE_DIARY_EASY_COMPLETE),
	LUMBRIDGE_MEDIUM("Lumbridge & Draynor Diary", "Medium", VarbitID.LUMBRIDGE_DIARY_MEDIUM_COMPLETE),
	LUMBRIDGE_HARD("Lumbridge & Draynor Diary", "Hard", VarbitID.LUMBRIDGE_DIARY_HARD_COMPLETE),
	LUMBRIDGE_ELITE("Lumbridge & Draynor Diary", "Elite", VarbitID.LUMBRIDGE_DIARY_ELITE_COMPLETE),
	MORYTANIA_EASY("Morytania Diary", "Easy", VarbitID.MORYTANIA_DIARY_EASY_COMPLETE),
	MORYTANIA_MEDIUM("Morytania Diary", "Medium", VarbitID.MORYTANIA_DIARY_MEDIUM_COMPLETE),
	MORYTANIA_HARD("Morytania Diary", "Hard", VarbitID.MORYTANIA_DIARY_HARD_COMPLETE),
	MORYTANIA_ELITE("Morytania Diary", "Elite", VarbitID.MORYTANIA_DIARY_ELITE_COMPLETE),
	VARROCK_EASY("Varrock Diary", "Easy", VarbitID.VARROCK_DIARY_EASY_COMPLETE),
	VARROCK_MEDIUM("Varrock Diary", "Medium", VarbitID.VARROCK_DIARY_MEDIUM_COMPLETE),
	VARROCK_HARD("Varrock Diary", "Hard", VarbitID.VARROCK_DIARY_HARD_COMPLETE),
	VARROCK_ELITE("Varrock Diary", "Elite", VarbitID.VARROCK_DIARY_ELITE_COMPLETE),
	WESTERN_PROVINCES_EASY("Western Provinces Diary", "Easy", VarbitID.WESTERN_DIARY_EASY_COMPLETE),
	WESTERN_PROVINCES_MEDIUM("Western Provinces Diary", "Medium", VarbitID.WESTERN_DIARY_MEDIUM_COMPLETE),
	WESTERN_PROVINCES_HARD("Western Provinces Diary", "Hard", VarbitID.WESTERN_DIARY_HARD_COMPLETE),
	WESTERN_PROVINCES_ELITE("Western Provinces Diary", "Elite", VarbitID.WESTERN_DIARY_ELITE_COMPLETE),
	WILDERNESS_EASY("Wilderness Diary", "Easy", VarbitID.WILDERNESS_DIARY_EASY_COMPLETE),
	WILDERNESS_MEDIUM("Wilderness Diary", "Medium", VarbitID.WILDERNESS_DIARY_MEDIUM_COMPLETE),
	WILDERNESS_HARD("Wilderness Diary", "Hard", VarbitID.WILDERNESS_DIARY_HARD_COMPLETE),
	WILDERNESS_ELITE("Wilderness Diary", "Elite", VarbitID.WILDERNESS_DIARY_ELITE_COMPLETE);

	private static final int COMPLETE = 1;

	private final String name;
	private final int varbitId;
	private final int completeValue;

	AchievementDiary(final String diaryName, final String tier, final int varbitId)
	{
		this(diaryName, tier, varbitId, COMPLETE);
	}

	AchievementDiary(final String diaryName, final String tier, final int varbitId, final int completeValue)
	{
		this.name = diaryName + " (" + tier + ")";
		this.varbitId = varbitId;
		this.completeValue = completeValue;
	}

	public String getName()
	{
		return name;
	}

	static List<String> completedNames(final IntUnaryOperator varbitValue)
	{
		final List<String> completed = new ArrayList<>();
		for (final AchievementDiary diary : values())
		{
			if (varbitValue.applyAsInt(diary.varbitId) >= diary.completeValue)
			{
				completed.add(diary.name);
			}
		}
		return completed;
	}

	static boolean tracksCompletion(final int varbitId)
	{
		for (final AchievementDiary diary : values())
		{
			if (diary.varbitId == varbitId)
			{
				return true;
			}
		}
		return false;
	}
}
