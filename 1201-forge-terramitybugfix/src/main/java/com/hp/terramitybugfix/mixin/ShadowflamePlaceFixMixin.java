package com.hp.terramitybugfix.mixin;

import com.hp.terramitybugfix.config.TmBugfixConfig;
import net.mcreator.terramity.init.TerramityModBlocks;
import net.mcreator.terramity.procedures.ShadowflamePlaceProcedureProcedure;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraftforge.event.entity.player.PlayerInteractEvent;
import net.minecraftforge.registries.ForgeRegistries;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * 修复打火石点燃暗影火（ShadowflamePlaceProcedureProcedure）：
 * 1. 仅在点击方块顶面（Direction.UP）时点燃上方空气，防止点击侧面或底面却在顶上凭空生火；
 * 2. 正确在服务端广播打火石音效，并在生存模式下扣除 1 点打火石耐久；
 * 3. 阻止原版火同时生成与重复消费。
 */
@Mixin(value = ShadowflamePlaceProcedureProcedure.class, remap = false)
public abstract class ShadowflamePlaceFixMixin {
    private static final TagKey<Block> SHADOWFLAMMABLE_TAG = BlockTags.create(new ResourceLocation("forge", "shadowflammable"));
    private static final ResourceLocation FLINT_SOUND = new ResourceLocation("minecraft", "item.flintandsteel.use");

    @Inject(method = "onRightClickBlock", at = @At("HEAD"), cancellable = true)
    private static void terramitybugfix$safePlaceShadowflame(PlayerInteractEvent.RightClickBlock event, CallbackInfo ci) {
        if (!TmBugfixConfig.getCommon(TmBugfixConfig.COMMON.fixBlockAndMachineExploits)) {
            return;
        }
        ci.cancel();
        if (event == null || event.getFace() != Direction.UP) {
            return;
        }
        Player player = event.getEntity();
        if (player == null) {
            return;
        }
        InteractionHand hand = event.getHand();
        ItemStack stack = player.getItemInHand(hand);
        if (!stack.is(Items.FLINT_AND_STEEL)) {
            return;
        }
        BlockPos clickedPos = event.getPos();
        BlockPos abovePos = clickedPos.above();
        if (!event.getLevel().getBlockState(clickedPos).is(SHADOWFLAMMABLE_TAG) || !event.getLevel().isEmptyBlock(abovePos)) {
            return;
        }
        if (event.getLevel() instanceof ServerLevel serverLevel) {
            serverLevel.setBlock(abovePos, TerramityModBlocks.SHADOWFLAME.get().defaultBlockState(), 3);
            if (!player.getAbilities().instabuild) {
                stack.hurtAndBreak(1, player, p -> p.broadcastBreakEvent(hand));
            }
            SoundEvent sound = ForgeRegistries.SOUND_EVENTS.getValue(FLINT_SOUND);
            if (sound != null) {
                serverLevel.playSound(null, abovePos, sound, SoundSource.BLOCKS, 0.8F, serverLevel.random.nextFloat() * 0.4F + 0.8F);
            }
        }
        player.swing(hand, true);
        event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        event.setCanceled(true);
    }
}
