package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.IntSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.MinecraftClient;
import net.minecraft.entity.damage.DamageSource;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.registry.Registries;
import net.minecraft.util.Identifier;

public class JumpResetMacro extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final SettingGroup sgFilter = this.settings.createGroup("Filter");
   private final Setting<Integer> jumpDuration = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("jump-duration")).description("How long to hold jump key (in ms).")).defaultValue(100))
            .min(10)
            .sliderMax(500)
            .build()
      );
   private final Setting<Integer> jumpDelay = this.sgGeneral
      .add(
         ((Builder)((Builder)((Builder)new Builder().name("jump-delay")).description("Delay between jumps (in ms).")).defaultValue(300))
            .min(50)
            .sliderMax(1000)
            .build()
      );
   private final Setting<Boolean> requireOnGround = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("require-on-ground"))
                  .description("Only jump reset when on ground."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> chatFeedback = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("chat-feedback"))
                  .description("Displays a message in chat when the macro triggers."))
               .defaultValue(false))
            .build()
      );
   private final Setting<Boolean> onlyOnPlayers = this.sgFilter
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("only-on-players"))
                  .description("Only jump reset when hit by players."))
               .defaultValue(true))
            .build()
      );
   private final Setting<Boolean> onlyMeleeHits = this.sgFilter
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                        .name("only-melee-hits"))
                     .description("Only jump reset when hit by melee weapons."))
                  .defaultValue(false))
               .visible(this.onlyOnPlayers::get))
            .build()
      );
   private final Setting<JumpResetMacro.WeaponType> weaponType = this.sgFilter
      .add(
         ((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)((meteordevelopment.meteorclient.settings.EnumSetting.Builder)new meteordevelopment.meteorclient.settings.EnumSetting.Builder()
                        .name("weapon-type"))
                     .description("Type of weapon to trigger on."))
                  .defaultValue(JumpResetMacro.WeaponType.ANY_MELEE))
               .visible(() -> (Boolean)this.onlyOnPlayers.get() && (Boolean)this.onlyMeleeHits.get()))
            .build()
      );
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private boolean jumping = false;
   private long jumpStartTime = 0L;
   private long lastJumpTime = 0L;
   private int lastHurtTime = 0;
   private PlayerEntity lastAttacker = null;

   public JumpResetMacro() {
      super(ZincAddon.pvp, "jump-reset-macro", "Legit sprint reset after being hit.");
   }

   public void onActivate() {
      this.jumping = false;
      this.jumpStartTime = 0L;
      this.lastJumpTime = 0L;
      this.lastHurtTime = this.mc.player != null ? this.mc.player.field_6235 : 0;
      this.lastAttacker = null;
   }

   public void onDeactivate() {
      if (this.jumping && this.mc.options != null) {
         this.mc.options.jumpKey.setPressed(false);
         this.jumping = false;
      }

      this.lastHurtTime = 0;
      this.lastAttacker = null;
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null) {
         long currentTime = System.currentTimeMillis();
         if (this.mc.player.field_6235 > 0 && this.mc.player.field_6235 != this.lastHurtTime) {
            DamageSource source = this.mc.player.method_6081();
            PlayerEntity attacker = null;
            if (source != null && source.getAttacker() instanceof PlayerEntity) {
               attacker = (PlayerEntity)source.getAttacker();
            }

            boolean validAttacker = true;
            if ((Boolean)this.onlyOnPlayers.get()) {
               validAttacker = attacker != null;
               if (validAttacker && (Boolean)this.onlyMeleeHits.get()) {
                  validAttacker = this.isValidWeapon(attacker.method_6047());
               }
            }

            boolean groundValid = !(Boolean)this.requireOnGround.get() || this.mc.player.method_24828();
            boolean delayValid = currentTime - this.lastJumpTime >= ((Integer)this.jumpDelay.get()).intValue();
            if (validAttacker && groundValid && delayValid) {
               this.jumping = true;
               this.jumpStartTime = currentTime;
               this.lastJumpTime = currentTime;
               this.lastAttacker = attacker;
               this.mc.options.jumpKey.setPressed(true);
               if ((Boolean)this.chatFeedback.get()) {
                  if (attacker != null) {
                     this.info("Jump reset triggered by " + attacker.method_5477().getString(), new Object[0]);
                  } else {
                     this.info("Jump reset triggered", new Object[0]);
                  }
               }
            }
         }

         this.lastHurtTime = this.mc.player.field_6235;
         if (this.jumping && currentTime - this.jumpStartTime >= ((Integer)this.jumpDuration.get()).intValue()) {
            this.mc.options.jumpKey.setPressed(false);
            this.jumping = false;
         }
      }
   }

   private boolean isValidWeapon(ItemStack stack) {
      if (stack.isEmpty()) {
         return false;
      }

      Item item = stack.getItem();
      Identifier itemId = Registries.ITEM.method_10221(item);
      String itemPath = itemId.getPath().toLowerCase();
      switch ((JumpResetMacro.WeaponType)this.weaponType.get()) {
         case ANY_MELEE:
            return this.isMeleeWeapon(itemPath);
         case SWORDS_ONLY:
            return itemPath.contains("sword");
         case AXES_ONLY:
            return itemPath.contains("axe");
         case SWORDS_AND_AXES:
            return itemPath.contains("sword") || itemPath.contains("axe");
         case ALL_TOOLS:
            return itemPath.contains("sword")
               || itemPath.contains("axe")
               || itemPath.contains("pickaxe")
               || itemPath.contains("shovel")
               || itemPath.contains("hoe")
               || itemPath.contains("mace");
         default:
            return true;
      }
   }

   private boolean isMeleeWeapon(String itemPath) {
      return itemPath.contains("sword") || itemPath.contains("axe") || itemPath.contains("mace");
   }

   public String getInfoString() {
      if (this.jumping) {
         return "Jumping";
      } else {
         return this.lastAttacker != null ? this.lastAttacker.method_5477().getString() : null;
      }
   }

   private enum WeaponType {
      ANY_MELEE("Any Melee"),
      SWORDS_ONLY("Swords Only"),
      AXES_ONLY("Axes Only"),
      SWORDS_AND_AXES("Swords & Axes"),
      ALL_TOOLS("All Tools");

      private final String title;

      WeaponType(String title) {
         this.title = title;
      }

      @Override
      public String toString() {
         return this.title;
      }
   }
}
