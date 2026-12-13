package app.runeshare.api;

import app.runeshare.WorldMapLocation;
import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

import javax.annotation.Nullable;
import java.util.List;

@Getter
@Setter
@Builder
public class StartTaskSession {
    private Integer npcRunescapeId;
    private Integer objectRunescapeId;
    private String menuOption;
    private boolean leagues;
    private String accountType;
    private Integer worldMapXCoordinate;
    private Integer worldMapYCoordinate;
    private Integer worldMapPlane;
    private List<Integer> backpackRunescapeItemIds;
    private List<Integer> equipmentRunescapeItemIds;

    public static StartTaskSessionBuilder at(@Nullable WorldMapLocation location) {
        final StartTaskSessionBuilder startTaskSessionBuilder = builder();
        if (location != null) {
            startTaskSessionBuilder
                    .worldMapXCoordinate(location.getX())
                    .worldMapYCoordinate(location.getY())
                    .worldMapPlane(location.getPlane());
        }
        return startTaskSessionBuilder;
    }
}
