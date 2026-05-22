package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;

public class TapResetMacro extends Module {
   private final Setting<Boolean> sTap = this.settings
      .getDefaultGroup()
      .add(((Builder)((Builder)((Builder)new Builder().name("s-tap")).description("Briefly presses S after hitting a player.")).defaultValue(true)).build());
   private final Setting<Integer> tapDuration = this.settings
      .getDefaultGroup()
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("s-tap-duration"))
                     .description("How long to hold S after hitting a player (ms)."))
                  .defaultValue(100))
               .min(10)
               .max(500)
               .sliderMax(300)
               .visible(this.sTap::get))
            .build()
      );
   private final Setting<Boolean> wTap = this.settings
      .getDefaultGroup()
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("w-tap"))
                  .description("Briefly releases and re-presses W after hitting a player to reset sprint momentum."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> wTapDuration = this.settings
      .getDefaultGroup()
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("w-tap-duration"))
                     .description("The duration (ms) W is briefly released before being re-pressed."))
                  .defaultValue(100))
               .min(10)
               .max(500)
               .sliderMax(300)
               .visible(this.wTap::get))
            .build()
      );
   private long sTapReleaseTime = 0L;
   private boolean sTapActive = false;
   private long wTapRePressTime = 0L;
   private boolean wTapActive = false;

   public TapResetMacro() {
      super(ZincAddon.pvp, "tap-reset-macro", "Performs S-tap and/or W-tap after hitting a player.");
   }

   @EventHandler
   private void onAttack(AttackEntityEvent event) {
      if (event.entity instanceof PlayerEntity) {
         if ((Boolean)this.sTap.get()) {
            this.sTapReleaseTime = System.currentTimeMillis() + ((Integer)this.tapDuration.get()).intValue();
            this.sTapActive = true;
            this.mc.options.backKey.setPressed(true);
         }

         if ((Boolean)this.wTap.get() && this.mc.options.forwardKey.isPressed()) {
            this.wTapRePressTime = System.currentTimeMillis() + ((Integer)this.wTapDuration.get()).intValue();
            this.wTapActive = true;
            this.mc.options.forwardKey.setPressed(false);
         }
      }
   }

   @EventHandler
   private void onTickUpdate(Pre event) {
      long currentTime = System.currentTimeMillis();
      if (this.sTapActive && currentTime >= this.sTapReleaseTime) {
         this.mc.options.backKey.setPressed(false);
         this.sTapActive = false;
      }

      if (this.wTapActive && currentTime >= this.wTapRePressTime) {
         this.mc.options.forwardKey.setPressed(true);
         this.wTapActive = false;
      }
   }
}
