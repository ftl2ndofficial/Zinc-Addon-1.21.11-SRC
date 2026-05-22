package com.vrzt.zinc.modules.Zinc;

import com.vrzt.zinc.ZincAddon;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpRequest.BodyPublishers;
import java.net.http.HttpResponse.BodyHandlers;
import java.time.Duration;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StorageBlockListSetting;
import meteordevelopment.meteorclient.settings.StorageBlockListSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.Blocks;
import net.minecraft.block.entity.AbstractFurnaceBlockEntity;
import net.minecraft.block.entity.BarrelBlockEntity;
import net.minecraft.block.entity.BlockEntity;
import net.minecraft.block.entity.BlockEntityType;
import net.minecraft.block.entity.ChestBlockEntity;
import net.minecraft.block.entity.DispenserBlockEntity;
import net.minecraft.block.entity.DropperBlockEntity;
import net.minecraft.block.entity.EnderChestBlockEntity;
import net.minecraft.block.entity.HopperBlockEntity;
import net.minecraft.block.entity.ShulkerBoxBlockEntity;
import net.minecraft.item.Items;
import net.minecraft.text.Text;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.MathHelper;

public class RTPEndBaseFinder extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgWebhook = this.settings.createGroup("Webhook");
   private final Setting<List<BlockEntityType<?>>> storageBlocks = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("storage-blocks")).description("Select the storage blocks to search for."))
            .defaultValue(StorageBlockListSetting.STORAGE_BLOCKS)
            .build()
      );
   private final Setting<Integer> minimumStorageCount = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("minimum-storage-count"))
                  .description("The minimum amount of storage blocks in a chunk to record the chunk."))
               .defaultValue(4))
            .min(1)
            .sliderMax(100)
            .build()
      );
   private final Setting<Boolean> criticalSpawner = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("critical-spawner"))
                  .description("Mark chunk as stash even if only a single spawner is found."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Integer> rtpInterval = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("rtp-interval"))
                  .description("Interval between RTP commands in seconds."))
               .defaultValue(1))
            .min(1)
            .sliderMax(60000)
            .build()
      );
   private final Setting<Boolean> disconnectOnBaseFind = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("disconnect-on-base-find"))
                  .description("Automatically disconnect when a base is found."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> sendNotifications = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("notifications"))
                  .description("Sends Minecraft notifications when new stashes are found."))
               .defaultValue(true))
            .build()
      );
   private final Setting<RTPEndBaseFinder.Mode> notificationMode = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                        .name("notification-mode"))
                     .description("The mode to use for notifications."))
                  .defaultValue(RTPEndBaseFinder.Mode.Both))
               .visible(this.sendNotifications::get))
            .build()
      );
   private final Setting<Boolean> enableWebhook = this.sgWebhook
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("webhook"))
                  .description("Send webhook notifications when stashes are found"))
               .defaultValue(false))
            .build()
      );
   private final Setting<String> webhookUrl = this.sgWebhook
      .add(
         ((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)new meteordevelopment.meteorclient.settings.StringSetting.Builder()
                        .name("webhook-url"))
                     .description("Discord webhook URL"))
                  .defaultValue(""))
               .visible(this.enableWebhook::get))
            .build()
      );
   private final Setting<Boolean> selfPing = this.sgWebhook
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("self-ping"))
                     .description("Ping yourself in the webhook message"))
                  .defaultValue(false))
               .visible(this.enableWebhook::get))
            .build()
      );
   private final Setting<String> discordId = this.sgWebhook
      .add(
         ((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)((meteordevelopment.meteorclient.settings.StringSetting.Builder)new meteordevelopment.meteorclient.settings.StringSetting.Builder()
                        .name("discord-id"))
                     .description("Your Discord user ID for pinging"))
                  .defaultValue(""))
               .visible(() -> (Boolean)this.enableWebhook.get() && (Boolean)this.selfPing.get()))
            .build()
      );
   public List<RTPEndBaseFinder.EndStashChunk> foundStashes = new ArrayList<>();
   private final Set<ChunkPos> processedChunks = new HashSet<>();
   private long lastRtpTime = 0L;
   private final HttpClient httpClient = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(10L)).build();
   private final Random random = new Random();
   private long nextJumpTime = 0L;
   private long nextSneakTime = 0L;
   private long nextFullTurnTime = 0L;
   private long nextSmallLookTime = 0L;
   private boolean doingFullTurn = false;
   private float targetYaw = 0.0F;

   public RTPEndBaseFinder() {
      super(ZincAddon.Zinc, "RTPEndBaseFinder", "RTPs in the End and scans for stashes.");
   }

   public void onActivate() {
      this.foundStashes.clear();
      this.processedChunks.clear();
      this.lastRtpTime = 0L;
      this.resetBehavior();
   }

   private void resetBehavior() {
      long now = System.currentTimeMillis();
      this.nextJumpTime = now + 11000L + this.random.nextInt(5000);
      this.nextSneakTime = now + 11000L + this.random.nextInt(5000);
      this.nextFullTurnTime = now + 8000L + this.random.nextInt(7000);
      this.nextSmallLookTime = now + 2000L + this.random.nextInt(3000);
      this.doingFullTurn = false;
      if (this.mc.player != null) {
         this.targetYaw = this.mc.player.method_36454();
      }

      this.releaseAllKeys();
   }

   private void releaseAllKeys() {
      if (this.mc.options != null) {
         this.mc.options.jumpKey.setPressed(false);
         this.mc.options.sneakKey.setPressed(false);
      }
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null && this.mc.options != null) {
         long currentTime = System.currentTimeMillis();
         if (currentTime - this.lastRtpTime >= ((Integer)this.rtpInterval.get()).intValue() * 1000L) {
            ChatUtils.sendPlayerMsg("/rtp end");
            this.lastRtpTime = currentTime;
            this.resetBehavior();
         }

         this.handleHumanBehavior(currentTime);
      }
   }

   private void handleHumanBehavior(long currentTime) {
      if (currentTime > this.nextJumpTime && this.mc.player.method_24828()) {
         this.mc.options.jumpKey.setPressed(true);
         Executors.newSingleThreadScheduledExecutor().schedule(() -> {
            if (this.mc.options != null) {
               this.mc.options.jumpKey.setPressed(false);
            }
         }, 400 + this.random.nextInt(300), TimeUnit.MILLISECONDS);
         this.nextJumpTime = currentTime + 11000L + this.random.nextInt(5000);
      }

      if (currentTime > this.nextSneakTime) {
         this.mc.options.sneakKey.setPressed(true);
         Executors.newSingleThreadScheduledExecutor().schedule(() -> {
            if (this.mc.options != null) {
               this.mc.options.sneakKey.setPressed(false);
            }
         }, 2000 + this.random.nextInt(2000), TimeUnit.MILLISECONDS);
         this.nextSneakTime = currentTime + 11000L + this.random.nextInt(5000);
      }

      if (currentTime > this.nextFullTurnTime && !this.doingFullTurn) {
         this.doingFullTurn = true;
         this.targetYaw = this.mc.player.method_36454() + 360.0F;
         this.nextFullTurnTime = currentTime + 15000L + this.random.nextInt(10000);
      }

      if (currentTime > this.nextSmallLookTime) {
         if (!this.doingFullTurn || this.random.nextFloat() < 0.4F) {
            this.targetYaw = this.mc.player.method_36454() + (this.random.nextFloat() - 0.5F) * 80.0F;
            this.mc.player.method_36457(MathHelper.clamp((this.random.nextFloat() - 0.5F) * 50.0F, -50.0F, 40.0F));
         }

         this.nextSmallLookTime = currentTime + 2000L + this.random.nextInt(4000);
      }

      float yawDiff = MathHelper.wrapDegrees(this.targetYaw - this.mc.player.method_36454());
      float rotationSpeed = this.doingFullTurn ? 4.0F : 2.5F;
      float yawStep = MathHelper.clamp(yawDiff, -rotationSpeed, rotationSpeed);
      this.mc.player.method_36456(this.mc.player.method_36454() + yawStep);
      if (this.doingFullTurn && Math.abs(yawDiff) < 6.0F) {
         this.doingFullTurn = false;
      }
   }

   @EventHandler
   private void onChunkData(ChunkDataEvent event) {
      if (this.mc.player != null) {
         ChunkPos chunkPos = event.chunk().method_12004();
         if (!this.processedChunks.contains(chunkPos)) {
            RTPEndBaseFinder.EndStashChunk chunk = new RTPEndBaseFinder.EndStashChunk(chunkPos);
            boolean hasSpawner = false;

            for (int x = 0; x < 16; x++) {
               for (int z = 0; z < 16; z++) {
                  for (int y = 0; y < 80; y++) {
                     if (event.chunk().method_8320(new BlockPos(x, y, z)).method_26204() == Blocks.SPAWNER) {
                        chunk.spawners++;
                        hasSpawner = true;
                     }
                  }
               }
            }

            for (BlockEntity blockEntity : event.chunk().getBlockEntities().values()) {
               BlockEntityType<?> type = blockEntity.getType();
               if (((List)this.storageBlocks.get()).contains(type)) {
                  if (blockEntity instanceof ChestBlockEntity) {
                     chunk.chests++;
                  } else if (blockEntity instanceof BarrelBlockEntity) {
                     chunk.barrels++;
                  } else if (blockEntity instanceof ShulkerBoxBlockEntity) {
                     chunk.shulkers++;
                  } else if (blockEntity instanceof EnderChestBlockEntity) {
                     chunk.enderChests++;
                  } else if (blockEntity instanceof AbstractFurnaceBlockEntity) {
                     chunk.furnaces++;
                  } else if (blockEntity instanceof DispenserBlockEntity || blockEntity instanceof DropperBlockEntity) {
                     chunk.dispensersDroppers++;
                  } else if (blockEntity instanceof HopperBlockEntity) {
                     chunk.hoppers++;
                  }
               }
            }

            boolean isStash = (Boolean)this.criticalSpawner.get() && hasSpawner || chunk.getTotalNonSpawner() >= (Integer)this.minimumStorageCount.get();
            if (isStash) {
               this.processedChunks.add(chunkPos);
               String stashType = hasSpawner && this.criticalSpawner.get() ? "End spawner base" : "End stash";
               if ((Boolean)this.sendNotifications.get()) {
                  String toastTitle = "Found " + stashType + "!";
                  switch ((RTPEndBaseFinder.Mode)this.notificationMode.get()) {
                     case Chat:
                        this.info("Found (highlight)%s(default) at (highlight)%d, %d(default)", new Object[]{stashType, chunk.x, chunk.z});
                        break;
                     case Toast:
                        this.showToast(toastTitle);
                        break;
                     case Both:
                        this.info("Found (highlight)%s(default) at (highlight)%d, %d(default)", new Object[]{stashType, chunk.x, chunk.z});
                        this.showToast(toastTitle);
                  }
               }

               if ((Boolean)this.enableWebhook.get()) {
                  this.sendWebhookNotification(chunk, hasSpawner, "Found via automated scan");
               }

               if ((Boolean)this.disconnectOnBaseFind.get()) {
                  this.disconnectPlayer(stashType, chunk);
               }
            }
         }
      }
   }

   private void showToast(String message) {
      this.mc.getToastManager().add(new meteordevelopment.meteorclient.utils.render.MeteorToast.Builder(this.title).icon(Items.ENDER_CHEST).build());
   }

   private void disconnectPlayer(String stashType, RTPEndBaseFinder.EndStashChunk chunk) {
      this.toggle();
      Executors.newSingleThreadScheduledExecutor().schedule(() -> {
         if (this.mc.getNetworkHandler() != null) {
            this.mc.getNetworkHandler().getConnection().disconnect(Text.literal("END STASH FOUND AT " + chunk.x + ", " + chunk.z));
         }
      }, 1L, TimeUnit.SECONDS);
   }

   private void sendWebhookNotification(RTPEndBaseFinder.EndStashChunk chunk, boolean isCriticalSpawner, String detectionReason) {
      String url = ((String)this.webhookUrl.get()).trim();
      if (!url.isEmpty()) {
         CompletableFuture.runAsync(
            () -> {
               try {
                  String stashType = isCriticalSpawner ? "End Spawner Base" : "End Stash";
                  String jsonPayload = String.format(
                     "{\"content\":\"%s\",\"username\":\"Zinc End-Stashfinder\",\"embeds\":[{\"title\":\"\ud83c\udf0c End Stashfinder Alert\",\"description\":\"%s found at %d, %d\",\"color\":16711680}]}",
                     this.selfPing.get() ? "<@" + (String)this.discordId.get() + ">" : "",
                     stashType,
                     chunk.x,
                     chunk.z
                  );
                  HttpRequest request = HttpRequest.newBuilder()
                     .uri(URI.create(url))
                     .header("Content-Type", "application/json")
                     .POST(BodyPublishers.ofString(jsonPayload))
                     .build();
                  this.httpClient.send(request, BodyHandlers.ofString());
               } catch (Exception var7) {
               }
            }
         );
      }
   }

   public static class EndStashChunk {
      public ChunkPos chunkPos;
      public int x;
      public int z;
      public int chests;
      public int barrels;
      public int shulkers;
      public int enderChests;
      public int furnaces;
      public int dispensersDroppers;
      public int hoppers;
      public int spawners;

      public EndStashChunk(ChunkPos chunkPos) {
         this.chunkPos = chunkPos;
         this.x = chunkPos.x * 16 + 8;
         this.z = chunkPos.z * 16 + 8;
      }

      public int getTotalNonSpawner() {
         return this.chests + this.barrels + this.shulkers + this.enderChests + this.furnaces + this.dispensersDroppers + this.hoppers;
      }

      @Override
      public boolean equals(Object o) {
         if (this == o) {
            return true;
         } else if (o != null && this.getClass() == o.getClass()) {
            RTPEndBaseFinder.EndStashChunk that = (RTPEndBaseFinder.EndStashChunk)o;
            return Objects.equals(this.chunkPos, that.chunkPos);
         } else {
            return false;
         }
      }

      @Override
      public int hashCode() {
         return Objects.hash(this.chunkPos);
      }
   }

   public enum Mode {
      Chat,
      Toast,
      Both;
   }
}
