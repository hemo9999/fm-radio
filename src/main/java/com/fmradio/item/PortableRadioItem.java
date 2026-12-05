package com.fmradio.item;

import com.fmradio.FmRadioMod;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.Item;
import net.minecraft.item.ItemStack;
import net.minecraft.util.Hand;
import net.minecraft.util.TypedActionResult;
import net.minecraft.world.World;

public class PortableRadioItem extends Item {
    public PortableRadioItem(Settings settings) {
        super(settings);
    }

    @Override
    public TypedActionResult<ItemStack> use(World world, PlayerEntity user, Hand hand) {
        if (world.isClient()) {
            openRadioScreen();
        }
        return TypedActionResult.success(user.getStackInHand(hand));
    }

    /**
     * Loaded reflectively so this common class never links against client-only
     * Minecraft classes on a dedicated server.
     */
    private static void openRadioScreen() {
        try {
            Class.forName("com.fmradio.client.FmRadioClient")
                    .getMethod("openRadioScreen")
                    .invoke(null);
        } catch (ReflectiveOperationException e) {
            FmRadioMod.LOGGER.error("Unable to open the radio screen", e);
        }
    }
}
