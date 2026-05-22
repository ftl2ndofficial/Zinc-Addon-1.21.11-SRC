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
import net.minecraft.util.Hand;

public class WindPearlMacro extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Keybind> activateKey = this.sgGeneral
      .add(((Builder)((Builder)new Builder().name("activate-key")).defaultValue(Keybind.fromKey(71))).build());
   private final Setting<Boolean> autoRotate = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                  .name("auto-rotate"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> windDelay = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("wind-delay"))
               .defaultValue(1))
            .min(1)
            .max(10)
            .build()
      );
   private int prevSlot = -1;
   private int timer = 0;
   private boolean active = false;
   private boolean keyPressedLastTick = false;
   private WindPearlMacro.Stage stage = WindPearlMacro.Stage.WAITING;

   public WindPearlMacro() {
      super(ZincAddon.pvp, "wind-pearl-macro", "Direct packet macro for instant pearl/wind combos.");
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.interactionManager != null) {
         boolean isPressed = ((Keybind)this.activateKey.get()).isPressed();
         if (isPressed && !this.keyPressedLastTick && this.mc.currentScreen == null) {
            this.startMacro();
         }

         this.keyPressedLastTick = isPressed;
         if (this.active) {
            switch (this.stage) {
               case THROW_PEARL:
                  int slotx = this.findItem(Items.ENDER_PEARL);
                  if (slotx != -1) {
                     this.mc.player.method_31548().setSelectedSlot(slotx);
                     if ((Boolean)this.autoRotate.get()) {
                        this.mc.player.method_36457(-90.0F);
                     }

                     this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND);
                     this.stage = WindPearlMacro.Stage.DELAY;
                     this.timer = 0;
                  } else {
                     this.resetMacro();
                  }
                  break;
               case DELAY:
                  if (this.timer >= (Integer)this.windDelay.get()) {
                     this.stage = WindPearlMacro.Stage.THROW_WIND;
                  }

                  this.timer++;
                  break;
               case THROW_WIND:
                  int slot = this.findItem(Items.WIND_CHARGE);
                  if (slot != -1) {
                     this.mc.player.method_31548().setSelectedSlot(slot);
                     if ((Boolean)this.autoRotate.get()) {
                        this.mc.player.method_36457(-90.0F);
                     }

                     this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND);
                     this.stage = WindPearlMacro.Stage.CLEANUP;
                     this.timer = 0;
                  } else {
                     this.resetMacro();
                  }
                  break;
               case CLEANUP:
                  if (this.timer >= 1) {
                     if (this.prevSlot != -1) {
                        this.mc.player.method_31548().setSelectedSlot(this.prevSlot);
                     }

                     this.resetMacro();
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
         this.stage = WindPearlMacro.Stage.THROW_PEARL;
         this.timer = 0;
      }
   }

   private void resetMacro() {
      this.active = false;
      this.stage = WindPearlMacro.Stage.WAITING;
   }

   private enum Stage {
      WAITING,
      THROW_PEARL,
      DELAY,
      THROW_WIND,
      CLEANUP;
   }
}
