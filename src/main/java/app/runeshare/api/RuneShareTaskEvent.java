package app.runeshare.api;

import lombok.Builder;
import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;

import java.util.Map;

@Getter
@Setter
@Builder
public class RuneShareTaskEvent {
    @NonNull
    private Integer taskSessionId;

    private Integer attackXp;
    private Integer strengthXp;
    private Integer defenceXp;
    private Integer rangedXp;
    private Integer magicXp;
    private Integer hitpointsXp;
    private Integer slayerXp;

    private Map<String, Integer> skillsXp;
}
