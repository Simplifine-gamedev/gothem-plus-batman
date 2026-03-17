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

public class SmokeGrenadeItem extends Item {
    public SmokeGrenadeItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        ItemStack itemStack = user.getStackInHand(hand);

        // Play throw sound
        world.playSound(null, user.getX(), user.getY(), user.getZ(),
            SoundEvents.ENTITY_SNOWBALL_THROW, SoundCategory.NEUTRAL, 0.5F, 0.4F / (world.getRandom().nextFloat() * 0.4F + 0.8F));

        // Swing arm for throwing animation
        user.swingHand(hand, true);

        if (!world.isClient) {
            SmokeGrenadeEntity grenade = new SmokeGrenadeEntity(world, user);
            grenade.setItem(itemStack);
            grenade.setVelocity(user, user.getPitch(), user.getYaw(), 0.0F, 1.2F, 1.0F);
            world.spawnEntity(grenade);
        }

        user.incrementStat(Stats.USED.getOrCreateStat(this));

        // Consume item unless in creative mode
        if (!user.getAbilities().creativeMode) {
            itemStack.decrement(1);
        }

        return TypedActionResult.success(itemStack, world.isClient());
    }
}
