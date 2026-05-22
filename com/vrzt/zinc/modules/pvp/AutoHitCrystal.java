package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.misc.Keybind;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Block;
import net.minecraft.block.Blocks;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.hit.HitResult.Type;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;

public class AutoHitCrystal extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgItems = this.settings.createGroup("Activation Items");
   private final SettingGroup sgTiming = this.settings.createGroup("Timing");
   private final Setting<Boolean> triggerOnUseKey = this.sgGeneral
      .add(((Builder)((Builder)new Builder().name("trigger-on-use-key")).defaultValue(true)).build());
   private final Setting<Keybind> customKey = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)((meteordevelopment.meteorclient.settings.KeybindSetting.Builder)new meteordevelopment.meteorclient.settings.KeybindSetting.Builder()
                  .name("custom-key"))
               .defaultValue(Keybind.none()))
            .build()
      );
   private final Setting<Boolean> checkSword = this.sgItems.add(((Builder)((Builder)new Builder().name("check-sword")).defaultValue(true)).build());
   private final Setting<Boolean> checkTotem = this.sgItems.add(((Builder)((Builder)new Builder().name("check-totem")).defaultValue(true)).build());
   private final Setting<Integer> obsidianPlaceTicks = this.sgTiming
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("obsidian-place-delay"))
                  .description("Ticks between obsidian place and crystal swap (0 = instant)"))
               .defaultValue(0))
            .min(0)
            .max(5)
            .sliderRange(0, 5)
            .build()
      );
   private final Setting<Boolean> instantSwap = this.sgTiming
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("instant-swap")).description("Swap to crystal instantly after obsidian place")).defaultValue(true))
            .build()
      );
   private final Setting<Boolean> noSwing = this.sgTiming
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("no-swing-animation")).description("Skip swing animation for faster execution")).defaultValue(false))
            .build()
      );
   private int obsidianSlot = -1;
   private int crystalSlot = -1;
   private int executionStage = 0;
   private int delayCounter = 0;
   private BlockHitResult targetBlock = null;
   private int previousSlot = -1;

   public AutoHitCrystal() {
      super(ZincAddon.pvp, "AutoHitCrystal", "Ultra-fast obsidian place + crystal swap.");
   }

   public void onActivate() {
      this.executionStage = 0;
      this.delayCounter = 0;
      this.obsidianSlot = -1;
      this.crystalSlot = -1;
      this.targetBlock = null;
      this.previousSlot = -1;
   }

   public void onDeactivate() {
      if (this.previousSlot != -1 && this.mc.player != null) {
         this.mc.player.method_31548().setSelectedSlot(this.previousSlot);
      }
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null && this.mc.currentScreen == null) {
         if (this.executionStage > 0) {
            this.handleExecution();
         } else {
            boolean activationCondition = (Boolean)this.triggerOnUseKey.get() && this.mc.options.useKey.isPressed()
               || ((Keybind)this.customKey.get()).isPressed();
            if (activationCondition) {
               if (this.mc.crosshairTarget != null && this.mc.crosshairTarget.getType() == Type.BLOCK) {
                  BlockHitResult blockHit = (BlockHitResult)this.mc.crosshairTarget;
                  if (blockHit.getSide() == Direction.UP) {
                     if (this.isAllowedItem(this.mc.player.method_6047())) {
                        if (this.isValidPlacementBlock(blockHit)) {
                           this.obsidianSlot = this.findSlot(Items.OBSIDIAN);
                           this.crystalSlot = this.findSlot(Items.END_CRYSTAL);
                           if (this.obsidianSlot != -1 && this.crystalSlot != -1) {
                              this.targetBlock = blockHit;
                              this.previousSlot = this.mc.player.method_31548().getSelectedSlot();
                              this.executionStage = 1;
                              this.delayCounter = 0;
                           }
                        }
                     }
                  }
               }
            }
         }
      }
   }

   private boolean isValidPlacementBlock(BlockHitResult blockHit) {
      BlockPos targetPos = blockHit.getBlockPos();
      Block targetBlock = this.mc.world.method_8320(targetPos).method_26204();
      return targetBlock != Blocks.OBSIDIAN && targetBlock != Blocks.BEDROCK;
   }

   private void handleExecution() {
      switch (this.executionStage) {
         case 1:
            this.mc.player.method_31548().setSelectedSlot(this.obsidianSlot);
            this.mc.interactionManager.interactBlock(this.mc.player, Hand.MAIN_HAND, this.targetBlock);
            if (!(Boolean)this.noSwing.get()) {
               this.mc.player.method_6104(Hand.MAIN_HAND);
            }

            if ((Boolean)this.instantSwap.get()) {
               this.executionStage = 2;
               this.delayCounter = 0;
            } else {
               this.executionStage = 2;
               this.delayCounter = (Integer)this.obsidianPlaceTicks.get();
            }
            break;
         case 2:
            if (this.delayCounter > 0) {
               this.delayCounter--;
               return;
            }

            this.mc.player.method_31548().setSelectedSlot(this.crystalSlot);
            this.executionStage = 0;
            this.obsidianSlot = -1;
            this.crystalSlot = -1;
            this.targetBlock = null;
            this.previousSlot = -1;
      }
   }

   private boolean isAllowedItem(ItemStack stack) {
      if ((Boolean)this.checkSword.get()) {
         String itemName = stack.getItem().toString().toLowerCase();
         if (itemName.contains("sword")
            || stack.getItem() == Items.NETHERITE_SWORD
            || stack.getItem() == Items.DIAMOND_SWORD
            || stack.getItem() == Items.IRON_SWORD
            || stack.getItem() == Items.GOLDEN_SWORD
            || stack.getItem() == Items.STONE_SWORD
            || stack.getItem() == Items.WOODEN_SWORD) {
            return true;
         }
      }

      return (Boolean)this.checkTotem.get() && stack.isOf(Items.TOTEM_OF_UNDYING);
   }

   private int findSlot(Item item) {
      for (int i = 0; i < 9; i++) {
         if (this.mc.player.method_31548().method_5438(i).isOf(item)) {
            return i;
         }
      }

      return -1;
   }
}
