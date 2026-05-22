package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import com.vrzt.zinc.mixins.HandledScreenMixin;
import java.lang.reflect.Field;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.gui.screen.ingame.HandledScreen;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.item.Items;
import net.minecraft.screen.PlayerScreenHandler;
import net.minecraft.screen.slot.Slot;
import net.minecraft.screen.slot.SlotActionType;

public class HoverTotem extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Integer> tickDelay = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("tick-delay")).description("Ticks to wait between operations.")).defaultValue(0))
            .min(0)
            .max(20)
            .sliderMin(0)
            .sliderMax(20)
            .build()
      );
   private final Setting<Boolean> hotbarTotem = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("hotbar-totem"))
                  .description("Also places a totem in your preferred hotbar slot."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> hotbarSlot = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("hotbar-slot")).description("Your preferred hotbar slot for totem (1-9).")).defaultValue(1))
            .min(1)
            .max(9)
            .sliderMin(1)
            .sliderMax(9)
            .build()
      );
   private final Setting<Boolean> autoSwitchToTotem = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("auto-switch-to-totem"))
                  .description("Automatically switches to totem slot when inventory is opened."))
               .defaultValue(false))
            .build()
      );
   private int remainingDelay;

   public HoverTotem() {
      super(ZincAddon.pvp, "hover-totem", "Equips a totem in offhand and optionally hotbar when hovering over one in inventory.");
   }

   public void onActivate() {
      this.resetDelay();
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null) {
         if (this.mc.currentScreen instanceof InventoryScreen inventoryScreen) {
            Slot focusedSlot = this.getFocusedSlotSafe(inventoryScreen);
            if (focusedSlot != null && focusedSlot.getIndex() <= 35) {
               if ((Boolean)this.autoSwitchToTotem.get()) {
                  this.mc.player.method_31548().setSelectedSlot((Integer)this.hotbarSlot.get() - 1);
               }

               if (focusedSlot.getStack().isOf(Items.TOTEM_OF_UNDYING)) {
                  if (this.remainingDelay > 0) {
                     this.remainingDelay--;
                  } else {
                     int slotIndex = focusedSlot.getIndex();
                     int syncId = ((PlayerScreenHandler)inventoryScreen.method_17577()).field_7763;
                     if (!this.mc.player.method_6079().isOf(Items.TOTEM_OF_UNDYING)) {
                        this.equipOffhandTotem(syncId, slotIndex);
                     } else {
                        if ((Boolean)this.hotbarTotem.get()) {
                           int hotbarIndex = (Integer)this.hotbarSlot.get() - 1;
                           if (!this.mc.player.method_31548().method_5438(hotbarIndex).isOf(Items.TOTEM_OF_UNDYING)) {
                              this.equipHotbarTotem(syncId, slotIndex, hotbarIndex);
                           }
                        }
                     }
                  }
               }
            }
         } else {
            this.resetDelay();
         }
      }
   }

   private void equipOffhandTotem(int syncId, int slotIndex) {
      this.mc.interactionManager.clickSlot(syncId, slotIndex, 40, SlotActionType.SWAP, this.mc.player);
      this.resetDelay();
   }

   private void equipHotbarTotem(int syncId, int slotIndex, int hotbarIndex) {
      this.mc.interactionManager.clickSlot(syncId, slotIndex, hotbarIndex, SlotActionType.SWAP, this.mc.player);
      this.resetDelay();
   }

   private void resetDelay() {
      this.remainingDelay = (Integer)this.tickDelay.get();
   }

   private Slot getFocusedSlotSafe(InventoryScreen screen) {
      try {
         return screen instanceof HandledScreenMixin mixin ? mixin.zinc$getFocusedSlot() : this.getFocusedSlotReflection(screen);
      } catch (Exception e) {
         return null;
      }
   }

   private Slot getFocusedSlotReflection(InventoryScreen screen) {
      try {
         String[] fieldNames = new String[]{"focusedSlot", "selectedSlot"};
         Class<?> handledScreenClass = HandledScreen.class;

         for (String fieldName : fieldNames) {
            try {
               Field field = handledScreenClass.getDeclaredField(fieldName);
               field.setAccessible(true);
               Object value = field.get(screen);
               if (value instanceof Slot) {
                  return (Slot)value;
               }
            } catch (NoSuchFieldException var10) {
            }
         }

         return null;
      } catch (Exception e) {
         return null;
      }
   }
}
