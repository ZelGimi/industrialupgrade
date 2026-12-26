package com.denfop.api.energy.forgeenergy;

import net.neoforged.neoforge.transfer.energy.SimpleEnergyHandler;
import org.junit.jupiter.api.Test;

import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

class ForgeEnergyTransferTest {

    @Test
    void previewLeavesStoredEnergyAndReportsActualRate() {
        var handler = new SimpleEnergyHandler(1_000, 60, 40, 950);
        assertEquals(12.5, ForgeEnergyTransfer.preview(handler, true));
        assertEquals(10.0, ForgeEnergyTransfer.preview(handler, false));
        assertEquals(950, handler.getAmountAsInt());
    }

    @Test
    void chargesCounterpartOnlyForTheEnergyActuallyAccepted() {
        var handler = new SimpleEnergyHandler(100, 400, 400, 97);
        var received = new AtomicReference<Double>();
        assertEquals(0.75, ForgeEnergyTransfer.exchange(handler, 42, true, received::set));
        assertEquals(0.75, received.get());
        assertEquals(100, handler.getAmountAsInt());

        assertEquals(0.0, ForgeEnergyTransfer.exchange(handler, 3, true,
                value -> fail("Full handler reported a transfer")));
    }

    @Test
    void rollsBackHandlerIfCounterpartFails() {
        var handler = new SimpleEnergyHandler(80, 80, 80, 40);
        assertThrows(IllegalStateException.class, () -> ForgeEnergyTransfer.exchange(handler, 1.75, false,
                value -> { throw new IllegalStateException("Counterpart refused delivery"); }));
        assertEquals(40, handler.getAmountAsInt());
    }

    @Test
    void limitsExternalTransferToWholeFeAndConservesBothBalances() {
        var source = new SimpleEnergyHandler(1_000, 100, 100, 600);
        var destination = new SimpleEnergyHandler(1_000, 100, 100, 998);
        assertEquals(0.0, ForgeEnergyTransfer.move(source, destination, 0.24));
        assertEquals(0.5, ForgeEnergyTransfer.move(source, destination, 10));
        assertEquals(598, source.getAmountAsInt());
        assertEquals(1_000, destination.getAmountAsInt());
    }
}
