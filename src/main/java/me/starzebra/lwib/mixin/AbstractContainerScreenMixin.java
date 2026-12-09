package me.starzebra.lwib.mixin;

import me.starzebra.lwib.Lwib;
import me.starzebra.lwib.buttons.InventoryButton;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(AbstractContainerScreen.class)
public abstract class AbstractContainerScreenMixin extends Screen {

    @Shadow protected int leftPos;

    @Final
    @Shadow protected int imageWidth;

    @Shadow protected int topPos;

    @Final
    @Shadow protected int imageHeight;

    protected AbstractContainerScreenMixin(Component title) {
        super(title);
    }

    @Inject(method = "init", at = @At("RETURN"))
    private void lwib$initInvButtons(CallbackInfo io){
        AbstractContainerScreen<?> screenType = (AbstractContainerScreen<?>) (Object) this;
        if(Lwib.mc == null || Lwib.mc.player == null || Lwib.mc.player.isCreative()) return;

        for(InventoryButton invButton : Lwib.inventoryButtons){
            if(!(screenType instanceof InventoryScreen)){

                int trueY;

                if (invButton.isBottomAnchored()) {
                    trueY = (topPos + imageHeight + invButton.getOffsetY());
                } else {
                    trueY = (topPos + invButton.getOffsetY());
                }

                int trueX = (leftPos + invButton.getOffsetX());

                if (trueX >= this.leftPos
                        && trueX <= this.leftPos + this.imageWidth
                        && trueY >= this.topPos
                        && trueY <= this.topPos + this.imageHeight) {
                    continue; // Don't render buttons inside the player inventory when the screen isn't a player inventory
                }
            }


            this.addRenderableWidget(invButton);

        }
    }

    /* Need to intercept here because 26.4 added some weird slotgroups to empty space in the player inventory.
       Which took priority over Lwib's buttons because the slotgroups were added before the buttons to the containers children.
       Might make this behavior toggleable in the future.
     */
    @Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
    private void lwib$mouseClicked(MouseButtonEvent event, boolean doubleClick, CallbackInfoReturnable<Boolean> cir) {
        for (GuiEventListener child : this.children()) {
            if (child instanceof InventoryButton button
                    && button.isMouseOver(event.x(), event.y())
                    && button.mouseClicked(event, doubleClick)) {
                this.setFocused(button);
                cir.setReturnValue(true);
                return;
            }
        }
    }

}
