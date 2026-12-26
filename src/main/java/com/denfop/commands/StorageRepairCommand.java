package com.denfop.commands;

import com.denfop.Constants;
import com.denfop.api.storage.Controller;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.coordinates.BlockPosArgument;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.event.RegisterCommandsEvent;

@Mod.EventBusSubscriber(modid = Constants.MOD_ID)
public class StorageRepairCommand {
    @SubscribeEvent
    public static void registerCommands(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal("iu_storage_repair")
                .requires(source -> source.hasPermission(2))
                .then(Commands.argument("controller", BlockPosArgument.blockPos())
                        .then(Commands.literal("confirm").executes(context -> {
                            var source = context.getSource();
                            BlockPos pos = BlockPosArgument.getLoadedBlockPos(context, "controller");
                            if (!(source.getLevel().getBlockEntity(pos) instanceof Controller controller)
                                    || controller.getStorageNetwork() == null) {
                                source.sendFailure(Component.literal("No connected IU storage controller at "
                        + pos));
                                return 0;
            }
                            long released = controller.getStorageNetwork().repairOrphanedReservations();
                            if (released < 0) {
                                source.sendFailure(Component.literal("Cancel all active autocrafts first. Load and connect the entire network before repairing."));
                                return 0;
            }
                            source.sendSuccess(() -> Component.literal("Released " + released + " reserved item/fluid units. Physical contents unchanged."),
                    true);
                            return 1;
        }))));
    }
}
