package com.vinlanx.explosionoverhaul;

import com.mojang.brigadier.CommandDispatcher;
import com.mojang.brigadier.arguments.FloatArgumentType;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import java.util.Arrays;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.SharedSuggestionProvider;
import net.minecraft.commands.arguments.coordinates.Vec3Argument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.phys.Vec3;

public class ModCommands {
   public static void register(CommandDispatcher<CommandSourceStack> dispatcher) {
      dispatcher.register(
         Commands.literal("modparticle")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(
               Commands.argument("pos", Vec3Argument.vec3())
                  .then(
                     Commands.argument("zone", IntegerArgumentType.integer(0, 1))
                        .then(
                           Commands.argument("power", FloatArgumentType.floatArg(1.0F))
                              .then(
                                 Commands.argument("scale", FloatArgumentType.floatArg(0.1F))
                                    .then(
                                       Commands.argument("count", IntegerArgumentType.integer(1))
                                          .executes(ctx -> {
                                             ServerLevel level = ctx.getSource().getLevel();
                                             Vec3 pos = Vec3Argument.getVec3(ctx, "pos");
                                             int zone = IntegerArgumentType.getInteger(ctx, "zone");
                                             float power = FloatArgumentType.getFloat(ctx, "power");
                                             float scale = FloatArgumentType.getFloat(ctx, "scale");
                                             int count = IntegerArgumentType.getInteger(ctx, "count");
                                             PacketHandler.TargetPoint targetPoint = new PacketHandler.TargetPoint(
                                                pos.x(), pos.y(), pos.z(), 256.0, level.dimension()
                                             );

                                             for (int i = 0; i < count; i++) {
                                                Vec3 motion = new Vec3(
                                                   (level.getRandom().nextDouble() - 0.5) * 0.5,
                                                   (level.getRandom().nextDouble() - 0.5) * 0.5,
                                                   (level.getRandom().nextDouble() - 0.5) * 0.5
                                                );
                                                float centerY = (float)pos.y;
                                                float maxRadius = Math.max(1.0F, power * 2.0F);
                                                float heightPercent = 0.0F;
                                                PacketHandler.INSTANCE.send(
                                                   PacketHandler.near(targetPoint),
                                                   new SpawnCustomGlowPacket(pos, motion, zone, power, scale, centerY, maxRadius, heightPercent)
                                                );
                                             }
                                             return 1;
                                          })
                                    )
                              )
                        )
                  )
            )
      );

      dispatcher.register(
         Commands.literal("spawnspark")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .executes(ctx -> {
               ServerPlayer player = ctx.getSource().getPlayerOrException();
               ServerLevel level = player.level();
               Vec3 pos = player.getEyePosition().add(player.getLookAngle().scale(2.0));
               RandomSource random = level.getRandom();

               for (int i = 0; i < 50; i++) {
                  level.sendParticles(
                     ModParticles.LINE_SPARK.get(),
                     pos.x(),
                     pos.y(),
                     pos.z(),
                     1,
                     (random.nextDouble() - 0.5) * 2.5,
                     (random.nextDouble() - 0.5) * 2.5,
                     (random.nextDouble() - 0.5) * 2.5,
                     1.0
                  );
               }

               ctx.getSource().sendSuccess(() -> Component.literal("Spawned 50 juicy sparks!"), true);
               return 1;
            })
      );

      dispatcher.register(
         Commands.literal("rescanchunks")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .executes(ctx -> {
               ctx.getSource().sendSuccess(
                  () -> Component.literal("§6[Explosion Overhaul] §eChunk scanning is disabled because block modification is off."),
                  false
               );
               return 1;
            })
      );

      dispatcher.register(
         Commands.literal("lowpasstest")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.argument("duration", IntegerArgumentType.integer(1, 600)).executes(ctx -> {
               ServerPlayer player = ctx.getSource().getPlayerOrException();
               int duration = IntegerArgumentType.getInteger(ctx, "duration");
               PacketHandler.INSTANCE.send(PacketHandler.player(player), new LowPassTestPacket(duration));
               ctx.getSource().sendSuccess(() -> Component.literal("Started low-pass test for " + duration + "s"), false);
               return 1;
            }))
      );

      dispatcher.register(
         Commands.literal("blurtesting")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(Commands.argument("duration", IntegerArgumentType.integer(1, 600)).executes(ctx -> {
               ServerPlayer player = ctx.getSource().getPlayerOrException();
               int duration = IntegerArgumentType.getInteger(ctx, "duration");
               PacketHandler.INSTANCE.send(PacketHandler.player(player), new BlurTestPacket(duration));
               ctx.getSource().sendSuccess(() -> Component.literal("Started blur test for " + duration + "s"), false);
               return 1;
            }))
      );

      dispatcher.register(
         Commands.literal("testcamerashake")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(
               Commands.argument("duration", IntegerArgumentType.integer(1, 600))
                  .then(Commands.argument("intensity", IntegerArgumentType.integer(1, 100)).executes(ctx -> {
                     ServerPlayer player = ctx.getSource().getPlayerOrException();
                     int duration = IntegerArgumentType.getInteger(ctx, "duration");
                     int intensityPercent = IntegerArgumentType.getInteger(ctx, "intensity");
                     float intensity = intensityPercent / 100.0F;
                     PacketHandler.INSTANCE.send(PacketHandler.player(player), new CameraShakeConcussionPacket(duration, intensity));
                     ctx.getSource().sendSuccess(
                        () -> Component.literal("Started camera shake test for " + duration + "s at " + intensityPercent + "% intensity"),
                        false
                     );
                     return 1;
                  }))
            )
      );

      dispatcher.register(
         Commands.literal("openaltest")
            .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
            .then(
               Commands.argument("target", StringArgumentType.word())
                  .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(Arrays.asList("deafness", "lowpass", "low_pass"), sb))
                  .then(
                     Commands.argument("state", StringArgumentType.word())
                        .suggests((ctx, sb) -> SharedSuggestionProvider.suggest(Arrays.asList("on", "off", "enable", "disable", "true", "false"), sb))
                        .executes(ctx -> {
                           String target = StringArgumentType.getString(ctx, "target").toLowerCase();
                           String state = StringArgumentType.getString(ctx, "state").toLowerCase();
                           boolean turnOn = state.equals("on") || state.equals("enable") || state.equals("true");
                           if (!target.equals("deafness") && !target.equals("lowpass") && !target.equals("low_pass")) {
                              ctx.getSource().sendFailure(Component.literal("Unknown target: " + target + ". Use 'deafness' or 'lowpass'."));
                              return 0;
                           }
                           ServerPlayer player = ctx.getSource().getPlayerOrException();
                           PacketHandler.INSTANCE.send(PacketHandler.player(player), new OpenALTogglePacket(target, turnOn));
                           ctx.getSource().sendSuccess(
                              () -> Component.literal("Sent OpenAL toggle to player: " + target + " -> " + (turnOn ? "ON" : "OFF")),
                              false
                           );
                           return 1;
                        })
                  )
            )
      );
   }
}
