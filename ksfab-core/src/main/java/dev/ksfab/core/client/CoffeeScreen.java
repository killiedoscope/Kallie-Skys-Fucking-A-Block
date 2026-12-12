package dev.ksfab.core.client;

import dev.ksfab.core.KSFABCore;
import dev.ksfab.core.coffee.Coffee;
import dev.ksfab.core.coffee.CoffeeMenu;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterMenuScreensEvent;

@EventBusSubscriber(modid = KSFABCore.ID, value = Dist.CLIENT)
public final class CoffeeScreen extends AbstractContainerScreen<CoffeeMenu> {
    public CoffeeScreen(CoffeeMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title);
        imageHeight = 187;
        inventoryLabelY = 94;
    }

    @SubscribeEvent
    public static void register(RegisterMenuScreensEvent event) {
        event.register(Coffee.MENU.get(), CoffeeScreen::new);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        renderTooltip(graphics, mouseX, mouseY);
    }

    @Override
    protected void renderBg(GuiGraphics g, float partialTick, int mouseX, int mouseY) {
        g.fill(leftPos, topPos, leftPos + imageWidth, topPos + imageHeight, 0xff24282a);
        g.renderOutline(leftPos, topPos, imageWidth, imageHeight, 0xff87765d);
        for (var slot : menu.slots) {
            int x = leftPos + slot.x;
            int y = topPos + slot.y;
            g.fill(x - 1, y - 1, x + 17, y + 17, 0xff101415);
            g.renderOutline(x - 1, y - 1, 18, 18, 0xff596364);
        }
        bar(g, 104, 37, 24, menu.progress(), 100, 0xffdca05a);
        bar(g, 9, 69, 76, menu.water(), Coffee.WATER_CAPACITY, 0xff67b2d2);
        bar(g, 91, 69, 76, menu.energy(), Coffee.ENERGY_CAPACITY, 0xffe29a52);
    }

    private void bar(GuiGraphics g, int x, int y, int width, int amount, int maximum, int colour) {
        g.fill(leftPos + x, topPos + y, leftPos + x + width, topPos + y + 6, 0xff101415);
        int filled = Math.clamp(amount, 0, maximum) * width / maximum;
        g.fill(leftPos + x, topPos + y, leftPos + x + filled, topPos + y + 6, colour);
    }

    @Override
    protected void renderLabels(GuiGraphics g, int mouseX, int mouseY) {
        g.drawString(font, title, 8, 8, 0xfff7e4c8, false);
        g.drawString(font, "Ground", 10, 21, 0xffd6d7cd, false);
        g.drawString(font, "Pot", 67, 21, 0xffd6d7cd, false);
        g.drawString(font, "Output", 128, 21, 0xffd6d7cd, false);
        g.drawString(font, "Water", 9, 58, 0xffd6d7cd, false);
        g.drawString(font, "Energy", 91, 58, 0xffd6d7cd, false);
        g.drawString(font, menu.water() + " mB", 9, 78, 0xffc1deed, false);
        g.drawString(font, menu.energy() + " FE", 91, 78, 0xffebd0b0, false);
        g.drawString(font, playerInventoryTitle, 8, inventoryLabelY, 0xffd6d7cd, false);
    }
}
