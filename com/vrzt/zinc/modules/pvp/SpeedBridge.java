package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.BlockItem;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;

public class SpeedBridge extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> autoPlace = this.sgGeneral.add(((Builder)((Builder)new Builder().name("auto-place")).defaultValue(true)).build());
   private boolean isCrouchingForBridge = false;
   private int placeTimer = 0;

   public SpeedBridge() {
      super(ZincAddon.pvp, "speed-bridge", "Ninja bridge: 5 CPS max, strict block connection.");
   }

   public void onDeactivate() {
      if (this.mc.options != null) {
         this.mc.options.sneakKey.setPressed(false);
      }

      this.isCrouchingForBridge = false;
      this.placeTimer = 0;
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null) {
         if (this.mc.player.method_24828()) {
            if (!(this.mc.player.method_6047().getItem() instanceof BlockItem)) {
               if (this.isCrouchingForBridge) {
                  this.stopSneaking();
               }
            } else {
               BlockPos pos = BlockPos.ofFloored(this.mc.player.method_23317(), this.mc.player.method_23318() - 0.1, this.mc.player.method_23321());
               boolean overAir = this.mc.world.method_8320(pos).method_26215();
               if (overAir) {
                  this.mc.options.sneakKey.setPressed(true);
                  this.isCrouchingForBridge = true;
                  if ((Boolean)this.autoPlace.get() && this.placeTimer >= 4) {
                     HitResult hit = this.mc.crosshairTarget;
                     if (hit instanceof BlockHitResult blockHit && hit.getType() == Type.BLOCK) {
                        this.mc.interactionManager.interactBlock(this.mc.player, Hand.MAIN_HAND, blockHit);
                        this.mc.player.method_6104(Hand.MAIN_HAND);
                        this.placeTimer = 0;
                     }
                  }
               } else if (this.isCrouchingForBridge) {
                  this.stopSneaking();
                  this.isCrouchingForBridge = false;
               }

               if (this.placeTimer < 4) {
                  this.placeTimer++;
               }
            }
         }
      }
   }

   private void stopSneaking() {
      this.mc.options.sneakKey.setPressed(false);
   }
}
