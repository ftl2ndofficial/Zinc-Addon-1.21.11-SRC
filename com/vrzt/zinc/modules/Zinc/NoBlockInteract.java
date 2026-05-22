package com.vrzt.zinc.modules.Zinc;

import com.vrzt.zinc.ZincAddon;
import java.util.Set;
import meteordevelopment.meteorclient.events.packets.PacketEvent.Send;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.item.Items;
import net.minecraft.network.packet.c2s.play.PlayerInteractBlockC2SPacket;
import net.minecraft.util.Hand;
import net.minecraft.util.math.BlockPos;

public class NoBlockInteract extends Module {
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final Set<Block> blockedBlocks = Set.of(
      Blocks.CHEST,
      Blocks.ENDER_CHEST,
      Blocks.TRAPPED_CHEST,
      Blocks.CRAFTING_TABLE,
      Blocks.ENCHANTING_TABLE,
      Blocks.ANVIL,
      Blocks.LECTERN,
      Blocks.BARREL,
      Blocks.SMITHING_TABLE,
      Blocks.FURNACE,
      Blocks.BLAST_FURNACE,
      Blocks.SMOKER,
      Blocks.SHULKER_BOX,
      Blocks.WHITE_SHULKER_BOX,
      Blocks.ORANGE_SHULKER_BOX,
      Blocks.MAGENTA_SHULKER_BOX,
      Blocks.LIGHT_BLUE_SHULKER_BOX,
      Blocks.YELLOW_SHULKER_BOX,
      Blocks.LIME_SHULKER_BOX,
      Blocks.PINK_SHULKER_BOX,
      Blocks.GRAY_SHULKER_BOX,
      Blocks.LIGHT_GRAY_SHULKER_BOX,
      Blocks.CYAN_SHULKER_BOX,
      Blocks.PURPLE_SHULKER_BOX,
      Blocks.BLUE_SHULKER_BOX,
      Blocks.BROWN_SHULKER_BOX,
      Blocks.GREEN_SHULKER_BOX,
      Blocks.RED_SHULKER_BOX,
      Blocks.BLACK_SHULKER_BOX
   );

   public NoBlockInteract() {
      super(ZincAddon.Zinc, "no-block-interact", "Lets you pearl through containers by blocking GUI interactions but still throwing pearls.");
   }

   @EventHandler
   private void onSendPacket(Send event) {
      if (this.mc.player != null && this.mc.world != null) {
         if (event.packet instanceof PlayerInteractBlockC2SPacket packet) {
            BlockPos pos = packet.getBlockHitResult().getBlockPos();
            Block block = this.mc.world.method_8320(pos).method_26204();
            if (!this.blockedBlocks.contains(block)) {
               return;
            }

            if (this.mc.player.method_6047().getItem() == Items.ENDER_PEARL) {
               event.cancel();
               this.mc.interactionManager.interactItem(this.mc.player, Hand.MAIN_HAND);
               this.mc.player.method_6104(Hand.MAIN_HAND);
            } else if (this.mc.player.method_6079().getItem() == Items.ENDER_PEARL) {
               event.cancel();
               this.mc.interactionManager.interactItem(this.mc.player, Hand.OFF_HAND);
               this.mc.player.method_6104(Hand.OFF_HAND);
            } else {
               event.cancel();
               this.mc.player.method_6104(Hand.MAIN_HAND);
            }
         }
      }
   }
}
