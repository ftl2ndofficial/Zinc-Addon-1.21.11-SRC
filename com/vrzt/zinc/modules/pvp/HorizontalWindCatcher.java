package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.KeybindSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.Item;
import net.minecraft.item.Items;

public class HorizontalWindCatcher extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Keybind> activateKey = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("activate-key")).description("Key to trigger the flick launch.")).defaultValue(Keybind.fromKey(72)))
            .build()
      );
   private final Setting<Double> pearlPitch = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
               .name("pearl-pitch"))
            .defaultValue(-25.0)
            .min(-90.0)
            .max(90.0)
            .build()
      );
   private final Setting<Double> windPitch = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder().name("wind-pitch"))
            .defaultValue(-7.5)
            .min(-90.0)
            .max(90.0)
            .build()
      );
   private int prevSlot = -1;
   private int timer = 0;
   private boolean active = false;
   private boolean keyPressedLastTick = false;
   private HorizontalWindCatcher.Stage stage = HorizontalWindCatcher.Stage.IDLE;

   public HorizontalWindCatcher() {
      super(ZincAddon.pvp, "horizontal-wind-catcher", "Grim-bypass horizontal catcher (Fixed).");
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null) {
         boolean isPressed = ((Keybind)this.activateKey.get()).isPressed();
         if (isPressed && !this.keyPressedLastTick && this.mc.currentScreen == null) {
            this.startMacro();
         }

         this.keyPressedLastTick = isPressed;
         if (this.active) {
            switch (this.stage) {
               case THROW_PEARL:
                  int slot = this.findItem(Items.ENDER_PEARL);
                  if (slot != -1) {
                     this.mc.player.method_31548().setSelectedSlot(slot);
                     this.mc.player.method_36457(((Double)this.pearlPitch.get()).floatValue());
                     this.mc.options.useKey.setPressed(true);
                     this.stage = HorizontalWindCatcher.Stage.DELAY;
                     this.timer = 0;
                  } else {
                     this.reset();
                  }
                  break;
               case DELAY:
                  if (this.timer == 0) {
                     this.mc.options.useKey.setPressed(false);
                  }

                  if (this.timer >= 1) {
                     int slot = this.findItem(Items.WIND_CHARGE);
                     if (slot != -1) {
                        this.mc.player.method_31548().setSelectedSlot(slot);
                        this.mc.player.method_36457(((Double)this.windPitch.get()).floatValue());
                        this.stage = HorizontalWindCatcher.Stage.THROW_WIND;
                     } else {
                        this.reset();
                     }
                  }

                  this.timer++;
                  break;
               case THROW_WIND:
                  this.mc.options.useKey.setPressed(true);
                  this.stage = HorizontalWindCatcher.Stage.CLEANUP;
                  this.timer = 0;
                  break;
               case CLEANUP:
                  if (this.timer >= 1) {
                     this.mc.options.useKey.setPressed(false);
                     if (this.prevSlot != -1) {
                        this.mc.player.method_31548().setSelectedSlot(this.prevSlot);
                     }

                     this.reset();
                  }

                  this.timer++;
            }
         }
      }
   }

   private int findItem(Item item) {
      for (int i = 0; i < 9; i++) {
         if (this.mc.player.method_31548().method_5438(i).isOf(item)) {
            return i;
         }
      }

      return -1;
   }

   private void startMacro() {
      if (!this.active) {
         this.active = true;
         this.prevSlot = this.mc.player.method_31548().getSelectedSlot();
         this.stage = HorizontalWindCatcher.Stage.THROW_PEARL;
         this.timer = 0;
      }
   }

   private void reset() {
      this.active = false;
      this.stage = HorizontalWindCatcher.Stage.IDLE;
      if (this.mc.options != null) {
         this.mc.options.useKey.setPressed(false);
      }
   }

   private enum Stage {
      IDLE,
      THROW_PEARL,
      DELAY,
      THROW_WIND,
      CLEANUP;
   }
}
