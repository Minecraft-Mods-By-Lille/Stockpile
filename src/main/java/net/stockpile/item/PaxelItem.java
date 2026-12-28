package net.stockpile.item;

import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.DiggerItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;
import net.stockpile.StockpileMod;

/**
 * Pickaxe, axe and shovel in one. Mining, speed, tier limits and durability come from the vanilla
 * tool component; the right click actions come from NeoForge item abilities.
 */
public class PaxelItem extends DiggerItem {
    public static final TagKey<Block> MINEABLE = TagKey.create(Registries.BLOCK,
            ResourceLocation.fromNamespaceAndPath(StockpileMod.MODID, "mineable/paxel"));

    public PaxelItem(Tier tier, Properties properties) {
        super(tier, MINEABLE, properties);
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ItemAbilities.DEFAULT_PICKAXE_ACTIONS.contains(ability)
                || ItemAbilities.DEFAULT_AXE_ACTIONS.contains(ability)
                || ItemAbilities.DEFAULT_SHOVEL_ACTIONS.contains(ability);
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        Player player = context.getPlayer();
        // Let a shield in the off hand be raised, as vanilla axes do
        if (player != null && context.getHand() == InteractionHand.MAIN_HAND
                && player.getOffhandItem().is(Items.SHIELD) && !player.isSecondaryUseActive()) {
            return InteractionResult.PASS;
        }

        BlockState state = level.getBlockState(pos);
        BlockState result;
        if ((result = state.getToolModifiedState(context, ItemAbilities.AXE_STRIP, false)) != null) {
            play(context, SoundEvents.AXE_STRIP);
        } else if ((result = state.getToolModifiedState(context, ItemAbilities.AXE_SCRAPE, false)) != null) {
            play(context, SoundEvents.AXE_SCRAPE);
            level.levelEvent(player, 3005, pos, 0);
        } else if ((result = state.getToolModifiedState(context, ItemAbilities.AXE_WAX_OFF, false)) != null) {
            play(context, SoundEvents.AXE_WAX_OFF);
            level.levelEvent(player, 3004, pos, 0);
        } else if (context.getClickedFace() == Direction.DOWN) {
            return InteractionResult.PASS;
        } else if ((result = state.getToolModifiedState(context, ItemAbilities.SHOVEL_FLATTEN, false)) != null
                && level.getBlockState(pos.above()).isAir()) {
            play(context, SoundEvents.SHOVEL_FLATTEN);
        } else if ((result = state.getToolModifiedState(context, ItemAbilities.SHOVEL_DOUSE, false)) != null) {
            if (!level.isClientSide) {
                level.levelEvent(null, 1009, pos, 0);
            }
        } else {
            return InteractionResult.PASS;
        }

        ItemStack stack = context.getItemInHand();
        if (player instanceof ServerPlayer serverPlayer) {
            CriteriaTriggers.ITEM_USED_ON_BLOCK.trigger(serverPlayer, pos, stack);
        }
        level.setBlock(pos, result, 11);
        level.gameEvent(GameEvent.BLOCK_CHANGE, pos, GameEvent.Context.of(player, result));
        if (player != null) {
            stack.hurtAndBreak(1, player, LivingEntity.getSlotForHand(context.getHand()));
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }

    private static void play(UseOnContext context, SoundEvent sound) {
        context.getLevel().playSound(context.getPlayer(), context.getClickedPos(), sound, SoundSource.BLOCKS, 1.0F, 1.0F);
    }
}
