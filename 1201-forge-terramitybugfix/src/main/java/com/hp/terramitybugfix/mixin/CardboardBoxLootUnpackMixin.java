package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.util.TmBugfixHelpers;
import java.util.function.Supplier;
import net.mcreator.terramity.world.inventory.CardboardBoxStorageMenu;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复结构容器菜单 CardboardBoxStorageMenu 打开时未以 ServerPlayer 上下文解包战利品表的缺陷（MCR-63）：
 * 在构造器末尾检查绑定的 RandomizableContainerBlockEntity（terramity:cardboard_box 与 cardboard_box_marked），
 * 对非旁观者 ServerPlayer 提前调用 unpackLootTable(serverPlayer)，避免后续同步槽位时退化为 unpackLootTable(null)
 * 导致丢失玩家实体上下文、幸运加成与 GENERATE_LOOT 进度触发。
 */
@Mixin(value = CardboardBoxStorageMenu.class, remap = false)
public abstract class CardboardBoxLootUnpackMixin {
    @Shadow
    @Final
    public Level world;

    @Shadow
    public int x;

    @Shadow
    public int y;

    @Shadow
    public int z;

    @Shadow
    private Supplier<Boolean> boundItemMatcher;

    @Shadow
    private Entity boundEntity;

    @Shadow
    private BlockEntity boundBlockEntity;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void terramitybugfix$unpackLootTableWithServerPlayer(
            int id,
            Inventory inv,
            FriendlyByteBuf extraData,
            CallbackInfo ci
    ) {
        TmBugfixHelpers.unpackBoundContainerLootTable(
                inv,
                this.world,
                this.boundBlockEntity,
                extraData != null && this.boundItemMatcher == null && this.boundEntity == null,
                this.x,
                this.y,
                this.z
        );
    }
}
