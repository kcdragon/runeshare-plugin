package app.runeshare;

import app.runeshare.api.StartTaskSession;
import lombok.Value;
import net.runelite.api.Skill;

import javax.annotation.Nullable;

@Value
public class SkillingActivity {
    ClickedTarget target;

    Skill skill;

    public String describe() {
        final boolean optionPicksTheCatch = target.getNpcRunescapeId() != null;
        final String targetDescription = optionPicksTheCatch ? target.getName() + " (" + target.getMenuOption() + ")" : target.getName();
        return gerund() + ": " + targetDescription;
    }

    public StartTaskSession toStartTaskSession(@Nullable WorldMapLocation location) {
        return StartTaskSession
                .builder()
                .objectRunescapeId(target.getObjectRunescapeId())
                .npcRunescapeId(target.getNpcRunescapeId())
                .menuOption(target.getMenuOption())
                .worldMapXCoordinate(location == null ? null : location.getX())
                .worldMapYCoordinate(location == null ? null : location.getY())
                .worldMapPlane(location == null ? null : location.getPlane())
                .build();
    }

    private String gerund() {
        switch (skill) {
            case WOODCUTTING:
                return "Chopping";
            case MINING:
                return "Mining";
            case FISHING:
                return "Fishing";
            default:
                return skill.getName();
        }
    }
}
