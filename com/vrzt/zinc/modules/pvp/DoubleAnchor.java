package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.KeybindSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;

public class DoubleAnchor extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Keybind> activateKey = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("activate-key")).description("Key that starts double anchoring")).defaultValue(Keybind.fromKey(71)))
            .build()
      );
   private final Setting<Integer> switchDelay = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("switch-delay"))
                  .description("Ticks to wait before switching items."))
               .defaultValue(0))
            .min(0)
            .max(20)
            .sliderRange(0, 20)
            .build()
      );
   private final Setting<Integer> totemSlot = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("totem-slot"))
                  .description("Hotbar slot for totem (1-9)."))
               .defaultValue(1))
            .min(1)
            .max(9)
            .sliderRange(1, 9)
            .build()
      );
   private int delayCounter = 0;
   private int step = 0;
   private boolean isAnchoring = false;
   private boolean keyPressedLastTick = false;

   public DoubleAnchor() {
      super(ZincAddon.pvp, "double-anchor", "Automatically places 2 anchors");
   }

   public void onActivate() {
      this.resetState();
   }

   public void onDeactivate() {
      this.resetState();
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.interactionManager != null) {
         if (this.mc.currentScreen == null) {
            if (this.hasRequiredItems()) {
               boolean keyCurrentlyPressed = ((Keybind)this.activateKey.get()).isPressed();
               if (keyCurrentlyPressed && !this.keyPressedLastTick) {
                  this.isAnchoring = true;
               }

               this.keyPressedLastTick = keyCurrentlyPressed;
               if (this.isAnchoring) {
                  HitResult crosshairTarget = this.mc.crosshairTarget;
                  if (crosshairTarget instanceof BlockHitResult
                     && (
                        !(crosshairTarget instanceof BlockHitResult)
                           || this.mc.world.method_8320(((BlockHitResult)crosshairTarget).getBlockPos()).method_26204() != Blocks.AIR
                     )) {
                     if (this.delayCounter < (Integer)this.switchDelay.get()) {
                        this.delayCounter++;
                     } else {
                        BlockHitResult blockHit = (BlockHitResult)crosshairTarget;
                        switch (this.step) {
                           case 0:
                              this.swapToItem(Items.RESPAWN_ANCHOR);
                              break;
                           case 1:
                              this.mc.interactionManager.interactBlock(this.mc.player, Hand.MAIN_HAND, blockHit);
                              break;
                           case 2:
                              this.swapToItem(Items.GLOWSTONE);
                              break;
                           case 3:
                              this.mc.interactionManager.interactBlock(this.mc.player, Hand.MAIN_HAND, blockHit);
                              break;
                           case 4:
                              this.swapToItem(Items.RESPAWN_ANCHOR);
                              break;
                           case 5:
                              this.mc.interactionManager.interactBlock(this.mc.player, Hand.MAIN_HAND, blockHit);
                              this.mc.interactionManager.interactBlock(this.mc.player, Hand.MAIN_HAND, blockHit);
                              break;
                           case 6:
                              this.swapToItem(Items.GLOWSTONE);
                              break;
                           case 7:
                              this.mc.interactionManager.interactBlock(this.mc.player, Hand.MAIN_HAND, blockHit);
                              break;
                           case 8:
                              this.mc.player.method_31548().setSelectedSlot((Integer)this.totemSlot.get() - 1);
                              break;
                           case 9:
                              this.mc.interactionManager.interactBlock(this.mc.player, Hand.MAIN_HAND, blockHit);
                              break;
                           case 10:
                              this.isAnchoring = false;
                              this.step = 0;
                              this.resetState();
                              return;
                        }

                        this.step++;
                        this.delayCounter = 0;
                     }
                  } else {
                     this.isAnchoring = false;
                     this.resetState();
                  }
               }
            }
         }
      }
   }

   private boolean hasRequiredItems() {
      boolean hasAnchor = false;
      boolean hasGlowstone = false;

      for (int i = 0; i < 9; i++) {
         ItemStack stack = this.mc.player.method_31548().method_5438(i);
         if (stack.getItem() == Items.RESPAWN_ANCHOR) {
            hasAnchor = true;
         }

         if (stack.getItem() == Items.GLOWSTONE) {
            hasGlowstone = true;
         }
      }

      return hasAnchor && hasGlowstone;
   }

   private void swapToItem(Item item) {
      FindItemResult result = InvUtils.findInHotbar(new Item[]{item});
      if (result.found()) {
         this.mc.player.method_31548().setSelectedSlot(result.slot());
      }
   }

   private void resetState() {
      this.delayCounter = 0;
      this.step = 0;
      this.isAnchoring = false;
      this.keyPressedLastTick = false;
   }

   public boolean isAnchoringActive() {
      return this.isAnchoring;
   }
}
