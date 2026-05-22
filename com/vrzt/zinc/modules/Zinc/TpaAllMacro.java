package com.vrzt.zinc.modules.Zinc;

import com.vrzt.zinc.ZincAddon;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import meteordevelopment.meteorclient.events.world.TickEvent.Pre;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.EnumSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import meteordevelopment.meteorclient.utils.player.ChatUtils;
import meteordevelopment.orbit.EventHandler;
import net.minecraft.client.network.ClientPlayNetworkHandler;

public class TpaAllMacro extends Module {
   private final SettingGroup sgGeneral = this.settings.getDefaultGroup();
   private final Setting<TpaAllMacro.TpaType> tpaType = this.sgGeneral
      .add(((Builder)((Builder)((Builder)new Builder().name("tpa-type")).description("Command to use.")).defaultValue(TpaAllMacro.TpaType.TPA)).build());
   private final Setting<Integer> delay = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)((meteordevelopment.meteorclient.settings.IntSetting.Builder)new meteordevelopment.meteorclient.settings.IntSetting.Builder()
                     .name("delay"))
                  .description("Ticks between command sends."))
               .defaultValue(20))
            .min(20)
            .sliderMax(200)
            .build()
      );
   private final Setting<List<String>> blacklist = this.sgGeneral
      .add(
         ((meteordevelopment.meteorclient.settings.StringListSetting.Builder)((meteordevelopment.meteorclient.settings.StringListSetting.Builder)((meteordevelopment.meteorclient.settings.StringListSetting.Builder)new meteordevelopment.meteorclient.settings.StringListSetting.Builder()
                     .name("blacklist"))
                  .description("Players to skip."))
               .defaultValue(List.of("x")))
            .build()
      );
   private int tickCounter = 0;
   private final List<String> onlinePlayers = new ArrayList<>();
   private int currentIndex = 0;
   private boolean listInitialized = false;

   public TpaAllMacro() {
      super(ZincAddon.Zinc, "TpaAllMacro", "Randomly cycles through players and sends TPA requests.");
   }

   public void onActivate() {
      this.tickCounter = 0;
      this.currentIndex = 0;
      this.onlinePlayers.clear();
      this.listInitialized = false;
      this.info("Starting TPA Macro loop.", new Object[0]);
   }

   @EventHandler
   private void onTick(Pre event) {
      if (this.mc.player != null && this.mc.world != null) {
         if (!this.listInitialized || this.currentIndex >= this.onlinePlayers.size()) {
            this.onlinePlayers.clear();
            ClientPlayNetworkHandler networkHandler = this.mc.getNetworkHandler();
            if (networkHandler == null) {
               return;
            }

            networkHandler.getPlayerList().forEach(info -> {
               String name = info.getProfile().name();
               String selfName = this.mc.player.method_7334().name();
               if (name != null && !name.equals(selfName) && !((List)this.blacklist.get()).contains(name)) {
                  this.onlinePlayers.add(name);
               }
            });
            Collections.shuffle(this.onlinePlayers);
            this.currentIndex = 0;
            this.listInitialized = true;
            if (this.onlinePlayers.isEmpty()) {
               this.warning("No valid players found. Retrying in next tick...", new Object[0]);
               return;
            }

            this.info("Targeting " + this.onlinePlayers.size() + " players in random order.", new Object[0]);
         }

         this.tickCounter++;
         if (this.tickCounter >= (Integer)this.delay.get() && this.currentIndex < this.onlinePlayers.size()) {
            String target = this.onlinePlayers.get(this.currentIndex++);
            String command = (this.tpaType.get() == TpaAllMacro.TpaType.TPA ? "/tpa " : "/tpahere ") + target;
            ChatUtils.sendPlayerMsg(command);
            this.tickCounter = 0;
         }
      }
   }

   public enum TpaType {
      TPA,
      TPAHERE;
   }
}
