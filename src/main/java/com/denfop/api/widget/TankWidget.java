package com.denfop.api.widget;

import com.denfop.api.transfer.MachineFluidTank;
import com.denfop.blockentity.base.BlockEntityBase;
import com.denfop.componets.ComponentBioFuelEnergy;
import com.denfop.componets.ComponentSteamEnergy;
import com.denfop.componets.Fluids;
import com.denfop.items.ItemPipette;
import com.denfop.network.packet.PacketDrainFluidPipette;
import com.denfop.screen.ScreenAdvCokeOven;
import com.denfop.screen.ScreenBlastFurnace;
import com.denfop.screen.ScreenCokeOven;
import com.denfop.screen.ScreenIndustrialUpgrade;
import com.denfop.utils.KeyboardIU;
import com.denfop.utils.Localization;
import com.denfop.utils.ModUtils;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.renderer.texture.MissingTextureAtlasSprite;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.material.Fluid;
import com.denfop.client.fluid.FluidAppearance;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;

import java.util.List;

public class TankWidget extends ScreenWidget {


    public static final int v = 100;
    protected final MachineFluidTank tank;

    public TankWidget(ScreenIndustrialUpgrade<?> gui, int x, int y, int width, int height, MachineFluidTank tank) {
        super(gui, x, y, width, height);
        if (tank == null) {
            throw new NullPointerException("null tank");
        } else {
            this.tank = tank;
        }
    }

    public static TankWidget createNormal(ScreenIndustrialUpgrade<?> gui, int x, int y, MachineFluidTank tank) {
        return new TankWidget(gui, x, y, 20, 55, tank);
    }


    public static TextureAtlasSprite getSafeFluidSprite(FluidStack stack) {
        FluidStack copy = stack.copy();
        FluidAppearance ext = FluidAppearance.of(copy.getFluid());

        Identifier rl = ext.stillTexture();
        if (rl == null) {
            rl = ext.stillTexture();
        }
        if (rl == null) {
            rl = MissingTextureAtlasSprite.getLocation();
        }

        return getBlockTextureMap().getSprite(rl);
    }

    @Override
    public boolean onMouseClick(int mouseX, int mouseY, MouseButton button) {
        if (this.visible() && this.contains(mouseX, mouseY) && !this.tank.getFluid().isEmpty() && this.tank instanceof Fluids.InternalFluidTank fluidTank && Minecraft.getInstance().player.containerMenu.getCarried().getItem() instanceof ItemPipette) {
            BlockEntityBase block = (BlockEntityBase) this.gui.container.base;
            ComponentSteamEnergy steamEnergy = block.getComp(ComponentSteamEnergy.class);
            ComponentBioFuelEnergy bioEnergy = block.getComp(ComponentBioFuelEnergy.class);
            if (steamEnergy != null && !steamEnergy.getFluidTank().getFluid().isEmpty() && steamEnergy.getFluidTank().getFluid().getAmount() == this.tank.getFluid().getAmount() && FluidStack.isSameFluid(steamEnergy.getFluidTank().getFluid(), this.tank.getFluid()))
                return false;
            if (bioEnergy != null && !bioEnergy.getFluidTank().getFluid().isEmpty() && bioEnergy.getFluidTank().getFluid().getAmount() == this.tank.getFluid().getAmount() && FluidStack.isSameFluid(bioEnergy.getFluidTank().getFluid(), this.tank.getFluid()))
                return false;
            if (this.gui instanceof ScreenBlastFurnace<?> || this.gui instanceof ScreenCokeOven<?> || gui instanceof ScreenAdvCokeOven<?>)
                return false;
            ItemStack carried = Minecraft.getInstance().player.containerMenu.getCarried();
            var handler = ItemAccess.forStack(carried).oneByOne().getCapability(Capabilities.Fluid.ITEM);
            FluidResource resource = FluidResource.of(fluidTank.getFluid());
            if (handler != null && (handler.getResource(0).isEmpty() || handler.getResource(0).equals(resource))) {
                int remaining = handler.getCapacityAsInt(0, resource) - handler.getAmountAsInt(0);
                int amount = Math.min(fluidTank.getFluidAmount(), remaining);
                if (amount > 0) {
                    this.getGui().getMinecraft().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, 1.0F));
                    new PacketDrainFluidPipette(block, fluidTank.getIdentifier(), amount);
                }
            }
        }
        return super.onMouseClick(mouseX, mouseY, button);
    }

    public void drawBackground(GuiGraphicsExtractor poseStack, int mouseX, int mouseY) {
        bindCommonTexture();
        FluidStack fs = this.tank.getFluid();
        if (!fs.isEmpty() && fs.getAmount() > 0) {
            this.gui.drawTexturedModalRect(poseStack,
                    mouseX + this.x,
                    mouseY + this.y,
                    70,
                    100,
                    this.width,
                    this.height
            );

            int fluidX = this.x;
            int fluidY = this.y;
            int fluidWidth = this.width;
            int fluidHeight = this.height;
            fluidX += 4;
            fluidY += 4;
            fluidWidth = 12;
            fluidHeight = 47;

            Fluid fluid = fs.getFluid();

            FluidAppearance extensions = FluidAppearance.of(fluid);
            TextureAtlasSprite sprite = getSafeFluidSprite(fs);
            int color = extensions.tint();
            double renderHeight = (double) fluidHeight * ModUtils.limit(
                    (double) fs.getAmount() / (double) this.tank.getCapacity(),
                    0.0D,
                    1.0D
            );
            bindBlockTexture();
            this.gui.drawSprite(poseStack,
                    mouseX + fluidX,
                    mouseY + (double) (fluidY + fluidHeight) - renderHeight,
                    fluidWidth,
                    renderHeight,
                    sprite,
                    color,
                    1.0D,
                    false,
                    true
            );
            bindCommonTexture();
            int gaugeX = this.x;
            int gaugeY = this.y;


            this.gui.drawTexturedModalRect(poseStack, mouseX + gaugeX, mouseY + gaugeY, 38, 100, 20, 55);
        } else {
            this.gui.drawTexturedModalRect(poseStack,
                    mouseX + this.x,
                    mouseY + this.y,
                    70,
                    100,
                    this.width,
                    this.height
            );
        }

    }

    protected List<String> getToolTip() {
        List<String> ret = super.getToolTip();
        FluidStack fs = this.tank.getFluid();
        boolean canViewFluids = this.tank instanceof Fluids.InternalFluidTank availableTank
                && !availableTank.getFluidList().isEmpty();
        boolean showFluids = canViewFluids && KeyboardIU.isKeyDown(InputConstants.KEY_LSHIFT);
        if (showFluids) {
            if (this.tank instanceof Fluids.InternalFluidTank) {
                Fluids.InternalFluidTank tank1 = (Fluids.InternalFluidTank) this.tank;
                ret.add(Localization.translate("iu.tank.fluids"));
                ret.addAll(tank1.getFluidList());
            }
        } else if (!fs.isEmpty() && fs.getAmount() > 0) {
            Fluid fluid = fs.getFluid();
            if (fluid != null) {
                ret.add(Localization.translate(fs.getFluid().getFluidType().getDescriptionId()) + ": " + fs.getAmount() + " " + Localization.translate("iu.generic.text.mb"));
            } else {
                ret.add(Localization.translate("iu.tooltip.fluid.invalid"));
            }
        } else {
            ret.add(Localization.translate("iu.generic.text.empty"));
        }

        if (canViewFluids && !showFluids) {
            ret.add(Localization.translate("iu.tank.fluids.shift"));
        }
        return ret;
    }

    public enum TankGuiStyle {
        Normal(true, true, false),
        Borderless(false, true, false),
        BorderlessMirrored(false, true, true),
        Plain(false, false, false);

        public final boolean withBorder;
        public final boolean withGauge;
        public final boolean mirrorGauge;

        TankGuiStyle(boolean withBorder, boolean withGauge, boolean mirrorGauge) {
            this.withBorder = withBorder;
            this.withGauge = withGauge;
            this.mirrorGauge = mirrorGauge;
        }
    }

}
