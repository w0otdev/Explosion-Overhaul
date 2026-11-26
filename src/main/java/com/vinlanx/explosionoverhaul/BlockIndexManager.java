package com.vinlanx.explosionoverhaul;

import java.util.Collections;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

public class BlockIndexManager {
   public enum BlockType {
      LAMP,
      DRIPSTONE,
      GLASS
   }

   public static boolean isPlayerAuthorized(ServerPlayer player) {
      return false;
   }

   public static boolean isRescanMode() {
      return false;
   }

   public static void showRescanPrompt(ServerPlayer player) {
   }

   public static void startManualScan() {
   }

   public static void cancelManualScan() {
   }

   public static void loadExistingData() {
   }

   public static void startNewScan() {
   }

   public static List<BlockPos> getNearby(ServerLevel level, BlockPos center, int radius, BlockType type) {
      return Collections.emptyList();
   }

   public static List<String> getGlassBlacklistList() {
      return Collections.emptyList();
   }

   public static List<String> getDefaultGlassBlacklist() {
      return Collections.emptyList();
   }

   public static void setGlassBlacklistFromList(List<String> list) {
   }

   public static boolean isGlassBlockBlacklisted(Block block) {
      return true;
   }

   public static boolean isGlassBlockBlacklisted(BlockState state) {
      return true;
   }
}
