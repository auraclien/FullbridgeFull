package com.example.totemslot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.inventory.ClickType;

public class TotemSlotMod implements ClientModInitializer {

    // Индекс слота в инвентаре игрока:
    // 0..8 = хотбар, 9..17 = верхний ряд, 18..26 = средний, 27..35 = нижний.
    private static final int TARGET_SLOT = 9;

    // Ставить курсор на этот слот при открытии инвентаря
    private static final boolean FOCUS_ON_OPEN = true;

    @Override
    public void onInitializeClient() {
        // 1) При открытии InventoryScreen — наводим фокус на целевой слот
        ScreenEvents.AFTER_INIT.register((client, screen, w, h) -> {
            if (!FOCUS_ON_OPEN) return;
            if (screen instanceof InventoryScreen inv) {
                int containerSlot = invIndexToContainerSlot(TARGET_SLOT);
                inv.setFocusedSlot(inv.getMenu().getSlot(containerSlot));
            }
        });

        // 2) Каждый тик, пока открыт инвентарь — проверяем, что в целевом слоте тотем
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.gameMode == null) return;
            if (!(client.screen instanceof InventoryScreen)) return;

            LocalPlayer player = client.player;
            ItemStack target = player.getInventory().getItem(TARGET_SLOT);

            if (!target.is(Items.TOTEM_OF_UNDYING)) {
                pullTotemIntoSlot(client, player);
            }
        });
    }

    private static void pullTotemIntoSlot(Minecraft client, LocalPlayer player) {
        if (client.gameMode == null) return;

        int totemInvIndex = -1;
        for (int i = 0; i < 36; i++) {
            if (i == TARGET_SLOT) continue;
            if (player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                totemInvIndex = i;
                break;
            }
        }
        if (totemInvIndex == -1) return;

        int fromSlot = invIndexToContainerSlot(totemInvIndex);
        int toSlot   = invIndexToContainerSlot(TARGET_SLOT);

        client.gameMode.handleInventoryMouseClick(
                player.inventoryMenu.containerId,
                fromSlot, 0, ClickType.PICKUP, player
        );
        client.gameMode.handleInventoryMouseClick(
                player.inventoryMenu.containerId,
                toSlot, 0, ClickType.PICKUP, player
        );
    }

    // Инвентарь (0..35) -> слот в PlayerScreenHandler
    // 0..8 (хотбар) -> 36..44
    // 9..35 (основной) -> 0..26
    private static int invIndexToContainerSlot(int invIndex) {
        return invIndex <= 8 ? 36 + invIndex : invIndex - 9;
    }
}
