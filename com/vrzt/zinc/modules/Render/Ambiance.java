package com.vrzt.zinc.modules.Render;

import com.vrzt.zinc.ZincAddon;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.BoolSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.render.color.SettingColor;

public class Ambiance extends Module {
   private final SettingGroup sgFog = this.settings.createGroup("Fog");
   public final Setting<Boolean> fogEnabled = this.sgFog.add(((Builder)((Builder)new Builder().name("custom-fog")).defaultValue(true)).build());
   public final Setting<Double> fogStart = this.sgFog
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("fog-start"))
               .defaultValue(0.0)
               .min(0.0)
               .sliderMax(500.0)
               .visible(this.fogEnabled::get))
            .build()
      );
   public final Setting<Double> fogEnd = this.sgFog
      .add(
         ((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)((meteordevelopment.meteorclient.settings.DoubleSetting.Builder)new meteordevelopment.meteorclient.settings.DoubleSetting.Builder()
                  .name("fog-end"))
               .defaultValue(100.0)
               .min(0.0)
               .sliderMax(1000.0)
               .visible(this.fogEnabled::get))
            .build()
      );
   public final Setting<SettingColor> fogColor = this.sgFog
      .add(
         ((meteordevelopment.meteorclient.settings.ColorSetting.Builder)((meteordevelopment.meteorclient.settings.ColorSetting.Builder)new meteordevelopment.meteorclient.settings.ColorSetting.Builder()
                  .name("fog-color"))
               .defaultValue(new SettingColor(255, 255, 255))
               .visible(this.fogEnabled::get))
            .build()
      );

   public Ambiance() {
      super(ZincAddon.Render, "Ambiance", "Custom atmosphere and weather.");
   }
}
