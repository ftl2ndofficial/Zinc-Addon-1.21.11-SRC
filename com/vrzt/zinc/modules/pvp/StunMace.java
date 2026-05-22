package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;

public class StunMace extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> autoActivate = this.sgGeneral.add(((Builder)((Builder)new Builder().name("auto-activate")).defaultValue(true)).build());
   private final Setting<Boolean> shieldOnly = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("shield-only")).description("Only triggers the stun if the target is blocking.")).defaultValue(false))
            .build()
      );
   private final Setting<Integer> axeSlot = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("axe-slot"))
               .defaultValue(2))
            .min(1)
            .max(9)
            .build()
      );
   private final Setting<Integer> maceSlot = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("mace-slot"))
               .defaultValue(3))
            .min(1)
            .max(9)
            .build()
      );
   private final Setting<Integer> returnSlot = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("return-slot"))
               .defaultValue(1))
            .min(1)
            .max(9)
            .build()
      );
   private final Setting<Double> minFall = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
               .name("min-fall-dist"))
            .defaultValue(1.5)
            .build()
      );
   private final MinecraftClient mc = MinecraftClient.getInstance();
   public StunMace.ComboState state = StunMace.ComboState.READY;
   private int timer = 0;
   private PlayerEntity target = null;

   public StunMace() {
      super(ZincAddon.pvp, "stunmace", "HT3 Tiered Mace: Optimized for Wind Charge/Pearl drops.");
   }

   public void onActivate() {
      this.reset();
   }

   private void reset() {
      this.state = StunMace.ComboState.READY;
      this.timer = 0;
      this.target = null;
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null) {
         if (this.timer > 0) {
            this.timer--;
         } else {
            switch (this.state) {
               case READY:
                  if (!(Boolean)this.autoActivate.get() && !this.mc.options.attackKey.isPressed()) {
                     return;
                  }

                  this.target = this.getTarget();
                  if (this.target != null && this.mc.player.field_6017 >= (Double)this.minFall.get() && !this.mc.player.method_24828()) {
                     if ((Boolean)this.shieldOnly.get() && !this.target.method_6039()) {
                        return;
                     }

                     this.doSwap((Integer)this.axeSlot.get());
                     this.doAttack(this.target);
                     this.state = StunMace.ComboState.STUNNING;
                     this.timer = 0;
                  }
                  break;
               case STUNNING:
                  if (this.target == null || !this.target.method_5805()) {
                     this.state = StunMace.ComboState.COOLING;
                     return;
                  }

                  this.doSwap((Integer)this.maceSlot.get());
                  this.doAttack(this.target);
                  this.state = StunMace.ComboState.SMASHING;
                  this.timer = 0;
                  break;
               case SMASHING:
                  this.doSwap((Integer)this.returnSlot.get());
                  this.state = StunMace.ComboState.COOLING;
                  this.timer = 2;
                  break;
               case COOLING:
                  this.reset();
            }
         }
      }
   }

   private void doSwap(int slot) {
      InvUtils.swap(slot - 1, false);
   }

   private void doAttack(PlayerEntity e) {
      if (this.mc.interactionManager != null) {
         this.mc.interactionManager.attackEntity(this.mc.player, e);
         this.mc.player.method_6104(Hand.MAIN_HAND);
      }
   }

   private PlayerEntity getTarget() {
      return this.mc.targetedEntity instanceof PlayerEntity p && !Friends.get().isFriend(p) && p.method_5805() && this.mc.player.method_5739(p) <= 6.0F
         ? p
         : null;
   }

   public enum ComboState {
      READY,
      STUNNING,
      SMASHING,
      COOLING;
   }
}
