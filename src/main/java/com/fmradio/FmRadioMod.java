package com.fmradio;

import com.fmradio.item.PortableRadioItem;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.itemgroup.v1.ItemGroupEvents;
import net.minecraft.item.Item;
import net.minecraft.item.ItemGroups;
import net.minecraft.registry.Registries;
import net.minecraft.registry.Registry;
import net.minecraft.util.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/**
 * Common entrypoint. The radio item exists on both sides, but all audio and
 * screen code lives in the client package so dedicated servers stay clean.
 */
public final class FmRadioMod implements ModInitializer {
    public static final String MOD_ID = "fmradio";
    public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

    public static final Item PORTABLE_RADIO = Registry.register(
            Registries.ITEM,
            Identifier.of(MOD_ID, "portable_radio"),
            new PortableRadioItem(new Item.Settings().maxCount(1))
    );

    @Override
    public void onInitialize() {
        ItemGroupEvents.modifyEntriesEvent(ItemGroups.TOOLS).register(entries -> entries.add(PORTABLE_RADIO));
        LOGGER.info("[FM Radio] Loaded. Tune in, turn on, mine out.");
    }
}
