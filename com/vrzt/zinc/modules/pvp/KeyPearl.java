package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.KeybindSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;

public class KeyPearl extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Keybind> activateKey = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("activate-key")).description("The key to throw the pearl.")).defaultValue(Keybind.fromKey(71)))
            .build()
      );
   private final Setting<Integer> delay = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("delay"))
                  .description("Delay before throwing pearl (ticks)."))
               .defaultValue(0))
            .min(0)
            .sliderMax(20)
            .build()
      );
   private final Setting<Boolean> switchBack = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("switch-back"))
                  .description("Switch back to previous slot after throwing."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> switchDelay = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("switch-delay"))
                  .description("Delay after throwing before switching back (ticks)."))
               .defaultValue(0))
            .min(0)
            .sliderMax(20)
            .build()
      );
   private int prevSlot = -1;
   private int delayCounter = 0;
   private int switchCounter = 0;
   private boolean throwing = false;
   private boolean keyPressedLastTick = false;

   public KeyPearl() {
      super(ZincAddon.pvp, "key-pearl", "Switches to an ender pearl and throws it when you press the bind.");
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.interactionManager != null) {
         boolean keyCurrentlyPressed = ((Keybind)this.activateKey.get()).isPressed();
         if (keyCurrentlyPressed && !this.keyPressedLastTick && this.mc.currentScreen == null) {
            this.throwPearl();
         }

         this.keyPressedLastTick = keyCurrentlyPressed;
         if (this.throwing) {
            if (this.delayCounter < (Integer)this.delay.get()) {
               this.delayCounter++;
               return;
            }

            if (this.mc.player.method_6047().getItem() == Items.ENDER_PEARL) {
               this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND);
               this.mc.player.method_6104(Hand.MAIN_HAND);
            }

            if ((Boolean)this.switchBack.get()) {
               if (this.switchCounter < (Integer)this.switchDelay.get()) {
                  this.switchCounter++;
                  return;
               }

               if (this.prevSlot != -1) {
                  this.mc.player.method_31548().setSelectedSlot(this.prevSlot);
               }
            }

            this.reset();
         }
      }
   }

   private void throwPearl() {
      if (this.mc.player != null) {
         this.prevSlot = this.mc.player.method_31548().getSelectedSlot();

         for (int i = 0; i < 9; i++) {
            if (this.mc.player.method_31548().method_5438(i).getItem() == Items.ENDER_PEARL) {
               this.mc.player.method_31548().setSelectedSlot(i);
               this.throwing = true;
               this.delayCounter = 0;
               this.switchCounter = 0;
               break;
            }
         }
      }
   }

   private void reset() {
      this.throwing = false;
      this.delayCounter = 0;
      this.switchCounter = 0;
      this.prevSlot = -1;
   }
}
