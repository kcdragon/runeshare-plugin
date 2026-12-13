package app.runeshare;

import app.runeshare.api.*;
import lombok.Getter;
import lombok.NonNull;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import net.runelite.api.WorldType;

import javax.annotation.Nullable;
import javax.swing.SwingUtilities;
import java.util.EnumSet;
import java.util.List;

/**
 * Sessions are started and stopped on the EDT, and responses from RuneShare are
 * handed back to the EDT before touching the session or calling the handlers
 * passed in. {@code running}, {@code skillingSession}, {@code sessionAccountHash} and {@code sessionXpProfile}
 * are also read by the client thread, hence volatile.
 */
@Slf4j
public class RuneShareSessionTracker {

    @NonNull
    private final RuneShareApi runeShareApi;

    @Getter
    private volatile boolean running = false;

    private Integer taskSessionId = null;

    /**
     * Whether the session was started from a skilling activity rather than a fight.
     */
    @Getter
    private volatile boolean skillingSession = false;

    /**
     * The account the session was started on, so XP from another character
     * logged in later is never sent to it.
     */
    @Getter
    private volatile long sessionAccountHash = -1;

    /**
     * The world types that keep their own XP the session was started on, so XP
     * from another progression on the same account, such as Leagues, is never
     * sent to it.
     */
    @Getter
    private volatile EnumSet<WorldType> sessionXpProfile = EnumSet.noneOf(WorldType.class);

    @Setter
    private volatile long accountHash = -1;

    @Setter
    private EnumSet<WorldType> worldTypes = null;

    @Setter
    private String accountType = null;

    @Setter
    private volatile List<Integer> backpackRunescapeItemIds = null;

    @Setter
    private volatile List<Integer> equipmentRunescapeItemIds = null;

    public RuneShareSessionTracker(RuneShareApi runeShareApi) {
        this.runeShareApi = runeShareApi;
    }

    public void start(final StartTaskSession startTaskSession, final boolean skilling, final StartTaskSessionResponseHandler startTaskSessionResponseHandler) {
        final long startingAccountHash = accountHash;
        final EnumSet<WorldType> startingXpProfile = PlayerAccount.xpProfile(worldTypes);
        startTaskSession.setAccountType(accountType);
        // worldTypes is populated from the client thread, which may not have run
        // yet when a session is started, in which case this is not Leagues.
        startTaskSession.setLeagues(PlayerAccount.isLeagues(worldTypes));
        startTaskSession.setBackpackRunescapeItemIds(backpackRunescapeItemIds);
        startTaskSession.setEquipmentRunescapeItemIds(equipmentRunescapeItemIds);
        runeShareApi.startTaskSession(startTaskSession, new StartTaskSessionResponseHandler() {
            @Override
            public void onSuccess(StartTaskSessionResponse startTaskSessionResponse) {
                SwingUtilities.invokeLater(() -> {
                    skillingSession = skilling;
                    sessionAccountHash = startingAccountHash;
                    sessionXpProfile = startingXpProfile;
                    taskSessionId = startTaskSessionResponse.getTaskSessionId();
                    running = true;
                    startTaskSessionResponseHandler.onSuccess(startTaskSessionResponse);
                });
            }

            @Override
            public void onFailure(String reason) {
                SwingUtilities.invokeLater(() -> startTaskSessionResponseHandler.onFailure(reason));
            }
        });
    }

    /**
     * @param xpSnapshot the XP read on the client thread, without the session id,
     *                   which only the EDT knows
     */
    public void sendXp(RuneShareTaskEvent.RuneShareTaskEventBuilder xpSnapshot) {
        if (!running) {
            return;
        }

        runeShareApi.createTaskEvent(xpSnapshot.taskSessionId(this.taskSessionId).build());
    }

    /**
     * Forgets the running session without telling RuneShare, for when the token
     * has been rejected and a stop request could never succeed.
     */
    public void abandon() {
        this.running = false;
        this.taskSessionId = null;
        this.skillingSession = false;
    }

    public void stop(StopTaskSessionResponseHandler stopTaskSessionResponseHandler) {
        this.running = false;
        this.skillingSession = false;

        final StopTaskSession stopTaskSession = StopTaskSession.builder().taskSessionId(this.taskSessionId).build();
        runeShareApi.stopTaskSession(stopTaskSession, new StopTaskSessionResponseHandler() {
            @Override
            public void onSuccess() {
                SwingUtilities.invokeLater(stopTaskSessionResponseHandler::onSuccess);
            }

            @Override
            public void onFailure(String reason) {
                SwingUtilities.invokeLater(() -> stopTaskSessionResponseHandler.onFailure(reason));
            }
        });
        this.taskSessionId = null;
    }
}
