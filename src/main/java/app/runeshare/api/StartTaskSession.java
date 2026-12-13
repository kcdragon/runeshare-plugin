package app.runeshare.api;

import lombok.Builder;
import lombok.Getter;
import lombok.Setter;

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
}
