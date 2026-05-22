package com.vrzt.zinc.modules.esp;

import com.vrzt.zinc.ZincAddon;
import java.util.Map;
import java.util.Set;
import java.util.Map.Entry;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import meteordevelopment.meteorclient.events.render.Render3DEvent;
import meteordevelopment.meteorclient.events.world.BlockUpdateEvent;
import meteordevelopment.meteorclient.events.world.ChunkDataEvent;
import meteordevelopment.meteorclient.renderer.ShapeMode;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.Utils;
import meteordevelopment.meteorclient.utils.player.PlayerUtils;
import meteordevelopment.meteorclient.utils.render.RenderUtils;
import meteordevelopment.meteorclient.utils.render.color.Color;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.block.PointedDripstoneBlock;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.entity.Entity;
import net.minecraft.entity.mob.PillagerEntity;
import net.minecraft.entity.mob.SkeletonHorseEntity;
import net.minecraft.entity.passive.WanderingTraderEntity;
import net.minecraft.item.Items;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.state.property.Properties;
import net.minecraft.util.math.BlockPos;
import net.minecraft.util.math.ChunkPos;
import net.minecraft.util.math.Direction;
import net.minecraft.util.math.Direction.Axis;
import net.minecraft.util.math.random.Random;
import net.minecraft.world.chunk.Chunk;
import net.minecraft.world.chunk.WorldChunk;

public class ChunkFinder extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<Boolean> showCoords = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("show-coordinates")).description("Show coordinates in chat and notifications")).defaultValue(true))
            .build()
      );
   private final Setting<Integer> renderDistance = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("render-distance"))
                  .description("Hide detections further than this distance (in blocks)."))
               .defaultValue(512))
            .min(32)
            .sliderMax(2048)
            .build()
      );
   private final Setting<ChunkFinder.HoleMode> holeMode = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                     .name("hole-detection"))
                  .description("Detect chunks with or without holes"))
               .defaultValue(ChunkFinder.HoleMode.Both))
            .build()
      );
   private final Setting<SettingColor> chunkColor = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("chunk-color"))
               .description("Color of detected chunks"))
            .defaultValue(new SettingColor(0, 255, 0, 100))
            .build()
      );
   private final Setting<Boolean> showTracers = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("show-tracers")).description("Draw tracers to detected chunks")).defaultValue(false)).build());
   private final Setting<Integer> holeCheckRadius = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                        .name("hole-check-radius"))
                     .description("Blocks radius to check for holes"))
                  .defaultValue(8))
               .min(0)
               .max(64)
               .visible(() -> this.holeMode.get() == ChunkFinder.HoleMode.Without_Holes))
            .build()
      );
   private static final int DRIPSTONE_MIN_LENGTH = 7;
   private static final int STALAGMITE_MIN_LENGTH = 8;
   private static final int MIN_VINE_LENGTH = 20;
   private static final int MIN_KELP_LENGTH = 20;
   private static final int ROTATED_DEEPSLATE_THRESHOLD = 5;
   private static final int ENTITY_MAX_DISTANCE = 256;
   private static final int AREA_RADIUS = 2;
   private static final int MIN_Y_LEVEL = 16;
   private final Map<ChunkPos, ChunkFinder.DetectionInfo> detectedChunks = new ConcurrentHashMap<>();
   private final Set<ChunkPos> chunksWithBrokenBlocks = ConcurrentHashMap.newKeySet();
   private final Set<Integer> detectedEntities = ConcurrentHashMap.newKeySet();
   private final Set<ChunkPos> scannedChunks = ConcurrentHashMap.newKeySet();
   private ExecutorService threadPool;

   public ChunkFinder() {
      super(ZincAddon.esp, "chunk-finder", "Detects suspicious chunks [Donut SMP]");
   }

   public void onActivate() {
      this.clearData();
      this.threadPool = Executors.newFixedThreadPool(2);
      if (this.mc.world != null) {
         for (Chunk chunk : Utils.chunks()) {
            if (chunk instanceof WorldChunk worldChunk) {
               this.threadPool.submit(() -> this.scanChunk(worldChunk));
            }
         }
      }
   }

   public void onDeactivate() {
      if (this.threadPool != null) {
         this.threadPool.shutdownNow();
      }

      this.clearData();
   }

   private void clearData() {
      this.detectedChunks.clear();
      this.chunksWithBrokenBlocks.clear();
      this.detectedEntities.clear();
      this.scannedChunks.clear();
   }

   @EventHandler
   private void onChunkLoad(ChunkDataEvent event) {
      if (this.threadPool != null && !this.threadPool.isShutdown()) {
         this.threadPool.submit(() -> this.scanChunk(event.chunk()));
      }
   }

   @EventHandler
   private void onBlockUpdate(BlockUpdateEvent event) {
      if (event.pos.method_10264() > 16) {
         if (event.newState.method_26215()) {
            ChunkPos cp = new ChunkPos(event.pos);
            if (this.detectedChunks.containsKey(cp)) {
               this.chunksWithBrokenBlocks.add(cp);
            }
         }

         if (this.threadPool != null && !this.threadPool.isShutdown()) {
            this.threadPool.submit(() -> {
               if (event.newState.method_27852(Blocks.POINTED_DRIPSTONE)) {
                  this.checkDripstone(event.pos);
               }

               if (event.newState.method_27852(Blocks.VINE)) {
                  this.checkVine(event.pos);
               }

               if (event.newState.method_27852(Blocks.KELP) || event.newState.method_27852(Blocks.KELP_PLANT)) {
                  this.checkKelp(event.pos);
               }

               if (event.newState.method_27852(Blocks.DEEPSLATE)) {
                  this.checkRotatedDeepslate(event.pos);
               }
            });
         }
      }
   }

   @EventHandler
   private void onRender(Render3DEvent event) {
      if (this.mc.player != null && this.mc.world != null) {
         this.checkEntities();
         Color sideColor = new Color((Color)this.chunkColor.get());
         Color lineColor = new Color((Color)this.chunkColor.get()).a(255);

         for (Entry<ChunkPos, ChunkFinder.DetectionInfo> entry : this.detectedChunks.entrySet()) {
            ChunkPos cp = entry.getKey();
            BlockPos pos = entry.getValue().position;
            double distSq = PlayerUtils.squaredDistanceTo(pos.method_10263() + 0.5, pos.method_10264() + 0.5, pos.method_10260() + 0.5);
            if (!(distSq > (Integer)this.renderDistance.get() * (Integer)this.renderDistance.get())) {
               double x1 = cp.getStartX();
               double z1 = cp.getStartZ();
               double x2 = x1 + 16.0;
               double z2 = z1 + 16.0;
               double y = pos.method_10264();
               event.renderer.box(x1, y, z1, x2, y + 0.3, z2, sideColor, lineColor, ShapeMode.Both, 0);
               if ((Boolean)this.showTracers.get() && !this.chunksWithBrokenBlocks.contains(cp)) {
                  event.renderer.line(RenderUtils.center.x, RenderUtils.center.y, RenderUtils.center.z, x1 + 8.0, y + 0.15, z1 + 8.0, lineColor);
               }
            }
         }
      }
   }

   private void addDetection(BlockPos pos) {
      if (pos.method_10264() > 16) {
         ChunkPos chunkPos = new ChunkPos(pos);
         if (this.holeMode.get() != ChunkFinder.HoleMode.Without_Holes || !this.chunkHasHoles(chunkPos)) {
            for (ChunkPos existing : this.detectedChunks.keySet()) {
               if (Math.abs(existing.x - chunkPos.x) <= 2 && Math.abs(existing.z - chunkPos.z) <= 2) {
                  return;
               }
            }

            this.detectedChunks.put(chunkPos, new ChunkFinder.DetectionInfo(pos, System.currentTimeMillis()));
            if (this.mc.getSoundManager() != null && this.mc.player != null) {
               this.mc
                  .getSoundManager()
                  .play(
                     new PositionedSoundInstance(
                        SoundEvents.ENTITY_EXPERIENCE_ORB_PICKUP, SoundCategory.MASTER, 1.0F, 1.0F, Random.create(), this.mc.player.method_24515()
                     )
                  );
            }

            if ((Boolean)this.showCoords.get()) {
               this.mc
                  .getToastManager()
                  .add(
                     new meteordevelopment.meteorclient.utils.render.MeteorToast.Builder("ChunkFinder")
                        .icon(Items.CHEST)
                        .text("X: " + pos.method_10263() + " Z: " + pos.method_10260())
                        .build()
                  );
               this.info("§aChunkFinder §7———> §fX: %d Z: %d", new Object[]{pos.method_10263(), pos.method_10260()});
            }
         }
      }
   }

   private void scanChunk(WorldChunk chunk) {
      ChunkPos cpos = chunk.method_12004();
      if (this.scannedChunks.add(cpos)) {
         this.scanChunkForDripstone(chunk);
         this.scanChunkForVines(chunk);
         this.scanChunkForKelp(chunk);
         this.scanChunkForRotatedDeepslate(chunk);
      }
   }

   private void scanChunkForRotatedDeepslate(WorldChunk chunk) {
      int rotatedCount = 0;
      BlockPos firstFound = null;
      int xStart = chunk.method_12004().getStartX();
      int zStart = chunk.method_12004().getStartZ();

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = 17; y <= 319; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = chunk.method_8320(pos);
               if (state.method_27852(Blocks.DEEPSLATE) && state.method_28498(Properties.AXIS)) {
                  Axis axis = (Axis)state.method_11654(Properties.AXIS);
                  if (axis == Axis.X || axis == Axis.Z) {
                     rotatedCount++;
                     if (firstFound == null) {
                        firstFound = pos;
                     }

                     if (rotatedCount >= 5) {
                        this.addDetection(firstFound);
                        return;
                     }
                  }
               }
            }
         }
      }
   }

   private void scanChunkForKelp(WorldChunk chunk) {
      int xStart = chunk.method_12004().getStartX();
      int zStart = chunk.method_12004().getStartZ();

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = 17; y < 64; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               if (chunk.method_8320(pos).method_27852(Blocks.KELP) && this.getKelpLength(pos) >= 20) {
                  this.addDetection(pos);
               }
            }
         }
      }
   }

   private void scanChunkForDripstone(WorldChunk chunk) {
      int xStart = chunk.method_12004().getStartX();
      int zStart = chunk.method_12004().getStartZ();
      int topY = 319;

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = 17; y < topY; y++) {
               BlockPos pos = new BlockPos(x, y, z);
               BlockState state = chunk.method_8320(pos);
               if (state.method_27852(Blocks.POINTED_DRIPSTONE)) {
                  Direction dir = (Direction)state.method_11654(PointedDripstoneBlock.VERTICAL_DIRECTION);
                  if (dir == Direction.DOWN && this.getStalactiteLength(pos) >= 7) {
                     this.addDetection(pos);
                  } else if (dir == Direction.UP && this.getStalagmiteLength(pos) >= 8) {
                     this.addDetection(pos);
                  }
               }
            }
         }
      }
   }

   private void scanChunkForVines(WorldChunk chunk) {
      int xStart = chunk.method_12004().getStartX();
      int zStart = chunk.method_12004().getStartZ();
      int topY = 319;

      for (int x = xStart; x < xStart + 16; x++) {
         for (int z = zStart; z < zStart + 16; z++) {
            for (int y = topY - 1; y > 16; y--) {
               BlockPos pos = new BlockPos(x, y, z);
               if (chunk.method_8320(pos).method_27852(Blocks.VINE) && this.vineExtendsToY16(pos) && this.getVineLength(pos) >= 20) {
                  this.addDetection(pos);
               }
            }
         }
      }
   }

   private void checkRotatedDeepslate(BlockPos pos) {
      if (this.mc.world != null && pos.method_10264() > 16) {
         WorldChunk chunk = this.mc.world.method_8500(pos);
         if (chunk != null) {
            this.scanChunkForRotatedDeepslate(chunk);
         }
      }
   }

   private void checkDripstone(BlockPos pos) {
      if (this.mc.world != null && pos.method_10264() > 16) {
         BlockState state = this.mc.world.method_8320(pos);
         if (state.method_27852(Blocks.POINTED_DRIPSTONE)) {
            Direction dir = (Direction)state.method_11654(PointedDripstoneBlock.VERTICAL_DIRECTION);
            if (dir == Direction.DOWN && this.getStalactiteLength(pos) >= 7) {
               this.addDetection(pos);
            } else if (dir == Direction.UP && this.getStalagmiteLength(pos) >= 8) {
               this.addDetection(pos);
            }
         }
      }
   }

   private void checkVine(BlockPos pos) {
      if (pos.method_10264() > 16) {
         if (this.vineExtendsToY16(pos) && this.getVineLength(pos) >= 20) {
            this.addDetection(pos);
         }
      }
   }

   private void checkKelp(BlockPos pos) {
      if (pos.method_10264() > 16) {
         if (this.getKelpLength(pos) >= 20) {
            this.addDetection(pos);
         }
      }
   }

   private void checkEntities() {
      if (this.mc.world != null && this.mc.player != null) {
         for (Entity entity : this.mc.world.getEntities()) {
            if (entity.method_24515().method_10264() > 16
               && (entity instanceof PillagerEntity || entity instanceof WanderingTraderEntity || entity instanceof SkeletonHorseEntity)
               && this.mc.player.method_5739(entity) <= 256.0F
               && this.detectedEntities.add(entity.method_5628())) {
               this.addDetection(entity.method_24515());
            }
         }
      }
   }

   private boolean chunkHasHoles(ChunkPos cp) {
      if (this.mc.world != null && this.mc.world.method_8393(cp.x, cp.z)) {
         int air = 0;
         int total = 0;
         int radius = (Integer)this.holeCheckRadius.get();
         int cx = cp.getStartX() + 8;
         int cz = cp.getStartZ() + 8;

         for (int x = cx - radius; x <= cx + radius; x++) {
            for (int z = cz - radius; z <= cz + radius; z++) {
               for (int y = 60; y <= 70; y++) {
                  if (this.mc.world.method_8320(new BlockPos(x, y, z)).method_26215()) {
                     air++;
                  }

                  total++;
               }
            }
         }

         return total > 0 && (double)air / total > 0.1;
      } else {
         return false;
      }
   }

   private int getStalactiteLength(BlockPos tip) {
      if (this.mc.world == null) {
         return 0;
      }

      int l = 0;
      BlockPos p = tip;

      while (this.mc.world.method_8320(p).method_27852(Blocks.POINTED_DRIPSTONE)) {
         l++;
         p = p.down();
         if (p.method_10264() <= 16) {
            break;
         }
      }

      return l;
   }

   private int getStalagmiteLength(BlockPos tip) {
      if (this.mc.world == null) {
         return 0;
      }

      int l = 0;
      BlockPos p = tip;

      while (this.mc.world.method_8320(p).method_27852(Blocks.POINTED_DRIPSTONE)) {
         l++;
         p = p.up();
         if (p.method_10264() > 319) {
            break;
         }
      }

      return l;
   }

   private boolean vineExtendsToY16(BlockPos start) {
      if (this.mc.world == null) {
         return false;
      }

      for (BlockPos p = start; p.method_10264() >= 16; p = p.down()) {
         if (!this.mc.world.method_8320(p).method_27852(Blocks.VINE)) {
            return false;
         }

         if (p.method_10264() == 16) {
            return true;
         }
      }

      return false;
   }

   private int getVineLength(BlockPos start) {
      if (this.mc.world == null) {
         return 0;
      }

      int l = 0;

      for (BlockPos p = start; this.mc.world.method_8320(p).method_27852(Blocks.VINE); p = p.up()) {
         l++;
      }

      for (BlockPos var4 = start.down(); var4.method_10264() >= 16 && this.mc.world.method_8320(var4).method_27852(Blocks.VINE); var4 = var4.down()) {
         l++;
      }

      return l;
   }

   private int getKelpLength(BlockPos start) {
      if (this.mc.world == null) {
         return 0;
      }

      int l = 0;

      for (BlockPos p = start;
         this.mc.world.method_8320(p).method_27852(Blocks.KELP) || this.mc.world.method_8320(p).method_27852(Blocks.KELP_PLANT);
         p = p.up()
      ) {
         l++;
      }

      for (BlockPos var4 = start.down();
         var4.method_10264() >= 16
            && (this.mc.world.method_8320(var4).method_27852(Blocks.KELP) || this.mc.world.method_8320(var4).method_27852(Blocks.KELP_PLANT));
         var4 = var4.down()
      ) {
         l++;
      }

      return l;
   }

   public String getInfoString() {
      return this.detectedChunks.isEmpty() ? null : String.valueOf(this.detectedChunks.size());
   }

   private static class DetectionInfo {
      final BlockPos position;
      final long timestamp;

      DetectionInfo(BlockPos position, long timestamp) {
         this.position = position;
         this.timestamp = timestamp;
      }
   }

   public enum HoleMode {
      Without_Holes("Without Holes"),
      Both("Both");

      private final String name;

      HoleMode(String name) {
         this.name = name;
      }

      @Override
      public String toString() {
         return this.name;
      }
   }
}
