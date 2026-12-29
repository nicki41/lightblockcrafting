package net.lightblockcrafting.command;

import org.junit.jupiter.api.Test;

import java.util.OptionalInt;

import static org.junit.jupiter.api.Assertions.assertEquals;

class LightBlockCommandTest {

    @Test
    void parsesOnlyNumbersInRange() {
        assertEquals(OptionalInt.of(0), LightBlockCommand.parse("0", 0, 15));
        assertEquals(OptionalInt.of(15), LightBlockCommand.parse("15", 0, 15));
        assertEquals(OptionalInt.empty(), LightBlockCommand.parse("16", 0, 15));
        assertEquals(OptionalInt.empty(), LightBlockCommand.parse("-1", 0, 15));
        assertEquals(OptionalInt.empty(), LightBlockCommand.parse("bright", 0, 15));
        assertEquals(OptionalInt.empty(), LightBlockCommand.parse("99999999999", 0, 15));
    }
}
