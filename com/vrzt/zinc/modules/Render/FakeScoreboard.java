package com.vrzt.zinc.modules.Render;

import com.vrzt.zinc.ZincAddon;
import java.util.ArrayList;
import java.util.List;
import meteordevelopment.meteorclient.settings.Setting;
import meteordevelopment.meteorclient.settings.SettingGroup;
import meteordevelopment.meteorclient.settings.StringSetting.Builder;
import meteordevelopment.meteorclient.systems.modules.Module;
import net.minecraft.client.MinecraftClient;
import net.minecraft.scoreboard.ScoreAccess;
import net.minecraft.scoreboard.ScoreHolder;
import net.minecraft.scoreboard.Scoreboard;
import net.minecraft.scoreboard.ScoreboardCriterion;
import net.minecraft.scoreboard.ScoreboardDisplaySlot;
import net.minecraft.scoreboard.ScoreboardObjective;
import net.minecraft.scoreboard.Team;
import net.minecraft.scoreboard.ScoreboardCriterion.RenderType;
import net.minecraft.scoreboard.number.BlankNumberFormat;
import net.minecraft.text.MutableText;
import net.minecraft.text.Style;
import net.minecraft.text.Text;
import net.minecraft.text.TextColor;

public class FakeScoreboard extends Module {
   private static final String SCOREBOARD_NAME = "zinc_custom";
   private ScoreboardObjective customObjective;
   private ScoreboardObjective originalObjective;
   private final MinecraftClient mc = MinecraftClient.getInstance();
   private final SettingGroup sgStats = this.settings.getDefaultGroup();
   private final Setting<String> title = this.sgStats.add(((Builder)((Builder)new Builder().name("title")).defaultValue("Zinc on top")).build());
   private final Setting<String> money = this.sgStats.add(((Builder)((Builder)new Builder().name("money")).defaultValue("67")).build());
   private final Setting<String> shards = this.sgStats.add(((Builder)((Builder)new Builder().name("shards")).defaultValue("67")).build());
   private final Setting<String> kills = this.sgStats.add(((Builder)((Builder)new Builder().name("kills")).defaultValue("67")).build());
   private final Setting<String> deaths = this.sgStats.add(((Builder)((Builder)new Builder().name("deaths")).defaultValue("67")).build());
   private final Setting<String> keyall = this.sgStats.add(((Builder)((Builder)new Builder().name("keyall")).defaultValue("67")).build());
   private final Setting<String> playtime = this.sgStats.add(((Builder)((Builder)new Builder().name("playtime")).defaultValue("6h 7m")).build());
   private final Setting<String> team = this.sgStats.add(((Builder)((Builder)new Builder().name("team")).defaultValue("Zinc on top")).build());
   private final Setting<String> footer = this.sgStats.add(((Builder)((Builder)new Builder().name("footer")).defaultValue(" Zinc (67ms)")).build());

   public FakeScoreboard() {
      super(ZincAddon.Render, "FakeScoreboard", "FakeScoreboard By Vrzt");
   }

   public void onActivate() {
      if (this.mc.world != null && this.mc.player != null) {
         Scoreboard scoreboard = this.mc.world.method_8428();
         this.originalObjective = scoreboard.getObjectiveForSlot(ScoreboardDisplaySlot.SIDEBAR);
         this.updateScoreboard();
      }
   }

   public void onDeactivate() {
      if (this.mc.world != null) {
         Scoreboard scoreboard = this.mc.world.method_8428();
         if (this.originalObjective != null) {
            scoreboard.setObjectiveSlot(ScoreboardDisplaySlot.SIDEBAR, this.originalObjective);
         }

         if (this.customObjective != null) {
            scoreboard.removeObjective(this.customObjective);
         }

         this.customObjective = null;
      }
   }

   public void updateScoreboard() {
      if (this.mc.world != null) {
         Scoreboard scoreboard = this.mc.world.method_8428();
         if (this.customObjective != null) {
            scoreboard.removeObjective(this.customObjective);
         }

         this.customObjective = scoreboard.addObjective(
            "zinc_custom", ScoreboardCriterion.DUMMY, this.gradientTitle((String)this.title.get()), RenderType.INTEGER, false, BlankNumberFormat.INSTANCE
         );
         scoreboard.setObjectiveSlot(ScoreboardDisplaySlot.SIDEBAR, this.customObjective);
         List<MutableText> entries = this.generateEntriesText();
         List<Team> teams = new ArrayList<>();

         for (int i = 0; i < entries.size(); i++) {
            String teamName = "team_line_" + i;
            Team t = scoreboard.getTeam(teamName);
            if (t == null) {
               t = scoreboard.addTeam(teamName);
            }

            t.setPrefix((Text)entries.get(i));
            teams.add(t);
         }

         for (int i = 0; i < entries.size(); i++) {
            String holderName = "§" + i;
            ScoreHolder holder = ScoreHolder.fromName(holderName);
            scoreboard.removeScore(holder, this.customObjective);
            ScoreAccess score = scoreboard.getOrCreateScore(holder, this.customObjective);
            score.setScore(entries.size() - i);
            scoreboard.addScoreHolderToTeam(holder.getNameForScoreboard(), teams.get(i));
         }
      }
   }

   private List<MutableText> generateEntriesText() {
      return List.of(
         this.text(" "),
         this.colored("$ ", 65280).append(this.colored("Money: ", 16777215)).append(this.colored((String)this.money.get(), 65280)),
         this.colored("★ ", 10814460).append(this.colored("Shards: ", 16777215)).append(this.colored((String)this.shards.get(), 10814460)),
         this.colored("\ud83d\udde1 ", 16711680).append(this.colored("Kills: ", 16777215)).append(this.colored((String)this.kills.get(), 16711680)),
         this.colored("☠ ", 16545539).append(this.colored("Deaths: ", 16777215)).append(this.colored((String)this.deaths.get(), 16545539)),
         this.colored("⌛ ", 41727).append(this.colored("Keyall: ", 16777215)).append(this.colored((String)this.keyall.get(), 41727)),
         this.colored("⌚ ", 16770560).append(this.colored("Playtime: ", 16777215)).append(this.colored((String)this.playtime.get(), 16770560)),
         this.colored("\ud83e\ude93 ", 41727).append(this.colored("Team: ", 16777215)).append(this.colored((String)this.team.get(), 41727)),
         this.text(" "),
         this.footerText()
      );
   }

   private MutableText footerText() {
      String raw = (String)this.footer.get();
      int start = raw.indexOf(40);
      int end = raw.indexOf(41);
      if (start != -1 && end != -1 && end > start) {
         String region = raw.substring(0, start).trim();
         String pingValue = raw.substring(start + 1, end).trim();
         return this.colored(region + " ", 10526880)
            .append(this.colored("(", 10526880))
            .append(this.colored(pingValue, 41727))
            .append(this.colored(")", 10526880));
      } else {
         return this.colored(raw, 10526880);
      }
   }

   private MutableText colored(String text, int rgb) {
      return Text.literal(text).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
   }

   private MutableText text(String s) {
      return Text.literal(s);
   }

   private MutableText gradientTitle(String text) {
      return this.gradient(text, 31993, 50937);
   }

   private MutableText gradientFooter(String text) {
      return this.gradient(text, 50937, 31993);
   }

   private MutableText gradient(String text, int startColor, int endColor) {
      int startR = startColor >> 16 & 0xFF;
      int startG = startColor >> 8 & 0xFF;
      int startB = startColor & 0xFF;
      int endR = endColor >> 16 & 0xFF;
      int endG = endColor >> 8 & 0xFF;
      int endB = endColor & 0xFF;
      MutableText result = Text.empty();
      int len = Math.max(1, text.length());

      for (int i = 0; i < len; i++) {
         float t = (float)i / Math.max(len - 1, 1);
         int r = Math.round(startR + (endR - startR) * t);
         int g = Math.round(startG + (endG - startG) * t);
         int b = Math.round(startB + (endB - startB) * t);
         result.append(Text.literal(String.valueOf(text.charAt(i))).setStyle(Style.EMPTY.withColor(TextColor.fromRgb(r << 16 | g << 8 | b))));
      }

      return result;
   }
}
