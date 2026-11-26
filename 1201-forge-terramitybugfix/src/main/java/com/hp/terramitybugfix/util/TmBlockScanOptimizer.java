package com.hp.terramitybugfix.util;

import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunkSection;

/**
 * 基于 LevelChunkSection 调色板过滤（maybeHas）的高性能大范围稀疏方块扫描与替换工具：
 * 用于替代原模组单 tick 暴力枚举 97 万~204 万个坐标的三层嵌套循环，提速数百至上万倍且保持精准语义一致。
 */
public final class TmBlockScanOptimizer {
    private TmBlockScanOptimizer() {
    }

    /**
     * 在指定立方体半径内高速查找任意已加载区块中的目标方块（优先返回距离中心最近者）。
     */
    @Nullable
    public static BlockPos findNearestBlockFast(LevelAccessor world, int cx, int cy, int cz, int horizRadius, int vertRadius, Block target) {
        if (!(world instanceof Level level) || target == null) {
            return null;
        }
        int minX = cx - horizRadius;
        int maxX = cx + horizRadius;
        int minY = Math.max(level.getMinBuildHeight(), cy - vertRadius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, cy + vertRadius);
        int minZ = cz - horizRadius;
        int maxZ = cz + horizRadius;
        if (minY > maxY) {
            return null;
        }

        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;
        int minSecIdx = level.getSectionIndex(minY);
        int maxSecIdx = level.getSectionIndex(maxY);

        BlockPos best = null;
        double bestDistSq = Double.MAX_VALUE;

        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }
                ChunkAccess chunk = level.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
                if (chunk == null) {
                    continue;
                }
                LevelChunkSection[] sections = chunk.getSections();
                int baseX = chunkX << 4;
                int baseZ = chunkZ << 4;
                int xStart = Math.max(0, minX - baseX);
                int xEnd = Math.min(15, maxX - baseX);
                int zStart = Math.max(0, minZ - baseZ);
                int zEnd = Math.min(15, maxZ - baseZ);

                for (int secIdx = Math.max(0, minSecIdx); secIdx <= Math.min(sections.length - 1, maxSecIdx); secIdx++) {
                    LevelChunkSection section = sections[secIdx];
                    if (section == null || section.hasOnlyAir() || !section.maybeHas(state -> state.is(target))) {
                        continue;
                    }
                    int baseY = level.getSectionYFromSectionIndex(secIdx) << 4;
                    int yStart = Math.max(0, minY - baseY);
                    int yEnd = Math.min(15, maxY - baseY);
                    for (int ly = yStart; ly <= yEnd; ly++) {
                        int wy = baseY + ly;
                        double dy = wy - cy;
                        for (int lx = xStart; lx <= xEnd; lx++) {
                            int wx = baseX + lx;
                            double dx = wx - cx;
                            for (int lz = zStart; lz <= zEnd; lz++) {
                                if (section.getBlockState(lx, ly, lz).is(target)) {
                                    int wz = baseZ + lz;
                                    double dz = wz - cz;
                                    double dSq = dx * dx + dy * dy + dz * dz;
                                    if (dSq < bestDistSq) {
                                        bestDistSq = dSq;
                                        best = new BlockPos(wx, wy, wz);
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
        return best;
    }

    /**
     * 在指定球体半径内高速查找并替换稀疏目标方块，替代单 tick 97 万次暴力循环。
     */
    public static int replaceBlockInSphereFast(LevelAccessor world, double x, double y, double z, int radius, Block from, Block to) {
        if (!(world instanceof Level level) || from == null || to == null || radius <= 0) {
            return 0;
        }
        int cx = (int) Math.floor(x);
        int cy = (int) Math.floor(y);
        int cz = (int) Math.floor(z);
        int minX = cx - radius;
        int maxX = cx + radius;
        int minY = Math.max(level.getMinBuildHeight(), cy - radius);
        int maxY = Math.min(level.getMaxBuildHeight() - 1, cy + radius);
        int minZ = cz - radius;
        int maxZ = cz + radius;
        if (minY > maxY) {
            return 0;
        }

        int minChunkX = minX >> 4;
        int maxChunkX = maxX >> 4;
        int minChunkZ = minZ >> 4;
        int maxChunkZ = maxZ >> 4;
        int minSecIdx = level.getSectionIndex(minY);
        int maxSecIdx = level.getSectionIndex(maxY);
        double rSq = (double) radius * radius;

        List<BlockPos> matches = new ArrayList<>();
        for (int chunkX = minChunkX; chunkX <= maxChunkX; chunkX++) {
            for (int chunkZ = minChunkZ; chunkZ <= maxChunkZ; chunkZ++) {
                if (!level.hasChunk(chunkX, chunkZ)) {
                    continue;
                }
                ChunkAccess chunk = level.getChunk(chunkX, chunkZ, ChunkStatus.FULL, false);
                if (chunk == null) {
                    continue;
                }
                LevelChunkSection[] sections = chunk.getSections();
                int baseX = chunkX << 4;
                int baseZ = chunkZ << 4;
                int xStart = Math.max(0, minX - baseX);
                int xEnd = Math.min(15, maxX - baseX);
                int zStart = Math.max(0, minZ - baseZ);
                int zEnd = Math.min(15, maxZ - baseZ);

                for (int secIdx = Math.max(0, minSecIdx); secIdx <= Math.min(sections.length - 1, maxSecIdx); secIdx++) {
                    LevelChunkSection section = sections[secIdx];
                    if (section == null || section.hasOnlyAir() || !section.maybeHas(state -> state.is(from))) {
                        continue;
                    }
                    int baseY = level.getSectionYFromSectionIndex(secIdx) << 4;
                    int yStart = Math.max(0, minY - baseY);
                    int yEnd = Math.min(15, maxY - baseY);
                    for (int ly = yStart; ly <= yEnd; ly++) {
                        int wy = baseY + ly;
                        double dy = wy - y;
                        double dySq = dy * dy;
                        for (int lx = xStart; lx <= xEnd; lx++) {
                            int wx = baseX + lx;
                            double dx = wx - x;
                            double dxSq = dx * dx;
                            for (int lz = zStart; lz <= zEnd; lz++) {
                                int wz = baseZ + lz;
                                double dz = wz - z;
                                if (dxSq + dySq + dz * dz <= rSq && section.getBlockState(lx, ly, lz).is(from)) {
                                    matches.add(new BlockPos(wx, wy, wz));
                                }
                            }
                        }
                    }
                }
            }
        }
        BlockState replacement = to.defaultBlockState();
        for (BlockPos pos : matches) {
            level.setBlock(pos, replacement, 3);
        }
        return matches.size();
    }
}
