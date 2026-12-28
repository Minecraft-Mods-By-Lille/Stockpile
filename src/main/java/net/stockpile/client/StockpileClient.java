package net.stockpile.client;

import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.FishingRodItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.stockpile.StockpileMod;
import net.stockpile.init.ModItems;

@EventBusSubscriber(modid = StockpileMod.MODID, bus = EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class StockpileClient {
    /** Toy sword blade without a dyed_color component (ARGB). */
    private static final int UNDYED_TOY = 0xFFA0A0A0;

    private StockpileClient() {
    }

    @SubscribeEvent
    public static void registerItemColors(RegisterColorHandlersEvent.Item event) {
        // Layer 0 is the blade, layer 1 the untinted handle
        event.register((stack, layer) -> layer == 0 ? DyedItemColor.getOrDefault(stack, UNDYED_TOY) : -1,
                ModItems.TOY_SWORD.get());
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        ResourceLocation cast = ResourceLocation.withDefaultNamespace("cast");
        event.enqueueWork(() -> ModItems.ITEMS.getEntries().stream()
                .map(entry -> entry.get())
                .filter(item -> item instanceof FishingRodItem)
                .forEach(item -> ItemProperties.register(item, cast, (stack, level, entity, seed) -> cast(stack, entity))));
    }

    /** Same logic as the vanilla fishing rod. */
    private static float cast(ItemStack stack, LivingEntity entity) {
        if (entity == null) {
            return 0.0F;
        }
        boolean mainHand = entity.getMainHandItem() == stack;
        boolean offHand = entity.getOffhandItem() == stack;
        if (entity.getMainHandItem().getItem() instanceof FishingRodItem) {
            offHand = false;
        }
        return (mainHand || offHand) && entity instanceof Player player && player.fishing != null ? 1.0F : 0.0F;
    }
}
