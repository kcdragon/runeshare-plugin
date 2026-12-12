package app.runeshare.api;

import lombok.Value;

import javax.annotation.Nullable;
import java.util.List;

@Value
public class PlannerProgressResponse {
    @Nullable
    Planner planner;

    @Nullable
    List<String> unknownQuests;

    @Nullable
    List<String> unknownSkills;

    @Value
    public static class Planner {
        @Nullable
        String url;
    }
}
