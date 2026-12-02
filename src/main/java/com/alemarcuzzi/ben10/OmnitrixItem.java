package com.alemarcuzzi.ben10;

import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.entity.player.ServerPlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.world.World;

/** Right-click cycles the Omnitrix; sneak-right-click returns Ben to human form. */
public class OmnitrixItem extends Item {
    public OmnitrixItem(Properties properties) {
        super(properties);
    }

    @Override
    public ActionResult<ItemStack> use(World world, PlayerEntity player, Hand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (!world.isClientSide && player instanceof ServerPlayerEntity) {
            ServerPlayerEntity serverPlayer = (ServerPlayerEntity) player;
            if (player.isCrouching()) {
                Ben10Mod.setHuman(serverPlayer);
            } else {
                Ben10Mod.transformNext(serverPlayer);
            }
        }
        return ActionResult.sidedSuccess(stack, world.isClientSide);
    }
}
