package com.example.totemslot;

import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.inventory.ClickType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

public class TotemSlotMod implements ClientModInitializer {

    // Слот в инвентаре (Inventory.getItem):
    // 9..17 — верхний ряд. 3-я ячейка верхнего ряда = 11.
    private static final int TARGET_INV_SLOT = 11;

    // В меню (AbstractContainerMenu) основной инвентарь начинается с 9:
    // слот окна = TARGET_INV_SLOT (т.к. 9..35 совпадают по номеру).
    private int cooldown = 0;

    @Override
    public void onInitializeClient() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (client.player == null || client.gameMode == null) return;
            if (!(client.screen instanceof InventoryScreen)) return;

            if (cooldown > 0) {
                cooldown--;
                return;
            }

            LocalPlayer player = client.player;
            ItemStack target = player.getInventory().getItem(TARGET_INV_SLOT);

            // Переносим только если слот пустой (или там не тотем)
            if (target.isEmpty()) {
                moveTotemToTarget(client, player);
            }
        });
    }

    private void moveTotemToTarget(Minecraft client, LocalPlayer player) {
        int totemInvIndex = -1;

        // Ищем тотем в основном инвентаре (9..35) и хотбаре (0..8)
        for (int i = 0; i < 36; i++) {
            if (i == TARGET_INV_SLOT) continue;
            if (player.getInventory().getItem(i).is(Items.TOTEM_OF_UNDYING)) {
                totemInvIndex = i;
                break;
            }
        }

        if (totemInvIndex == -1) return;

        // Пересчёт индекса Inventory -> слот AbstractContainerMenu
        int fromSlot = invToMenuSlot(totemInvIndex);
        int toSlot   = invToMenuSlot(TARGET_INV_SLOT);

        // Защита: только слоты 9..44 (инвентарь + хотбар), не крафт/броня
        if (fromSlot < 9 || toSlot < 9) return;

        // Берём тотем
        client.gameMode.handleInventoryMouseClick(
                player.inventoryMenu.containerId,
                fromSlot, 0, ClickType.PICKUP, player
        );
        // Кладём в целевой слот
        client.gameMode.handleInventoryMouseClick(
                player.inventoryMenu.containerId,
                toSlot, 0, ClickType.PICKUP, player
        );

        // Пауза 5 тиков, чтобы не спамить и не было мигания
        cooldown = 5;
    }

    // Индекс Inventory (0..35) -> слот AbstractContainerMenu (9..44)
    // 0..8 (хотбар) -> 36..44
    // 9..35 (основной) -> 9..35 (совпадает)
    private static int invToMenuSlot(int invIndex) {
        return invIndex <= 8 ? 36 + invIndex : invIndex;
    }
}
