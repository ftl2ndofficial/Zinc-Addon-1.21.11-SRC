package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

public class ElytraSwap extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> chatFeedback = this.sgGeneral.add(((Builder)((Builder)new Builder().name("chat-feedback")).defaultValue(true)).build());
   private final Setting<Boolean> restoreSlot = this.sgGeneral.add(((Builder)((Builder)new Builder().name("restore-slot")).defaultValue(true)).build());
   private final Setting<Integer> equipDelay = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("equip-delay"))
               .defaultValue(1))
            .min(0)
            .max(10)
            .build()
      );
   private int tickCounter = 0;
   private int previousSlot = -1;
   private int targetSlot = -1;
   private ElytraSwap.State state = ElytraSwap.State.IDLE;

   public ElytraSwap() {
      super(ZincAddon.pvp, "elytra-swap", "Quickly equip elytra or chestplate using input simulation.");
   }

   public void onActivate() {
      if (this.mc.player == null) {
         this.toggle();
      } else {
         this.previousSlot = this.mc.player.method_31548().getSelectedSlot();
         this.state = ElytraSwap.State.FINDING_SLOT;
         this.tickCounter = 0;
      }
   }

   public void onDeactivate() {
      this.releaseKeys();
      this.state = ElytraSwap.State.IDLE;
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.options != null) {
         switch (this.state) {
            case FINDING_SLOT:
               this.targetSlot = this.findTargetSlot();
               if (this.targetSlot == -1) {
                  if ((Boolean)this.chatFeedback.get()) {
                     this.error("No elytra or chestplate found!", new Object[0]);
                  }

                  this.toggle();
                  return;
               }

               this.state = ElytraSwap.State.SWAPPING;
               break;
            case SWAPPING:
               this.simulateHotbar(this.targetSlot);
               this.tickCounter = 0;
               this.state = ElytraSwap.State.WAITING;
               break;
            case WAITING:
               this.tickCounter++;
               if (this.tickCounter >= (Integer)this.equipDelay.get()) {
                  this.tickCounter = 0;
                  this.state = ElytraSwap.State.RIGHT_CLICKING;
               }
               break;
            case RIGHT_CLICKING:
               this.mc.options.useKey.setPressed(true);
               KeyBinding.onKeyPressed(this.mc.options.useKey.getDefaultKey());
               this.mc.player.method_6104(Hand.MAIN_HAND);
               this.state = ElytraSwap.State.RESTORING;
               break;
            case RESTORING:
               this.mc.options.useKey.setPressed(false);
               if ((Boolean)this.restoreSlot.get() && this.previousSlot != -1) {
                  this.simulateHotbar(this.previousSlot);
               }

               this.state = ElytraSwap.State.COMPLETE;
               break;
            case COMPLETE:
               if ((Boolean)this.chatFeedback.get()) {
                  this.info("Equipped.", new Object[0]);
               }

               this.toggle();
         }
      }
   }

   private void simulateHotbar(int slot) {
      if (slot >= 0 && slot <= 8) {
         for (KeyBinding key : this.mc.options.hotbarKeys) {
            key.setPressed(false);
         }

         KeyBinding targetKey = this.mc.options.hotbarKeys[slot];
         targetKey.setPressed(true);
         KeyBinding.onKeyPressed(targetKey.getDefaultKey());
         this.mc.player.method_31548().setSelectedSlot(slot);
         targetKey.setPressed(false);
      }
   }

   private void releaseKeys() {
      if (this.mc.options != null) {
         this.mc.options.useKey.setPressed(false);

         for (KeyBinding key : this.mc.options.hotbarKeys) {
            key.setPressed(false);
         }
      }
   }

   private int findTargetSlot() {
      for (int i = 0; i < 9; i++) {
         ItemStack stack = this.mc.player.method_31548().method_5438(i);
         if (!stack.isEmpty() && (stack.isOf(Items.ELYTRA) || this.isChestplate(stack))) {
            return i;
         }
      }

      return -1;
   }

   private boolean isChestplate(ItemStack stack) {
      return stack.isOf(Items.LEATHER_CHESTPLATE)
         || stack.isOf(Items.IRON_CHESTPLATE)
         || stack.isOf(Items.GOLDEN_CHESTPLATE)
         || stack.isOf(Items.DIAMOND_CHESTPLATE)
         || stack.isOf(Items.NETHERITE_CHESTPLATE)
         || stack.isOf(Items.CHAINMAIL_CHESTPLATE);
   }

   private enum State {
      IDLE,
      FINDING_SLOT,
      SWAPPING,
      WAITING,
      RIGHT_CLICKING,
      RESTORING,
      COMPLETE;
   }
}
