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

    // Слот в инвентаре игрока:
    // 9..17 — верхний ряд (9 = 1-я ячейка, 17 = 9-я/правая).
    // На твоём скрине курсор в правой ячейке -> 17.
    private static final int TARGET_SLOT = 17;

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
            ItemStack target = player.getInventory().getItem(TARGET_SLOT);

            if (!target.is(Items.TOTEM_OF_UNDYING)) {
                pullTotemIntoSlot(client, player);
            }
        });
    }

    private void pullTotemIntoSlot(Minecraft client, LocalPlayer player) {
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

        // Защита: не кликаем по крафт-сетке (слоты окна 0..4)
        if (fromSlot < 5 || toSlot < 5) return;

        client.gameMode.handleInventoryMouseClick(
                player.inventoryMenu.containerId,
                fromSlot, 0, ClickType.PICKUP, player
        );
        client.gameMode.handleInventoryMouseClick(
                player.inventoryMenu.containerId,
                toSlot, 0, ClickType.PICKUP, player
        );

        // Пауза, чтобы не было мигания/спама
        cooldown = 4;
    }

    private static int invIndexToContainerSlot(int invIndex) {
        return invIndex <= 8 ? 36 + invIndex : invIndex - 9;
    }
}
