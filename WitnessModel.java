package uk.aicompanion.core;

/**
 * Decides whether an NPC plausibly perceived an incident. Pure logic: the caller supplies measured
 * facts (distance, line of sight, ...). Nobody "magically knows": far or blind NPCs get NONE.
 */
public final class WitnessModel {
    public enum Perception { SEES, HEARS, NONE }

    public record Observer(boolean sameDimension, double distance, boolean lineOfSight,
                           boolean awakeAndActive, boolean canIdentifyActor) { }

    public static final double SIGHT_RANGE = 24.0;
    public static final double HEARING_RANGE = 12.0;

    private WitnessModel() { }

    public static Perception perceive(Observer o) {
        if (!o.sameDimension() || !o.awakeAndActive() || o.distance() < 0) return Perception.NONE;
        if (o.lineOfSight() && o.distance() <= SIGHT_RANGE) return Perception.SEES;
        if (o.distance() <= HEARING_RANGE) return Perception.HEARS;
        return Perception.NONE;
    }

    /** Only a witness who can name the attacker may treat it as a personal accusation. */
    public static boolean mayAccuse(Observer o) {
        return perceive(o) == Perception.SEES && o.canIdentifyActor();
    }

    /** Word-of-mouth delay in ticks: 2 s base + 1 s per 4 blocks between the two NPCs, capped. */
    public static int gossipDelayTicks(double distanceBetweenNpcs) {
        double t = 40 + Math.max(0, distanceBetweenNpcs) * 5;
        return (int) Math.min(t, 1200);
    }
}
