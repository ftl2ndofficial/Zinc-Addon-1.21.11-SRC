package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.VersionUtil;
import com.vrzt.zinc.ZincAddon;
import com.vrzt.zinc.utils.BlockUtil;
import com.vrzt.zinc.utils.KeyUtils;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.FindItemResult;
import meteordevelopment.meteorclient.utils.player.InvUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.component.DataComponentTypes;
import net.minecraft.item.Item;
import net.minecraft.item.Items;
import net.minecraft.item.ShieldItem;
import net.minecraft.util.hit.BlockHitResult;
import org.lwjgl.glfw.GLFW;

public class AnchorMacro extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Double> switchDelay = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("switch-delay")).description("Delay in ticks before switching items."))
            .defaultValue(0.0)
            .min(0.0)
            .max(20.0)
            .sliderMax(20.0)
            .build()
      );
   private final Setting<Double> glowstoneDelay = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("glowstone-delay")).description("Delay in ticks before placing glowstone."))
            .defaultValue(0.0)
            .min(0.0)
            .max(20.0)
            .sliderMax(20.0)
            .build()
      );
   private final Setting<Double> explodeDelay = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("explode-delay")).description("Delay in ticks before exploding the anchor."))
            .defaultValue(0.0)
            .min(0.0)
            .max(20.0)
            .sliderMax(20.0)
            .build()
      );
   private final Setting<Integer> totemSlot = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("totem-slot"))
                  .description("Hotbar slot to switch to when exploding (1-9)."))
               .defaultValue(1))
            .min(1)
            .max(9)
            .build()
      );
   private int keybindCounter;
   private int glowstoneDelayCounter;
   private int explodeDelayCounter;
   private boolean hasPlacedGlowstone = false;
   private boolean hasExplodedAnchor = false;
   private BlockHitResult lastBlockHitResult = null;

   public AnchorMacro() {
      super(ZincAddon.pvp, "AnchorMacro", "Automatically charges and explodes respawn anchors.");
   }

   public void onActivate() {
      this.resetCounters();
      this.hasPlacedGlowstone = false;
      this.hasExplodedAnchor = false;
      this.lastBlockHitResult = null;
   }

   public void onDeactivate() {
      this.resetCounters();
      this.hasPlacedGlowstone = false;
      this.hasExplodedAnchor = false;
      this.lastBlockHitResult = null;
   }

   private void resetCounters() {
      this.keybindCounter = 0;
      this.glowstoneDelayCounter = 0;
      this.explodeDelayCounter = 0;
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.currentScreen == null) {
         if (!this.isShieldOrFoodActive()) {
            if (KeyUtils.isKeyPressed(1)) {
               this.handleAnchorInteraction();
            } else {
               this.hasPlacedGlowstone = false;
               this.hasExplodedAnchor = false;
               this.lastBlockHitResult = null;
            }
         }
      }
   }

   private boolean isShieldOrFoodActive() {
      boolean isFood = this.mc.player.method_6047().getItem().getComponents().contains(DataComponentTypes.FOOD)
         || this.mc.player.method_6079().getItem().getComponents().contains(DataComponentTypes.FOOD);
      boolean isShield = this.mc.player.method_6047().getItem() instanceof ShieldItem || this.mc.player.method_6079().getItem() instanceof ShieldItem;
      boolean isRightClickPressed = GLFW.glfwGetMouseButton(this.mc.getWindow().getHandle(), 1) == 1;
      return (isFood || isShield) && isRightClickPressed;
   }

   private void handleAnchorInteraction() {
      if (this.mc.crosshairTarget instanceof BlockHitResult blockHitResult) {
         this.lastBlockHitResult = blockHitResult;
         if (BlockUtil.isBlockAtPosition(blockHitResult.getBlockPos(), Blocks.RESPAWN_ANCHOR)) {
            this.mc.options.useKey.setPressed(false);
            if (BlockUtil.isRespawnAnchorUncharged(blockHitResult.getBlockPos()) && !this.hasPlacedGlowstone) {
               this.placeGlowstone(blockHitResult);
            } else if (BlockUtil.isRespawnAnchorCharged(blockHitResult.getBlockPos()) && !this.hasExplodedAnchor) {
               this.explodeAnchor(blockHitResult);
            }
         }
      }
   }

   private void placeGlowstone(BlockHitResult blockHitResult) {
      if (!this.mc.player.method_6047().isOf(Items.GLOWSTONE)) {
         if (this.keybindCounter < ((Double)this.switchDelay.get()).intValue()) {
            this.keybindCounter++;
         } else {
            this.keybindCounter = 0;
            this.swapToItem(Items.GLOWSTONE);
         }
      } else {
         if (this.mc.player.method_6047().isOf(Items.GLOWSTONE) && !this.hasPlacedGlowstone) {
            if (this.glowstoneDelayCounter < ((Double)this.glowstoneDelay.get()).intValue()) {
               this.glowstoneDelayCounter++;
               return;
            }

            this.glowstoneDelayCounter = 0;
            BlockUtil.interactWithBlock(blockHitResult, true);
            this.hasPlacedGlowstone = true;
         }
      }
   }

   private void explodeAnchor(BlockHitResult blockHitResult) {
      int selectedSlot = (Integer)this.totemSlot.get() - 1;
      if (VersionUtil.getSelectedSlot(this.mc.player) != selectedSlot) {
         if (this.keybindCounter < ((Double)this.switchDelay.get()).intValue()) {
            this.keybindCounter++;
         } else {
            this.keybindCounter = 0;
            VersionUtil.setSelectedSlot(this.mc.player, selectedSlot);
         }
      } else {
         if (VersionUtil.getSelectedSlot(this.mc.player) == selectedSlot && !this.hasExplodedAnchor) {
            if (this.explodeDelayCounter < ((Double)this.explodeDelay.get()).intValue()) {
               this.explodeDelayCounter++;
               return;
            }

            this.explodeDelayCounter = 0;
            BlockUtil.interactWithBlock(blockHitResult, true);
            this.hasExplodedAnchor = true;
         }
      }
   }

   private void swapToItem(Item item) {
      FindItemResult result = InvUtils.findInHotbar(new Item[]{item});
      if (result.found()) {
         this.mc.player.method_31548().setSelectedSlot(result.slot());
      }
   }
}
