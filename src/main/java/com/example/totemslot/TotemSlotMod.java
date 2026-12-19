package com.example.totemslot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gui.screen.ingame.InventoryScreen;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.screen.slot.SlotActionType;

public class TotemSlotMod implements ClientModInitializer {

    // Индекс слота в PlayerInventory:
    // 0..8 = хотбар, 9..17 = верхний ряд, 18..26 = средний, 27..35 = нижний.
    // На скрине подсвечен слот верхнего ряда -> 9. Поменяй под себя.
    private static final int TARGET_SLOT = 9;

    // Ставить ли курсор на этот слот сразу при открытии инвентаря
    private static final boolean FOCUS_ON_OPEN = true;

    @Override
    public void onInitializeClient() {
        // 1) Когда открылся InventoryScreen — ставим курсор на целевой слот
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!FOCUS_ON_OPEN) return;
            if (screen instanceof InventoryScreen inv) {
                int containerSlot = invIndexToContainerSlot(TARGET_SLOT);
                inv.setFocusedSlot(inv.getScreenHandler().getSlot(containerSlot));
            }
        });

        // 2) Каждый тик, пока открыт инвентарь — следим, чтобы в целевом слоте был тотем
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.interactionManager == null) return;
            if (!(client.currentScreen instanceof InventoryScreen)) return;

            ClientPlayerEntity player = client.player;
            ItemStack target = player.getInventory().getStack(TARGET_SLOT);

            if (!target.isOf(Items.TOTEM_OF_UNDYING)) {
                pullTotemIntoSlot(client, player);
            }
        });
    }

    private static void pullTotemIntoSlot(MinecraftClient client, ClientPlayerEntity player) {
        if (client.interactionManager == null) return;

        // Ищем тотем в остальном инвентаре
        int totemInvIndex = -1;
        for (int i = 0; i < 36; i++) {
            if (i == TARGET_SLOT) continue;
            if (player.getInventory().getStack(i).isOf(Items.TOTEM_OF_UNDYING)) {
                totemInvIndex = i;
                break;
            }
        }
        if (totemInvIndex == -1) return;

        int fromSlot = invIndexToContainerSlot(totemInvIndex);
        int toSlot   = invIndexToContainerSlot(TARGET_SLOT);

        // PICKUP: поднять тотем -> положить в целевой слот
        client.interactionManager.clickSlot(
                player.playerScreenHandler.syncId,
                fromSlot, 0, SlotActionType.PICKUP, player
        );
        client.interactionManager.clickSlot(
                player.playerScreenHandler.syncId,
                toSlot, 0, SlotActionType.PICKUP, player
        );
    }

    // PlayerInventory (0..35) -> индекс слота в PlayerScreenHandler
    // 0..8   (хотбар)        -> 36..44
    // 9..35  (основной инв.) -> 0..26
    private static int invIndexToContainerSlot(int invIndex) {
        return invIndex <= 8 ? 36 + invIndex : invIndex - 9;
    }
}
