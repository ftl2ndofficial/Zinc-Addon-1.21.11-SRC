package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Post;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.KeyBinding;
import net.minecraft.item.Items;

public class HoldHotbarTotem extends Module {
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private boolean wasHoldingTotem = true;
   private boolean needsToSwitch = false;
   private int targetSlot = -1;

   public HoldHotbarTotem() {
      super(ZincAddon.pvp, "hold-hotbar-totem", "After pop, switches held slot to first hotbar totem using key simulation.");
   }

   public void onActivate() {
      this.wasHoldingTotem = this.mc.player != null && this.mc.player.method_6079().isOf(Items.TOTEM_OF_UNDYING);
      this.needsToSwitch = false;
      this.targetSlot = -1;
   }

   public void onDeactivate() {
   }

   @EventHandler
   private void onTick(Post event) {
      if (this.mc.player != null && this.mc.interactionManager != null) {
         boolean holdingNow = this.mc.player.method_6079().isOf(Items.TOTEM_OF_UNDYING);
         if (this.wasHoldingTotem && !holdingNow) {
            int slot = this.findHotbarTotem();
            if (slot != -1) {
               this.targetSlot = slot;
               this.needsToSwitch = true;
            }
         }

         if (this.needsToSwitch) {
            this.switchSlot();
            this.needsToSwitch = false;
         }

         this.wasHoldingTotem = holdingNow;
      }
   }

   private void switchSlot() {
      if (this.mc.options != null && this.targetSlot != -1) {
         KeyBinding hotbarKey = this.getHotbarKey(this.targetSlot);
         if (hotbarKey != null) {
            hotbarKey.setPressed(true);
            hotbarKey.setPressed(false);
            if (this.mc.player != null) {
               this.mc.player.method_31548().setSelectedSlot(this.targetSlot);
            }
         }
      }
   }

   private KeyBinding getHotbarKey(int slot) {
      if (this.mc.options == null) {
         return null;
      }

      return switch (slot) {
         case 0 -> this.mc.options.hotbarKeys[0];
         case 1 -> this.mc.options.hotbarKeys[1];
         case 2 -> this.mc.options.hotbarKeys[2];
         case 3 -> this.mc.options.hotbarKeys[3];
         case 4 -> this.mc.options.hotbarKeys[4];
         case 5 -> this.mc.options.hotbarKeys[5];
         case 6 -> this.mc.options.hotbarKeys[6];
         case 7 -> this.mc.options.hotbarKeys[7];
         case 8 -> this.mc.options.hotbarKeys[8];
         default -> null;
      };
   }

   private int findHotbarTotem() {
      for (int i = 0; i < 9; i++) {
         if (this.mc.player.method_31548().method_5438(i).isOf(Items.TOTEM_OF_UNDYING)) {
            return i;
         }
      }

      return -1;
   }
}
