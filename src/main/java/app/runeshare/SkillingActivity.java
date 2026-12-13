package app.runeshare;

import app.runeshare.api.StartTaskSession;
import lombok.Value;

import javax.annotation.Nullable;

/**
 * A clicked target RuneShare recognised as a skilling activity, with the name
 * RuneShare gave it, such as "Woodcutting: Yew trees".
 */
@Value
public class SkillingActivity {
    ClickedTarget target;

    String name;

    public StartTaskSession toStartTaskSession(@Nullable WorldMapLocation location) {
        return StartTaskSession
                .at(location)
                .objectRunescapeId(target.getObjectRunescapeId())
                .npcRunescapeId(target.getNpcRunescapeId())
                .menuOption(target.getMenuOption())
                .build();
    }
}
