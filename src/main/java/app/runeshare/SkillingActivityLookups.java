package app.runeshare;

import lombok.Value;

import javax.annotation.Nullable;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;
import java.util.function.LongSupplier;

/**
 * Asks RuneShare whether a clicked target, with the skill that just gained XP,
 * is a skilling activity, and remembers the answer so the same target isn't
 * asked about on every XP drop. Known activities are remembered for as long
 * as the plugin runs. Unknown ones are asked about again after
 * {@link #RECHECK_UNKNOWN_AFTER_MS}, so activities added on RuneShare show up
 * without a restart. Failed requests are forgotten, so the next XP gain retries.
 * While a request is out, a newer lookup for the same target and skill takes
 * over its answer, so the answer goes to the latest caller.
 */
public class SkillingActivityLookups {
    public static final long RECHECK_UNKNOWN_AFTER_MS = 10 * 60 * 1000;

    public interface Fetcher {
        void fetch(ClickedTarget target, String skillName, Answer answer);
    }

    public interface Answer {
        void found(String activityName);

        void unknown();

        void failed();
    }

    @Value
    private static class Key {
        ClickedTarget target;
        String skillName;
    }

    @Value
    private static class Entry {
        @Nullable
        String activityName;

        boolean pending;

        long unknownSinceMs;
    }

    private final Fetcher fetcher;

    private final LongSupplier clockMs;

    private final Map<Key, Entry> entries = new ConcurrentHashMap<>();

    private final Map<Key, Consumer<SkillingActivity>> waitingForAnswer = new ConcurrentHashMap<>();

    public SkillingActivityLookups(Fetcher fetcher, LongSupplier clockMs) {
        this.fetcher = fetcher;
        this.clockMs = clockMs;
    }

    /**
     * Calls onFound with the activity when RuneShare knows it, straight away if
     * it's already remembered, otherwise on the thread the response arrives on.
     */
    public void lookUp(ClickedTarget target, String skillName, Consumer<SkillingActivity> onFound) {
        final Key key = new Key(target, skillName);
        final Entry entry = entries.get(key);
        if (entry != null && entry.getActivityName() != null) {
            onFound.accept(new SkillingActivity(target, entry.getActivityName()));
            return;
        }

        if (entry != null && entry.isPending()) {
            waitingForAnswer.put(key, onFound);
            return;
        }

        final boolean askedRecently = entry != null && clockMs.getAsLong() - entry.getUnknownSinceMs() < RECHECK_UNKNOWN_AFTER_MS;
        if (askedRecently) {
            return;
        }

        entries.put(key, new Entry(null, true, 0));
        waitingForAnswer.put(key, onFound);
        fetcher.fetch(target, skillName, new Answer() {
            @Override
            public void found(String activityName) {
                entries.put(key, new Entry(activityName, false, 0));
                final Consumer<SkillingActivity> latestCaller = waitingForAnswer.remove(key);
                if (latestCaller != null) {
                    latestCaller.accept(new SkillingActivity(target, activityName));
                }
            }

            @Override
            public void unknown() {
                entries.put(key, new Entry(null, false, clockMs.getAsLong()));
                waitingForAnswer.remove(key);
            }

            @Override
            public void failed() {
                entries.remove(key);
                waitingForAnswer.remove(key);
            }
        });
    }
}
