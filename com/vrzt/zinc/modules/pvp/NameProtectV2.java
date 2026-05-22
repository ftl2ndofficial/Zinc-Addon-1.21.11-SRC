package com.vrzt.zinc.modules.pvp;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.DoubleSetting.Builder;
import meteordevelopment.meteorclient.systems.friends.Friends;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.text.Text;

public class NameProtectV2 extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   public final Setting<Double> range = this.sgGeneral
      .add(
         ((Builder)((Builder)new Builder().name("range")).description("Distance to hide other player nametags."))
            .defaultValue(64.0)
            .min(0.0)
            .sliderMax(128.0)
            .build()
      );
   public final Setting<Boolean> hideFriends = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)((meteordevelopment.meteorclient.settings.BoolSetting.Builder)new meteordevelopment.meteorclient.settings.BoolSetting.Builder()
                     .name("hide-friends"))
                  .description("Whether to hide friends' nametags as well."))
               .defaultValue(false))
            .build()
      );

   public NameProtectV2() {
      super(ZincAddon.pvp, "name-protect-v2", "Privacy mode: Hides player nametags based on range and friends.");
   }

   public Text getRenderText(PlayerEntity player) {
      if (!this.isActive() || this.mc.player == null) {
         return player.method_5476();
      }

      if (player == this.mc.player) {
         return player.method_5476();
      }

      if (!(Boolean)this.hideFriends.get() && Friends.get().isFriend(player)) {
         return player.method_5476();
      }

      double dist = this.mc.player.method_5739(player);
      return dist <= this.range.get() ? null : player.method_5476();
   }
}
