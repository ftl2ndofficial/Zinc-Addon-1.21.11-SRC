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

public class SwordMaceWindChargeJump extends Module {
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final SettingGroup sgGeneral;
   private final Setting<Boolean> triggerOnUseKey;
   private final Setting<Boolean> triggerOnAttackKey;
   private final Setting<Keybind> customKey;
   private final Setting<Integer> returnSlot;
   private boolean prevActivated = false;
   private int stage = 0;

   public SwordMaceWindChargeJump() {
      super(
         ZincAddon.pvp,
         "sword-mace-wind-charge-jump",
         "While holding sword OR mace: on trigger press, swaps to wind charge, throws it + jumps, then swaps back to return slot."
      );
      this.sgGeneral = this.settings.getDefaultGroup();
      this.triggerOnUseKey = this.sgGeneral
         .add(
            ((Builder)((Builder)((Builder)new Builder().name("trigger-on-use-key")).description("Trigger on right-click (Use key) press.")).defaultValue(true))
               .build()
         );
      this.triggerOnAttackKey = this.sgGeneral
         .add(
            ((Builder)((Builder)((Builder)new Builder().name("trigger-on-attack-key")).description("Trigger on left-click (Attack key) press."))
                  .defaultValue(false))
               .build()
         );
      this.customKey = this.sgGeneral
         .add(
            ((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                        .name("custom-key"))
                     .description("Custom keybind to trigger wind charge + jump."))
                  .defaultValue(Keybind.none()))
               .build()
         );
      this.returnSlot = this.sgGeneral
         .add(
            ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("return-slot"))
                     .description("Hotbar slot to swap back to after the wind charge + jump (1-9). Usually your sword or mace slot."))
                  .defaultValue(1))
               .min(1)
               .max(9)
               .build()
         );
   }

   public void onActivate() {
      this.stage = 0;
      this.prevActivated = false;
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null && this.mc.options != null) {
         ItemStack mainHand = this.mc.player.method_6047();
         boolean useKeyPressed = (Boolean)this.triggerOnUseKey.get() && this.mc.options.useKey.isPressed();
         boolean attackKeyPressed = (Boolean)this.triggerOnAttackKey.get() && this.mc.options.attackKey.isPressed();
         boolean customKeyPressed = ((Keybind)this.customKey.get()).isPressed();
         boolean activationCondition = useKeyPressed || attackKeyPressed || customKeyPressed;
         boolean risingEdge = activationCondition && !this.prevActivated;
         this.prevActivated = activationCondition;
         if (this.stage == 1) {
            this.mc.options.useKey.setPressed(false);
            this.mc.options.jumpKey.setPressed(false);
            InvUtils.swap((Integer)this.returnSlot.get() - 1, false);
            this.stage = 0;
         }

         if (this.isSwordOrMace(mainHand)) {
            if (risingEdge) {
               int windChargeSlot = this.findWindChargeSlot();
               if (windChargeSlot != -1) {
                  InvUtils.swap(windChargeSlot, false);
                  this.mc.options.useKey.setPressed(true);
                  this.mc.options.jumpKey.setPressed(true);
                  this.stage = 1;
               }
            }
         }
      }
   }

   private boolean isSwordOrMace(ItemStack stack) {
      return stack.isOf(Items.WOODEN_SWORD)
         || stack.isOf(Items.STONE_SWORD)
         || stack.isOf(Items.IRON_SWORD)
         || stack.isOf(Items.GOLDEN_SWORD)
         || stack.isOf(Items.DIAMOND_SWORD)
         || stack.isOf(Items.NETHERITE_SWORD)
         || stack.isOf(Items.MACE);
   }

   private int findWindChargeSlot() {
      for (int i = 0; i < 9; i++) {
         ItemStack stack = this.mc.player.method_31548().method_5438(i);
         if (stack.isOf(Items.WIND_CHARGE)) {
            return i;
         }
      }

      return -1;
   }
}
