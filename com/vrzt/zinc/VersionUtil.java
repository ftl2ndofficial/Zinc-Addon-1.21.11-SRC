package com.vrzt.zinc;

import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.entity.Entity;
import net.minecraft.item.ItemStack;
import net.minecraft.util.collection.DefaultedList;

public class VersionUtil {
   public static ItemStack getArmorStack(ClientPlayerEntity player, int slot) {
      return player.method_31548().method_5438(slot);
   }

   public static ItemStack getArmorStackByType(ClientPlayerEntity player, int armorType) {
      return player.method_31548().method_5438(armorType);
   }

   public static int getSelectedSlot(ClientPlayerEntity player) {
      return player.method_31548().getSelectedSlot();
   }

   public static void setSelectedSlot(ClientPlayerEntity player, int slot) {
      player.method_31548().setSelectedSlot(slot);
   }

   public static double getPrevX(Entity entity) {
      return entity.lastRenderX;
   }

   public static double getPrevY(Entity entity) {
      return entity.lastRenderY;
   }

   public static double getPrevZ(Entity entity) {
      return entity.lastRenderZ;
   }

   public static DefaultedList<ItemStack> getMainInventory(ClientPlayerEntity player) {
      return null;
   }
}
