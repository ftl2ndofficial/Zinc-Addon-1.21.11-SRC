package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.ItemStack;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.ShulkerBoxScreenHandler;
import net.minecraft.screen.slot.SlotActionType;

public class ChestAndShulkerStealer extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> delay = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("steal-delay")).description("Delay in ticks between stealing items.")).defaultValue(4))
            .min(1)
            .sliderMax(20)
            .build()
      );
   private final Setting<Integer> clickDuration = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("click-duration")).description("Duration of virtual click in ticks.")).defaultValue(2))
            .min(1)
            .max(10)
            .build()
      );
   private final Setting<Boolean> verbose = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("verbose"))
                  .description("Show action messages in chat."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> simulateDrag = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("simulate-drag"))
                  .description("Simulate mouse drag animation."))
               .defaultValue(true))
            .build()
      );
   private int tickCounter = 0;
   private int currentSlot = 0;
   private boolean isDragging = false;
   private int dragTimer = 0;
   private int targetSlot = -1;
   private int dragSourceSlot = -1;
   private boolean wasLeftClickPressed = false;

   public ChestAndShulkerStealer() {
      super(ZincAddon.pvp, "chest-and-shulker-stealer", "Steals items from chests and shulkers using virtual mouse drag.");
   }

   public void onActivate() {
      this.resetState();
   }

   public void onDeactivate() {
      this.resetState();
      if (this.isDragging) {
         this.cancelDrag();
      }
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.currentScreen != null) {
         int containerSize = this.getContainerSize();
         if (containerSize == 0) {
            this.resetState();
         } else if (this.isDragging) {
            this.handleDragging(containerSize);
         } else if (++this.tickCounter >= Math.max(1, (Integer)this.delay.get())) {
            for (this.tickCounter = 0; this.currentSlot < containerSize; this.currentSlot++) {
               ItemStack stack = this.mc.player.field_7512.getSlot(this.currentSlot).getStack();
               if (!stack.isEmpty()) {
                  this.startDrag(this.currentSlot, stack);
                  return;
               }
            }

            this.currentSlot = 0;
         }
      } else {
         this.resetState();
      }
   }

   private void startDrag(int slot, ItemStack stack) {
      this.targetSlot = slot;
      this.dragSourceSlot = slot;
      this.isDragging = true;
      this.dragTimer = 0;
      if ((Boolean)this.verbose.get()) {
         this.info("Dragging from slot " + slot + ": " + stack.getName().getString(), new Object[0]);
      }
   }

   private void handleDragging(int containerSize) {
      this.dragTimer++;
      switch (this.dragTimer) {
         case 1:
            if ((Boolean)this.simulateDrag.get()) {
               this.pressLeftClick();
            }

            this.pickUpItem(this.dragSourceSlot);
            break;
         case 2:
            int playerSlot = this.findFirstEmptyPlayerSlot();
            if (playerSlot != -1) {
               this.placeItemInInventory(playerSlot);
            } else {
               this.cancelDrag();
               this.currentSlot++;
            }
            break;
         case 3:
            if ((Boolean)this.simulateDrag.get()) {
               this.releaseLeftClick();
            }

            this.currentSlot++;
            if (this.currentSlot >= containerSize) {
               this.currentSlot = 0;
            }

            this.resetDraggingState();
      }
   }

   private void pickUpItem(int slot) {
      if (this.mc.interactionManager != null && this.mc.player != null) {
         this.mc.interactionManager.clickSlot(this.mc.player.field_7512.syncId, slot, 0, SlotActionType.PICKUP, this.mc.player);
      }
   }

   private void placeItemInInventory(int playerSlot) {
      if (this.mc.interactionManager != null && this.mc.player != null) {
         this.mc.interactionManager.clickSlot(this.mc.player.field_7512.syncId, playerSlot, 0, SlotActionType.PICKUP, this.mc.player);
      }
   }

   private int findFirstEmptyPlayerSlot() {
      if (this.mc.player == null) {
         return -1;
      }

      int containerSize = this.getContainerSize();

      for (int i = containerSize; i < containerSize + 36; i++) {
         ItemStack stack = this.mc.player.field_7512.getSlot(i).getStack();
         if (stack.isEmpty()) {
            return i;
         }
      }

      return -1;
   }

   private void cancelDrag() {
      if (this.mc.interactionManager != null && this.mc.player != null) {
         this.mc.interactionManager.clickSlot(this.mc.player.field_7512.syncId, -999, 0, SlotActionType.PICKUP, this.mc.player);
         this.resetDraggingState();
      }
   }

   private void resetDraggingState() {
      this.isDragging = false;
      this.dragTimer = 0;
      this.targetSlot = -1;
      this.dragSourceSlot = -1;
      if ((Boolean)this.simulateDrag.get()) {
         this.releaseLeftClick();
      }
   }

   private void pressLeftClick() {
      if (this.mc.options != null && this.mc.options.attackKey != null) {
         this.wasLeftClickPressed = this.mc.options.attackKey.isPressed();
         this.mc.options.attackKey.setPressed(true);
      }
   }

   private void releaseLeftClick() {
      if (this.mc.options != null && this.mc.options.attackKey != null) {
         if (!this.wasLeftClickPressed) {
            this.mc.options.attackKey.setPressed(false);
         }
      }
   }

   private int getContainerSize() {
      if (this.mc.player.field_7512 instanceof ShulkerBoxScreenHandler) {
         return 27;
      } else {
         return this.mc.player.field_7512 instanceof GenericContainerScreenHandler handler ? handler.getInventory().size() : 0;
      }
   }

   private void resetState() {
      this.tickCounter = 0;
      this.currentSlot = 0;
      this.isDragging = false;
      this.dragTimer = 0;
      this.targetSlot = -1;
      this.dragSourceSlot = -1;
      if ((Boolean)this.simulateDrag.get()) {
         this.releaseLeftClick();
      }
   }
}
