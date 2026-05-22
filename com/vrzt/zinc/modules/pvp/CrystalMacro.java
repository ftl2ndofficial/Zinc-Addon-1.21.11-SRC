package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.packets.PacketEvent.Receive;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.UpdateSelectedSlotC2SPacket;
import net.minecraft.network.packet.s2c.play.EntityStatusS2CPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;

public class CrystalMacro extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgPause = this.settings.createGroup("Pause & Switch");
   private final Setting<Boolean> stopOnKill = this.sgPause.add(((Builder)((Builder)new Builder().name("stop-on-kill")).defaultValue(true)).build());
   private final Setting<Integer> pauseTime = this.sgPause
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("pause-time-ms"))
                  .defaultValue(500))
               .min(0)
               .sliderMax(5000)
               .visible(this.stopOnKill::get))
            .build()
      );
   private final Setting<Boolean> autoSwitch = this.sgPause.add(((Builder)((Builder)new Builder().name("switch-after-kill")).defaultValue(true)).build());
   private final Setting<Integer> switchSlot = this.sgPause
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("switch-slot"))
                  .defaultValue(1))
               .min(1)
               .max(9)
               .sliderMax(9)
               .visible(this.autoSwitch::get))
            .build()
      );
   private long resumeTime;
   private boolean isPaused;

   public CrystalMacro() {
      super(ZincAddon.pvp, "CrystalMacro", "MAX-SPEED input-based crystal spammer.");
   }

   public void onActivate() {
      this.isPaused = false;
   }

   @EventHandler
   private void onPacketReceive(Receive event) {
      if ((Boolean)this.stopOnKill.get() && this.mc.world != null) {
         if (event.packet instanceof EntityStatusS2CPacket packet && packet.getStatus() == 3) {
            Entity entity = packet.getEntity(this.mc.world);
            if (entity instanceof PlayerEntity && entity != this.mc.player) {
               if (this.mc.crosshairTarget instanceof EntityHitResult ehr && ehr.getEntity() == entity) {
                  this.triggerKillLogic();
               } else if (entity.distanceTo(this.mc.player) < 7.0F) {
                  this.triggerKillLogic();
               }
            }
         }
      }
   }

   private void triggerKillLogic() {
      this.isPaused = true;
      this.resumeTime = System.currentTimeMillis() + ((Integer)this.pauseTime.get()).intValue();
      if ((Boolean)this.autoSwitch.get()) {
         int slot = (Integer)this.switchSlot.get() - 1;
         this.mc.player.method_31548().setSelectedSlot(slot);
         this.mc.getNetworkHandler().method_52787(new UpdateSelectedSlotC2SPacket(slot));
      }
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null && this.mc.currentScreen == null) {
         if (this.isPaused) {
            if (System.currentTimeMillis() >= this.resumeTime) {
               this.isPaused = false;
            }
         } else if (this.mc.options.useKey.isPressed()) {
            HitResult target = this.mc.crosshairTarget;
            if (target != null) {
               if (target.getType() == Type.ENTITY && ((EntityHitResult)target).getEntity() instanceof EndCrystalEntity) {
                  this.mc.interactionManager.attackEntity(this.mc.player, ((EntityHitResult)target).getEntity());
                  this.mc.player.method_6104(Hand.MAIN_HAND);
               } else if (target.getType() == Type.BLOCK) {
                  BlockPos pos = ((BlockHitResult)target).getBlockPos();
                  if (this.isResistant(pos)) {
                     Hand hand = this.getCrystalHand();
                     if (hand != null) {
                        this.mc.interactionManager.interactBlock(this.mc.player, hand, (BlockHitResult)target);
                        this.mc.player.method_6104(hand);
                     }
                  }
               }
            }
         }
      }
   }

   private Hand getCrystalHand() {
      if (this.mc.player.method_6047().isOf(Items.END_CRYSTAL)) {
         return Hand.MAIN_HAND;
      } else {
         return this.mc.player.method_6079().isOf(Items.END_CRYSTAL) ? Hand.OFF_HAND : null;
      }
   }

   private boolean isResistant(BlockPos pos) {
      return this.mc.world.method_8320(pos).method_27852(Blocks.OBSIDIAN) || this.mc.world.method_8320(pos).method_27852(Blocks.BEDROCK);
   }
}
