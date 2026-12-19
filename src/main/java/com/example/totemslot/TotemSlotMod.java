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

    // Индекс в PlayerInventory:
    // 9..17 — верхний ряд (9 = 1-я, 17 = 9-я/правая).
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

        // Жёсткая защита: трогаем только слоты инвентаря/хотбара (9..44)
        if (fromSlot < 9 || toSlot < 9 || fromSlot > 44 || toSlot > 44) return;

        client.gameMode.handleInventoryMouseClick(
                player.inventoryMenu.containerId,
                fromSlot, 0, ClickType.PICKUP, player
        );
        client.gameMode.handleInventoryMouseClick(
                player.inventoryMenu.containerId,
                toSlot, 0, ClickType.PICKUP, player
        );

        cooldown = 4;
    }

    // PlayerInventory (0..35) -> слот в PlayerScreenHandler
    // 0..8   (хотбар)        -> 36..44
    // 9..35  (основной инв.) -> 9..35 (номер совпадает!)
    private static int invIndexToContainerSlot(int invIndex) {
        return invIndex <= 8 ? 36 + invIndex : invIndex;
    }
}
