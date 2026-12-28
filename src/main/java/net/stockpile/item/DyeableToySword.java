package net.stockpile.item;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.EntityTypeTags;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Interaction;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.enchantment.EnchantmentHelper;

/**
 * A toy sword that knocks back and never hurts. Its colour is the vanilla dyed_color component.
 * <p>
 * Vanilla only knocks back when damage is dealt, so the vanilla attack is cancelled and the
 * knockback of a normal sword hit is applied here.
 */
public class DyeableToySword extends SwordItem {
    /** The knockback vanilla gives every damaging hit (LivingEntity.hurt). */
    private static final float HIT_KNOCKBACK = 0.4F;

    public DyeableToySword(Tier tier, Properties properties) {
        super(tier, properties);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        // Vanilla handles what a hit does without damage: registering the click, sending a fireball back
        if (entity instanceof Interaction || entity.getType().is(EntityTypeTags.REDIRECTABLE_PROJECTILE)) {
            return false;
        }
        // An armour stand is a LivingEntity, but vanilla never pushes it
        if (player.level() instanceof ServerLevel level && entity instanceof LivingEntity target
                && !(target instanceof ArmorStand)) {
            bonk(level, stack, player, target);
        }
        // Cancel the vanilla attack: no damage, whatever the player has (Strength, crits, enchantments)
        return true;
    }

    private static void bonk(ServerLevel level, ItemStack stack, Player player, LivingEntity target) {
        DamageSource source = player.damageSources().playerAttack(player);
        if (!target.isAttackable() || target.skipAttackInteraction(player) || target.isDeadOrDying()
                || target.isInvulnerableTo(source) || target.isDamageSourceBlocked(source)) {
            return;
        }
        // PvP setting and team friendly fire, and players who cannot be hurt
        if (target instanceof Player other && (other.getAbilities().invulnerable || !other.canHarmPlayer(player))) {
            return;
        }

        // Same cooldown curve as vanilla attack damage, so spamming is weak
        float charge = player.getAttackStrengthScale(0.5F);
        float power = 0.2F + charge * charge * 0.8F;
        boolean sprintHit = player.isSprinting() && charge > 0.9F;

        double x = Mth.sin(player.getYRot() * Mth.DEG_TO_RAD);
        double z = -Mth.cos(player.getYRot() * Mth.DEG_TO_RAD);
        target.knockback(HIT_KNOCKBACK * power, player.getX() - target.getX(), player.getZ() - target.getZ());

        // Knockback enchantment, attack knockback attribute and sprinting, as in Player.attack
        float extra = EnchantmentHelper.modifyKnockback(level, stack, target, source,
                (float) player.getAttributeValue(Attributes.ATTACK_KNOCKBACK)) + (sprintHit ? 1.0F : 0.0F);
        if (extra > 0.0F) {
            target.knockback(extra * 0.5F * power, x, z);
            player.setDeltaMovement(player.getDeltaMovement().multiply(0.6, 1.0, 0.6));
            player.setSprinting(false);
        }
        target.hurtMarked = true; // sends the new movement to clients, needed for players

        level.playSound(null, player.getX(), player.getY(), player.getZ(),
                sprintHit ? SoundEvents.PLAYER_ATTACK_KNOCKBACK : SoundEvents.PLAYER_ATTACK_WEAK,
                player.getSoundSource(), 1.0F, 1.0F);
        player.resetAttackStrengthTicker();
        player.causeFoodExhaustion(0.1F);
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
    }
}
