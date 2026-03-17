package com.batman.mod;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvents;
import net.minecraft.stat.Stats;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class GrapplingGunItem extends Item {
    public GrapplingGunItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack itemStack = user.getStackInHand(hand);

        // Play shooting sound
        world.playSound(null, user.getX(), user.getY(), user.getZ(),
                SoundEvents.ENTITY_ARROW_SHOOT, SoundCategory.PLAYERS,
                1.0f, 0.4f / (world.getRandom().nextFloat() * 0.4f + 0.8f));

        // Swing arm for firing animation
        user.swingHand(hand, true);

        if (!world.isClient) {
            // Create and shoot the grappling hook
            GrapplingHookEntity hook = new GrapplingHookEntity(world, user);
            hook.setVelocity(user, user.getPitch(), user.getYaw(), 0.0f, 5.0f, 0.0f);
            hook.setNoGravity(true); // No gravity - travels straight
            world.spawnEntity(hook);
        }

        user.incrementStat(Stats.USED.getOrCreateStat(this));

        // Cooldown of 20 ticks (1 second)
        user.getItemCooldownManager().set(this, 20);

        return TypedActionResult.success(itemStack, world.isClient());
    }
}
