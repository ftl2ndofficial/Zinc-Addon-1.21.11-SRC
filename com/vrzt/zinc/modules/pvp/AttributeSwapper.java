package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import java.lang.reflect.Field;
import meteordevelopment.meteorclient.events.entity.player.AttackEntityEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.systems.modules.Modules;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.PlayerInventory;

public class AttributeSwapper extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> targetSlot = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("target-slot")).description("The hotbar slot to swap to when attacking."))
               .sliderRange(1, 9)
               .defaultValue(3))
            .min(1)
            .build()
      );
   private final Setting<Boolean> swapBack = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                  .name("swap-back"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> delay = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("swap-back-delay")).defaultValue(1)).min(1).visible(this.swapBack::get)).build());
   private int prevSlot = -1;
   private int dDelay = 0;
   private static Field selectedSlotField;

   public AttributeSwapper() {
      super(ZincAddon.pvp, "attribute-swapper", "Swaps attributes on attack. Yields to StunMace.");

      try {
         selectedSlotField = PlayerInventory.class.getDeclaredField("field_7545");
         selectedSlotField.setAccessible(true);
      } catch (NoSuchFieldException e1) {
         try {
            selectedSlotField = PlayerInventory.class.getDeclaredField("selectedSlot");
            selectedSlotField.setAccessible(true);
         } catch (NoSuchFieldException e2) {
            selectedSlotField = null;
         }
      }
   }

   public void triggerSwapper() {
      this.handleSwapLogic();
   }

   @EventHandler
   private void onAttack(AttackEntityEvent event) {
      this.handleSwapLogic();
   }

   private void handleSwapLogic() {
      if (this.mc.player != null && this.mc.world != null) {
         StunMace mace = (StunMace)Modules.get().get(StunMace.class);
         if (mace == null || !mace.isActive() || mace.state == StunMace.ComboState.READY) {
            ShieldBreaker breaker = (ShieldBreaker)Modules.get().get(ShieldBreaker.class);
            if (breaker == null || !breaker.isActive() || !(this.mc.targetedEntity instanceof PlayerEntity p && p.method_6039())) {
               int currentSlot = this.getSelectedSlot();
               int targetIndex = (Integer)this.targetSlot.get() - 1;
               if (currentSlot != -1 && currentSlot != targetIndex) {
                  if ((Boolean)this.swapBack.get() && this.dDelay <= 0) {
                     this.prevSlot = currentSlot;
                     this.dDelay = (Integer)this.delay.get();
                  }

                  InvUtils.swap(targetIndex, false);
               }
            }
         }
      }
   }

   private int getSelectedSlot() {
      if (selectedSlotField != null && this.mc.player != null) {
         try {
            return selectedSlotField.getInt(this.mc.player.method_31548());
         } catch (IllegalAccessException var2) {
         }
      }

      return -1;
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.dDelay > 0) {
         this.dDelay--;
         if (this.dDelay == 0 && this.prevSlot != -1) {
            InvUtils.swap(this.prevSlot, false);
            this.prevSlot = -1;
         }
      }
   }

   public void onDeactivate() {
      if (this.prevSlot != -1 && this.mc.player != null) {
         InvUtils.swap(this.prevSlot, false);
      }

      this.prevSlot = -1;
      this.dDelay = 0;
   }
}
