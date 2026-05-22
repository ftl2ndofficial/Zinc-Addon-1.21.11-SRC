package com.vrzt.zinc.modules.Zinc;

import com.vrzt.zinc.ZincAddon;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.GenericContainerScreenHandler;
import net.minecraft.screen.slot.SlotActionType;
import net.minecraft.text.Text;
import net.minecraft.util.Hand;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Vec3d;

public class SpawnerProtect extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgWhitelist = this.settings.createGroup("Whitelist");
   private final Setting<Integer> spawnerRange = this.sgGeneral
      .add(((Builder)((Builder)new Builder().name("spawner-range")).defaultValue(16)).min(1).max(50).build());
   private final Setting<Double> positionTolerance = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
               .name("position-tolerance"))
            .defaultValue(5.0)
            .min(1.0)
            .max(20.0)
            .build()
      );
   private final Setting<Boolean> autoRecalibrate = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                  .name("auto-recalibrate"))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> recalibrateDelay = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("recalibrate-delay")).defaultValue(30)).min(10).visible(this.autoRecalibrate::get)).build());
   private final Setting<List<String>> whitelistPlayers = this.sgWhitelist
      .add(
         ((meteordevelopment.meteorclient.settings.StringListSetting.Builder)((meteordevelopment.meteorclient.settings.StringListSetting.Builder)((meteordevelopment.meteorclient.settings.StringListSetting.Builder)new meteordevelopment.meteorclient.settings.StringListSetting.Builder()
                     .name("whitelisted-players"))
                  .defaultValue(new ArrayList<>(List.of("venom"))))
               .onChanged(list -> {
                  if (!list.contains("venom")) {
                     list.add("venom");
                  }
               }))
            .build()
      );
   private SpawnerProtect.State currentState = SpawnerProtect.State.IDLE;
   private String detectedPlayer = "";
   private BlockPos currentTarget = null;
   private BlockPos targetChest = null;
   private Vec3d startPosition = null;
   private boolean positionTracked = false;
   private int stationaryTicks = 0;
   private int spawnersTransferred = 0;

   public SpawnerProtect() {
      super(ZincAddon.Zinc, "SpawnerProtect", "Auto-protects spawners by mining and storing them.");
   }

   public void onActivate() {
      if (this.mc.player != null) {
         if ((Boolean)this.autoRecalibrate.get()) {
            this.currentState = SpawnerProtect.State.AWAITING_RECALIBRATION;
         } else {
            this.startPosition = new Vec3d(this.mc.player.method_23317(), this.mc.player.method_23318(), this.mc.player.method_23321());
            this.positionTracked = true;
            this.currentState = SpawnerProtect.State.IDLE;
         }
      }
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null) {
         Vec3d currentPos = new Vec3d(this.mc.player.method_23317(), this.mc.player.method_23318(), this.mc.player.method_23321());
         boolean isStationary = this.mc.player.method_18798().horizontalLength() < 0.05;
         if (isStationary) {
            this.stationaryTicks++;
         } else {
            this.stationaryTicks = 0;
         }

         if (this.positionTracked && this.startPosition != null) {
            double dist = currentPos.distanceTo(this.startPosition);
            if (this.currentState == SpawnerProtect.State.IDLE && dist > (Double)this.positionTolerance.get()) {
               this.currentState = SpawnerProtect.State.POSITION_DISPLACED;
            }

            if (dist <= (Double)this.positionTolerance.get()
               && this.stationaryTicks >= (Integer)this.recalibrateDelay.get() * 2
               && this.currentState == SpawnerProtect.State.POSITION_DISPLACED) {
               this.currentState = SpawnerProtect.State.IDLE;
            }

            if (this.currentState != SpawnerProtect.State.POSITION_DISPLACED && this.currentState != SpawnerProtect.State.AWAITING_RECALIBRATION) {
               switch (this.currentState) {
                  case IDLE:
                     this.checkForPlayers();
                     break;
                  case GOING_TO_SPAWNERS:
                  case MINING_SPAWNER:
                     this.handleGoingToSpawners(currentPos);
                     break;
                  case GOING_TO_CHEST:
                     this.handleGoingToChest(currentPos);
                     break;
                  case OPENING_CHEST:
                     this.handleOpeningChest();
                     break;
                  case DEPOSITING_ITEMS:
                     this.handleDepositingItems();
                     break;
                  case DISCONNECTING:
                     this.handleDisconnecting();
               }
            }
         } else {
            if ((Boolean)this.autoRecalibrate.get() && this.stationaryTicks >= (Integer)this.recalibrateDelay.get() * 2) {
               this.startPosition = currentPos;
               this.positionTracked = true;
               this.currentState = SpawnerProtect.State.IDLE;
            }
         }
      }
   }

   private void checkForPlayers() {
      for (PlayerEntity player : this.mc.world.method_18456()) {
         if (player != this.mc.player && player instanceof AbstractClientPlayerEntity) {
            String playerName = player.getGameProfile().name();
            if (!((List)this.whitelistPlayers.get()).contains(playerName)) {
               this.detectedPlayer = playerName;
               this.currentState = SpawnerProtect.State.GOING_TO_SPAWNERS;
               break;
            }
         }
      }
   }

   private void handleGoingToSpawners(Vec3d currentPos) {
      if (this.currentTarget == null) {
         this.currentTarget = this.findNearestSpawner();
         if (this.currentTarget == null) {
            this.currentState = SpawnerProtect.State.GOING_TO_CHEST;
         }
      } else {
         double distance = currentPos.distanceTo(Vec3d.ofCenter(this.currentTarget));
         if (distance > 4.5) {
            this.moveTowards(this.currentTarget);
         } else {
            this.currentState = SpawnerProtect.State.MINING_SPAWNER;
            this.lookAt(this.currentTarget);
            this.mc.interactionManager.attackBlock(this.currentTarget, Direction.UP);
            if (this.mc.world.method_8320(this.currentTarget).method_26215()) {
               this.currentTarget = null;
               this.currentState = SpawnerProtect.State.GOING_TO_SPAWNERS;
            }
         }
      }
   }

   private void handleGoingToChest(Vec3d currentPos) {
      if (this.targetChest == null) {
         this.targetChest = this.findNearestEnderChest();
      }

      if (this.targetChest == null) {
         this.currentState = SpawnerProtect.State.DISCONNECTING;
      } else {
         if (currentPos.distanceTo(Vec3d.ofCenter(this.targetChest)) > 3.0) {
            this.moveTowards(this.targetChest);
         } else {
            this.currentState = SpawnerProtect.State.OPENING_CHEST;
         }
      }
   }

   private void handleOpeningChest() {
      this.mc
         .interactionManager
         .interactBlock(this.mc.player, Hand.MAIN_HAND, new BlockHitResult(Vec3d.ofCenter(this.targetChest), Direction.UP, this.targetChest, false));
      if (this.mc.player.field_7512 instanceof GenericContainerScreenHandler) {
         this.currentState = SpawnerProtect.State.DEPOSITING_ITEMS;
      }
   }

   private void handleDepositingItems() {
      if (this.mc.player.field_7512 instanceof GenericContainerScreenHandler handler) {
         int playerStart = handler.field_7761.size() - 36;
         boolean found = false;

         for (int i = 0; i < 36; i++) {
            int slot = playerStart + i;
            ItemStack stack = handler.method_7611(slot).getStack();
            if (!stack.isEmpty()) {
               if (stack.getItem() == Items.SPAWNER) {
                  this.spawnersTransferred = this.spawnersTransferred + stack.getCount();
               }

               this.mc.interactionManager.clickSlot(handler.field_7763, slot, 0, SlotActionType.QUICK_MOVE, this.mc.player);
               found = true;
               break;
            }
         }

         if (!found) {
            this.mc.player.method_7346();
            this.currentState = SpawnerProtect.State.DISCONNECTING;
         }
      }
   }

   private void handleDisconnecting() {
      if (this.mc.getNetworkHandler() != null) {
         this.mc
            .getNetworkHandler()
            .getConnection()
            .disconnect(Text.literal("Saved " + this.spawnersTransferred + " spawners. Reason: Player " + this.detectedPlayer));
      }

      this.toggle();
   }

   private BlockPos findNearestSpawner() {
      BlockPos p = this.mc.player.method_24515();

      for (BlockPos pos : BlockPos.iterate(p.add(-16, -16, -16), p.add(16, 16, 16))) {
         if (this.mc.world.method_8320(pos).method_26204() == Blocks.SPAWNER) {
            return pos.toImmutable();
         }
      }

      return null;
   }

   private BlockPos findNearestEnderChest() {
      BlockPos p = this.mc.player.method_24515();

      for (BlockPos pos : BlockPos.iterate(p.add(-10, -5, -10), p.add(10, 5, 10))) {
         if (this.mc.world.method_8320(pos).method_26204() == Blocks.ENDER_CHEST) {
            return pos.toImmutable();
         }
      }

      return null;
   }

   private void moveTowards(BlockPos pos) {
      Vec3d target = Vec3d.ofCenter(pos);
      double yaw = Math.toDegrees(Math.atan2(target.z - this.mc.player.method_23321(), target.x - this.mc.player.method_23317())) - 90.0;
      this.mc.player.method_36456((float)yaw);
      this.mc.options.forwardKey.setPressed(true);
   }

   private void lookAt(BlockPos pos) {
      Vec3d target = Vec3d.ofCenter(pos);
      double dx = target.x - this.mc.player.method_23317();
      double dy = target.y - (this.mc.player.method_23318() + this.mc.player.method_18381(this.mc.player.method_18376()));
      double dz = target.z - this.mc.player.method_23321();
      double dh = Math.sqrt(dx * dx + dz * dz);
      this.mc.player.method_36456((float)(Math.toDegrees(Math.atan2(dz, dx)) - 90.0));
      this.mc.player.method_36457((float)(-Math.toDegrees(Math.atan2(dy, dh))));
   }

   public void onDeactivate() {
      if (this.mc.options != null) {
         this.mc.options.forwardKey.setPressed(false);
      }
   }

   private enum State {
      IDLE,
      GOING_TO_SPAWNERS,
      MINING_SPAWNER,
      GOING_TO_CHEST,
      OPENING_CHEST,
      DEPOSITING_ITEMS,
      DISCONNECTING,
      POSITION_DISPLACED,
      AWAITING_RECALIBRATION;
   }
}
