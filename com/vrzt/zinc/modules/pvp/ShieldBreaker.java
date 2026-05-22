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
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.Hand;

public class ShieldBreaker extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> autoActivate = this.sgGeneral.add(((Builder)((Builder)new Builder().name("auto-activate")).defaultValue(true)).build());
   private final Setting<Integer> axeSlot = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                  .name("axe-slot"))
               .defaultValue(2))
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
   private ShieldBreaker.State state = ShieldBreaker.State.READY;
   private int timer = 0;

   public ShieldBreaker() {
      super(ZincAddon.pvp, "shield-breaker", "High priority shield disabling.");
   }

   public void onActivate() {
      this.state = ShieldBreaker.State.READY;
      this.timer = 0;
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null) {
         if (!this.mc.player.method_6115() && !this.mc.player.method_6039()) {
            if (this.timer > 0) {
               this.timer--;
            } else {
               switch (this.state) {
                  case READY:
                     if (!(Boolean)this.autoActivate.get() && !this.mc.options.attackKey.isPressed()) {
                        return;
                     }

                     PlayerEntity target = this.getTarget();
                     if (target != null && target.method_6039() && this.mc.player.method_24828()) {
                        InvUtils.swap((Integer)this.axeSlot.get() - 1, false);
                        this.mc.interactionManager.attackEntity(this.mc.player, target);
                        this.mc.player.method_6104(Hand.MAIN_HAND);
                        this.state = ShieldBreaker.State.BREAKING;
                        this.timer = 2;
                     }
                     break;
                  case BREAKING:
                     InvUtils.swap((Integer)this.returnSlot.get() - 1, false);
                     this.state = ShieldBreaker.State.COOLING;
                     this.timer = 5;
                     break;
                  case COOLING:
                     this.state = ShieldBreaker.State.READY;
               }
            }
         }
      }
   }

   private PlayerEntity getTarget() {
      return this.mc.targetedEntity instanceof PlayerEntity p && !Friends.get().isFriend(p) && p.method_5805() && this.mc.player.method_5739(p) <= 4.5
         ? p
         : null;
   }

   private enum State {
      READY,
      BREAKING,
      COOLING;
   }
}
