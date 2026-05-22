package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;

public class SwordAxePlaceCobweb extends Module {
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private boolean placing = false;
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> triggerOnUseKey = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("trigger-on-use-key")).description("Trigger with right-click (Use key).")).defaultValue(true))
            .build()
      );
   private final Setting<Boolean> triggerOnAttackKey = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("trigger-on-attack-key")).description("Trigger with left-click (Attack key).")).defaultValue(false))
            .build()
      );
   private final Setting<Keybind> customKey = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                     .name("custom-key"))
                  .description("Custom keybind to trigger cobweb placement."))
               .defaultValue(Keybind.none()))
            .build()
      );
   private final Setting<Integer> returnSlot = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("return-slot"))
                  .description("Hotbar slot to swap back to after placing cobweb (1-9). Usually your main sword/axe slot."))
               .defaultValue(1))
            .min(1)
            .max(9)
            .build()
      );

   public SwordAxePlaceCobweb() {
      super(
         ZincAddon.pvp,
         "sword-axe-place-cobweb",
         "While holding sword/axe: on trigger, swaps to cobweb, places it automatically, then swaps back to configured return slot."
      );
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null && this.mc.options != null) {
         if (!this.isSwordOrAxe(this.mc.player.method_6047())) {
            if (this.placing) {
               this.finishPlacing();
            }
         } else {
            boolean useKeyPressed = (Boolean)this.triggerOnUseKey.get() && this.mc.options.useKey.isPressed();
            boolean attackKeyPressed = (Boolean)this.triggerOnAttackKey.get() && this.mc.options.attackKey.isPressed();
            boolean customKeyPressed = ((Keybind)this.customKey.get()).isPressed();
            boolean activationCondition = useKeyPressed || attackKeyPressed || customKeyPressed;
            if (activationCondition && !this.placing) {
               int cobwebSlot = this.findCobwebSlot();
               if (cobwebSlot == -1) {
                  return;
               }

               this.placing = true;
               InvUtils.swap(cobwebSlot, false);
               this.mc.options.useKey.setPressed(true);
            }

            if (this.placing && !activationCondition) {
               this.finishPlacing();
            }
         }
      }
   }

   private void finishPlacing() {
      this.mc.options.useKey.setPressed(false);
      InvUtils.swap((Integer)this.returnSlot.get() - 1, false);
      this.placing = false;
   }

   private boolean isSwordOrAxe(ItemStack stack) {
      return stack.isOf(Items.WOODEN_SWORD)
         || stack.isOf(Items.STONE_SWORD)
         || stack.isOf(Items.IRON_SWORD)
         || stack.isOf(Items.GOLDEN_SWORD)
         || stack.isOf(Items.DIAMOND_SWORD)
         || stack.isOf(Items.NETHERITE_SWORD)
         || stack.isOf(Items.WOODEN_AXE)
         || stack.isOf(Items.STONE_AXE)
         || stack.isOf(Items.IRON_AXE)
         || stack.isOf(Items.GOLDEN_AXE)
         || stack.isOf(Items.DIAMOND_AXE)
         || stack.isOf(Items.NETHERITE_AXE);
   }

   private int findCobwebSlot() {
      for (int i = 0; i < 9; i++) {
         if (this.mc.player.method_31548().method_5438(i).isOf(Items.COBWEB)) {
            return i;
         }
      }

      return -1;
   }
}
