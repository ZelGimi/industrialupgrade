package com.denfop.api.energy.forgeenergy;

import net.neoforged.neoforge.transfer.energy.EnergyHandler;
import net.neoforged.neoforge.transfer.energy.EnergyHandlerUtil;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jetbrains.annotations.Nullable;

import java.util.function.DoubleConsumer;

public final class ForgeEnergyTransfer {

    private static final double FE_PER_IU = 4.0;

    private ForgeEnergyTransfer() {}

    public static double preview(@Nullable EnergyHandler handler, boolean insert) {
        if (handler == null) return 0;
        try (Transaction transaction = Transaction.openRoot()) {
            int amount = insert ? handler.insert(Integer.MAX_VALUE, transaction)
                    : handler.extract(Integer.MAX_VALUE, transaction);
            return amount / FE_PER_IU;
        }
    }

    public static double exchange(@Nullable EnergyHandler handler, double limit, boolean insert, DoubleConsumer counterpart) {
        int requested = toFe(limit);
        if (handler == null || requested == 0) return 0;
        try (Transaction transaction = Transaction.openRoot()) {
            int transferred = insert ? handler.insert(requested, transaction) : handler.extract(requested, transaction);
            if (transferred == 0) return 0;

            double transferredIu = transferred / FE_PER_IU;
            counterpart.accept(transferredIu);
            transaction.commit();
            return transferredIu;
        }
    }

    public static double move(@Nullable EnergyHandler source, @Nullable EnergyHandler target, double limit) {
        return EnergyHandlerUtil.move(source, target, toFe(limit), null) / FE_PER_IU;
    }

    private static int toFe(double amount) {
        return Math.max(0, (int) (amount * FE_PER_IU));
    }
}
