package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import java.lang.reflect.Field;
import java.util.concurrent.ThreadLocalRandom;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.EnumSetting.Builder;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.Entity;
import net.minecraft.entity.LivingEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.registry.tag.ItemTags;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.EntityHitResult;
import net.minecraft.util.hit.HitResult.Type;

public class UdTriggerBot extends Module {
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgWeapons = this.settings.createGroup("Weapons");
   private final Setting<UdTriggerBot.CombatMode> mode = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("combat-mode")).description("1.8 spam or 1.9+ cooldown."))
               .defaultValue(UdTriggerBot.CombatMode.V1_9_PLUS))
            .build()
      );
   private final Setting<Integer> delay = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("base-delay"))
                  .description("Minimum ticks to wait between hits."))
               .defaultValue(1))
            .min(0)
            .sliderMax(10)
            .build()
      );
   private final Setting<Integer> randomDelay = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("random-delay"))
                  .description("Added randomness to the delay (0-X ticks)."))
               .defaultValue(1))
            .min(0)
            .sliderMax(5)
            .build()
      );
   private final Setting<Boolean> sprintOnly = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("sprint-only"))
                  .description("Only attack while sprinting."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> critOnly = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("crit-only"))
                  .description("Only attack while falling (for critical hits)."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> swords = this.sgWeapons
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("swords"))
                  .description("Enable for swords."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> axes = this.sgWeapons
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("axes"))
                  .description("Enable for axes."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> maces = this.sgWeapons
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("maces"))
                  .description("Enable for maces."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> otherWeapons = this.sgWeapons
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("other-weapons"))
                  .description("Enable for other weapons (tools, etc)."))
               .defaultValue(false))
            .build()
      );
   private int ticksSinceLastHit = 0;
   private int currentTargetDelay = 0;

   public UdTriggerBot() {
      super(ZincAddon.pvp, "UdTriggerBot", "Uses vanilla click simulation for high undetectability.");
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null && this.mc.interactionManager != null && this.mc.currentScreen == null) {
         this.ticksSinceLastHit++;
         ItemStack hand = this.mc.player.method_6047();
         if (this.isValidWeapon(hand)) {
            if (!hand.isOf(Items.MACE)) {
               if ((Boolean)this.sprintOnly.get() && !this.mc.player.method_5624()) {
                  return;
               }

               if ((Boolean)this.critOnly.get() && !this.isFalling()) {
                  return;
               }
            }

            if (!this.mc.player.method_6039() && !this.mc.player.method_6115()) {
               if (this.mc.crosshairTarget instanceof EntityHitResult hit) {
                  Entity target = hit.getEntity();
                  if (this.isValidTarget(target) && this.ticksSinceLastHit >= (Integer)this.delay.get() + this.currentTargetDelay) {
                     boolean canAttack = false;
                     if (this.mode.get() != UdTriggerBot.CombatMode.V1_8 && !hand.isOf(Items.MACE)) {
                        if (this.mc.player.method_7261(0.0F) >= 1.0F) {
                           canAttack = true;
                        }
                     } else {
                        canAttack = true;
                     }

                     if (canAttack) {
                        this.executeVanillaClick();
                        this.triggerAttributeSwapper();
                     }
                  }
               }
            }
         }
      }
   }

   private void executeVanillaClick() {
      if (this.mc.interactionManager != null && this.mc.player != null && this.mc.crosshairTarget != null && this.mc.crosshairTarget.getType() == Type.ENTITY) {
         EntityHitResult entityHit = (EntityHitResult)this.mc.crosshairTarget;
         Entity target = entityHit.getEntity();
         if (this.isValidTarget(target)) {
            try {
               this.resetAttackCooldown();
               this.mc.interactionManager.attackEntity(this.mc.player, target);
               this.mc.player.method_6104(Hand.MAIN_HAND);
               this.ticksSinceLastHit = 0;
               this.currentTargetDelay = ThreadLocalRandom.current().nextInt(0, (Integer)this.randomDelay.get() + 1);
            } catch (Exception e) {
               this.performSimpleAttack();
            }
         }
      }
   }

   private void triggerAttributeSwapper() {
      AttributeSwapper swapper = (AttributeSwapper)Modules.get().get(AttributeSwapper.class);
      if (swapper != null && swapper.isActive()) {
         swapper.triggerSwapper();
      }
   }

   private void resetAttackCooldown() {
      try {
         Field attackCooldownField = MinecraftClient.class.getDeclaredField("attackCooldown");
         attackCooldownField.setAccessible(true);
         attackCooldownField.set(this.mc, 0);
      } catch (Exception e) {
         try {
            Field[] fields = MinecraftClient.class.getDeclaredFields();

            for (Field field : fields) {
               if (field.getType() == int.class) {
                  field.setAccessible(true);
                  Object value = field.get(this.mc);
                  if (value instanceof Integer && (Integer)value >= 0 && (Integer)value <= 10) {
                     field.set(this.mc, 0);
                     break;
                  }
               }
            }
         } catch (Exception var8) {
         }
      }
   }

   private void performSimpleAttack() {
      this.mc.options.attackKey.setPressed(true);

      try {
         Thread.sleep(50L);
      } catch (InterruptedException var2) {
      }

      this.mc.options.attackKey.setPressed(false);
      this.ticksSinceLastHit = 0;
      this.currentTargetDelay = ThreadLocalRandom.current().nextInt(0, (Integer)this.randomDelay.get() + 1);
   }

   private boolean isValidTarget(Entity entity) {
      if (entity instanceof LivingEntity living && living.method_5805()) {
         return entity != this.mc.player && !(entity instanceof PlayerEntity p && Friends.get().isFriend(p))
            ? this.mc.player.method_5739(entity) <= 3.0
            : false;
      } else {
         return false;
      }
   }

   private boolean isFalling() {
      return this.mc.player.field_6017 > 0.0 && !this.mc.player.method_24828() && !this.mc.player.method_6101();
   }

   private boolean isValidWeapon(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      } else if ((Boolean)this.swords.get() && stack.isIn(ItemTags.SWORDS)) {
         return true;
      } else if ((Boolean)this.axes.get() && stack.isIn(ItemTags.AXES)) {
         return true;
      } else if ((Boolean)this.maces.get() && stack.isOf(Items.MACE)) {
         return true;
      } else {
         return !this.otherWeapons.get()
            ? false
            : stack.isIn(ItemTags.PICKAXES) || stack.isIn(ItemTags.SHOVELS) || stack.isIn(ItemTags.HOES) || stack.isOf(Items.TRIDENT);
      }
   }

   public enum CombatMode {
      V1_8,
      V1_9_PLUS;
   }
}
