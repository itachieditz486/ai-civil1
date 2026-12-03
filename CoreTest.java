package uk.aicompanion.core;

import org.junit.jupiter.api.Test;
import java.util.Map;
import static org.junit.jupiter.api.Assertions.*;

class CoreTest {
    @Test void addressedEnglish() {
        ParsedCommand c = CommandParser.parse("Yassine, follow me");
        assertNotNull(c);
        assertEquals("Yassine", c.addressee());
        assertEquals(Intent.FOLLOW, c.intent());
        assertFalse(c.group());
    }
    @Test void addressedArabic() {
        ParsedCommand c = CommandParser.parse("ياسين، اتبعني");
        assertNotNull(c);
        assertEquals("ياسين", c.addressee());
        assertEquals(Intent.FOLLOW, c.intent());
    }
    @Test void stopBeatsFollow() {
        assertEquals(Intent.STOP, CommandParser.parse("Yassine, stop following me").intent());
        assertEquals(Intent.STOP, CommandParser.parse("ياسين، توقف").intent());
    }
    @Test void groupAddressees() {
        assertTrue(CommandParser.parse("My Great Army, prepare for battle").group());
        assertTrue(CommandParser.parse("جيشي، احرس").group());
        assertTrue(CommandParser.parse("My Empire, patrol the town").group());
    }
    @Test void ordinaryChatIsNotACommand() {
        assertNull(CommandParser.parse("hello everyone how are you"));
        assertNull(CommandParser.parse(null));
        assertNull(CommandParser.parse("x".repeat(400)));
    }
    @Test void unknownIntentGoesToModel() {
        assertEquals(Intent.UNKNOWN, CommandParser.parse("Yassine, how is the harvest?").intent());
    }
    @Test void validatorAcceptsRegistered() {
        assertTrue(ActionValidator.validate(Map.of("action", "follow")).ok());
        assertTrue(ActionValidator.validate(Map.of("action", "say", "say", "Hello")).ok());
    }
    @Test void validatorRejectsUnsafe() {
        assertFalse(ActionValidator.validate(Map.of("action", "run_command", "say", "/op me")).ok());
        assertFalse(ActionValidator.validate(Map.of("action", "say", "cmd", "x")).ok());
        assertFalse(ActionValidator.validate(Map.of("action", "say")).ok());
        assertFalse(ActionValidator.validate(Map.of()).ok());
        assertFalse(ActionValidator.validate(null).ok());
    }
    @Test void validatorClipsLongText() {
        var r = ActionValidator.validate(Map.of("action", "say", "say", "a".repeat(500)));
        assertEquals(ActionValidator.MAX_SAY, r.action().say().length());
    }
    @Test void witnessRules() {
        var near = new WitnessModel.Observer(true, 10, true, true, true);
        assertEquals(WitnessModel.Perception.SEES, WitnessModel.perceive(near));
        assertTrue(WitnessModel.mayAccuse(near));
        var behindWall = new WitnessModel.Observer(true, 8, false, true, true);
        assertEquals(WitnessModel.Perception.HEARS, WitnessModel.perceive(behindWall));
        assertFalse(WitnessModel.mayAccuse(behindWall));
        var far = new WitnessModel.Observer(true, 60, true, true, true);
        assertEquals(WitnessModel.Perception.NONE, WitnessModel.perceive(far));
        var otherDim = new WitnessModel.Observer(false, 2, true, true, true);
        assertEquals(WitnessModel.Perception.NONE, WitnessModel.perceive(otherDim));
        var asleep = new WitnessModel.Observer(true, 2, true, false, true);
        assertEquals(WitnessModel.Perception.NONE, WitnessModel.perceive(asleep));
        assertTrue(WitnessModel.gossipDelayTicks(40) > WitnessModel.gossipDelayTicks(4));
    }
    @Test void profilesDifferAndAreBounded() {
        NpcProfile a = NpcProfile.create("Yassine"), b = NpcProfile.create("General");
        assertNotEquals(a.boldness + "" + a.warmth + a.curiosity, b.boldness + "" + b.warmth + b.curiosity);
        for (int i = 0; i < 100; i++) a.remember("m" + i);
        assertEquals(NpcProfile.MAX_MEMORIES, a.memories.size());
        assertEquals("m99", a.memories.get(a.memories.size() - 1));
    }
}
