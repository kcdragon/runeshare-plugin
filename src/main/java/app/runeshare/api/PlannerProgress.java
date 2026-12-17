package app.runeshare.api;

import lombok.Builder;
import lombok.Value;

import javax.annotation.Nullable;
import java.util.List;
import java.util.Map;

/**
 * The whole current state of one character, as {@code POST /api/planner_progress}
 * takes it. Gson leaves out null fields, so no league means the standard planner.
 */
@Value
@Builder
public class PlannerProgress {
    String characterName;

    @Nullable
    String accountType;

    @Nullable
    String leagueName;

    List<String> completedQuests;

    List<String> completedDiaries;

    Map<String, Integer> levels;
}
