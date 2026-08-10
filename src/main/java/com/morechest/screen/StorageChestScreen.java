package com.morechest.screen;

import com.morechest.MoreChest;
import com.morechest.networking.ChestPagePayload;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.player.Inventory;

/**
 * Renders the chest GUI.
 *
 * Small chests (≤ 9 rows, wood..gold) use the vanilla GUI with the full
 * background; if a small chest would overflow the screen it is scaled to fit.
 *
 * Large chests (> 9 rows, diamond and up) use a paged GUI: a 6-row window with
 * next/previous page buttons (the vanilla recipe-book page arrows) at the top
 * right, and the current page shown in the title. Page changes are sent to the
 * server, which rebinds the chest window.
 */
public class StorageChestScreen extends AbstractContainerScreen<StorageChestScreenHandler> {

    private static final int GUI_WIDTH = 176;
    private static final int ROW_HEIGHT = 18;
    private static final int PAGE_ROWS = 6;
    private static final int MAX_VANILLA_ROWS = 9;
    private static final int EDGE_MARGIN = 24; // keep the GUI off the screen edges

    // Page-button geometry (GUI-local pixels, in the header)
    private static final int PAGE_BTN_X = 124;
    private static final int PAGE_BTN_Y = 2;
    private static final int PAGE_BTN_W = 23;
    private static final int PAGE_BTN_H = 13;
    private static final int PAGE_BTN_GAP = 4;

    private static final ResourceLocation PAGE_BACK =
        ResourceLocation.withDefaultNamespace("widget/page_backward");
    private static final ResourceLocation PAGE_BACK_HI =
        ResourceLocation.withDefaultNamespace("widget/page_backward_highlighted");
    private static final ResourceLocation PAGE_FWD =
        ResourceLocation.withDefaultNamespace("widget/page_forward");
    private static final ResourceLocation PAGE_FWD_HI =
        ResourceLocation.withDefaultNamespace("widget/page_forward_highlighted");

    private final int chestRows;
    private final boolean paged;
    private final int maxPage;
    private int localPage;   // client-side page for responsive UI
    private float scale = 1.0F;

    public StorageChestScreen(StorageChestScreenHandler handler, Inventory playerInventory, Component title) {
        super(handler, playerInventory, title);
        this.chestRows = handler.getChestRows();
        this.paged = chestRows > MAX_VANILLA_ROWS;
        this.maxPage = handler.getMaxPage();
        this.localPage = handler.getPage();
        this.imageWidth = GUI_WIDTH;
        this.imageHeight = paged
            ? PAGE_ROWS * ROW_HEIGHT + 113
            : handler.getGuiHeight();
        this.inventoryLabelY = this.imageHeight - 94;
    }

    @Override
    public void init() {
        super.init();
        if (!paged) {
            // Safety net: scale down a small chest only if it would overflow the screen.
            int usableW = this.width - EDGE_MARGIN;
            int usableH = this.height - EDGE_MARGIN;
            this.scale = Math.min(1.0F, Math.min(
                usableH / (float) this.imageHeight,
                usableW / (float) this.imageWidth));
        }
        this.leftPos = (this.width - (int) (this.imageWidth * this.scale)) / 2;
        this.topPos = (this.height - (int) (this.imageHeight * this.scale)) / 2;
    }

    /** Map a raw screen coordinate to the unscaled GUI coordinate space. */
    private double toGui(double v, int origin) {
        return origin + (v - origin) / this.scale;
    }

    private static ResourceLocation textureForRows(int rows) {
        return ResourceLocation.fromNamespaceAndPath(
            MoreChest.MOD_ID, "textures/gui/container/generic_9x" + rows + ".png");
    }

    // ========== Rendering ==========

    @Override
    protected void renderBg(GuiGraphics graphics, float delta, int mouseX, int mouseY) {
        int rows = paged ? PAGE_ROWS : chestRows;
        graphics.blit(textureForRows(rows), this.leftPos, this.topPos,
            0, 0, this.imageWidth, this.imageHeight, this.imageWidth, this.imageHeight);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.pose().pushPose();
        graphics.pose().translate(this.leftPos, this.topPos, 0.0F);
        graphics.pose().scale(this.scale, this.scale, 1.0F);
        graphics.pose().translate(-this.leftPos, -this.topPos, 0.0F);
        super.render(graphics, (int) toGui(mouseX, this.leftPos), (int) toGui(mouseY, this.topPos), delta);
        if (paged) {
            this.renderPageButtons(graphics, mouseX, mouseY);
        }
        graphics.pose().popPose();
        // Tooltip at the real cursor, outside the scaled pose.
        this.renderTooltip(graphics, mouseX, mouseY);
    }

    private void renderPageButtons(GuiGraphics graphics, int mouseX, int mouseY) {
        int x = PAGE_BTN_X;
        int y = PAGE_BTN_Y;
        boolean backHover = this.isButtonHovered(mouseX, mouseY, 0) && this.localPage > 0;
        boolean fwdHover = this.isButtonHovered(mouseX, mouseY, 1) && this.localPage < this.maxPage;

        graphics.blitSprite(backHover ? PAGE_BACK_HI : PAGE_BACK, x, y, PAGE_BTN_W, PAGE_BTN_H);
        graphics.blitSprite(fwdHover ? PAGE_FWD_HI : PAGE_FWD,
            x + PAGE_BTN_W + PAGE_BTN_GAP, y, PAGE_BTN_W, PAGE_BTN_H);

        // Page indicator "X/Y", right-aligned to the left of the buttons
        String pageText = (this.localPage + 1) + "/" + (this.maxPage + 1);
        int textX = x - 2 - this.font.width(pageText);
        graphics.drawString(this.font, pageText, textX, y + 6, 0x404040, false);
    }

    @Override
    protected void renderLabels(GuiGraphics graphics, int mouseX, int mouseY) {
        graphics.drawString(this.font, this.title, this.titleLabelX, this.titleLabelY, 0x404040, false);
        graphics.drawString(this.font, this.playerInventoryTitle,
            this.inventoryLabelX, this.inventoryLabelY, 0x404040, false);
    }

    // ========== Input ==========

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 0 && paged) {
            if (this.isButtonHovered(mouseX, mouseY, 0) && this.localPage > 0) {
                this.changePage(-1);
                return true;
            }
            if (this.isButtonHovered(mouseX, mouseY, 1) && this.localPage < this.maxPage) {
                this.changePage(1);
                return true;
            }
        }
        return super.mouseClicked(toGui(mouseX, this.leftPos), toGui(mouseY, this.topPos), button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        return super.mouseDragged(toGui(mouseX, this.leftPos), toGui(mouseY, this.topPos), button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        return super.mouseReleased(toGui(mouseX, this.leftPos), toGui(mouseY, this.topPos), button);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        super.mouseMoved(toGui(mouseX, this.leftPos), toGui(mouseY, this.topPos));
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (paged) {
            int delta = (int) Math.signum(verticalAmount); // wheel up (-1) or down (+1)
            this.changePage(-delta);
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    // ========== Paging ==========

    private void changePage(int delta) {
        this.localPage = Math.max(0, Math.min(this.maxPage, this.localPage + delta));
        this.menu.setPageLocal(this.localPage);
        ClientPlayNetworking.send(new ChestPagePayload(this.menu.containerId, this.localPage));
    }

    private boolean isButtonHovered(double mouseX, double mouseY, int index) {
        double x = this.leftPos + (PAGE_BTN_X + index * (PAGE_BTN_W + PAGE_BTN_GAP)) * this.scale;
        double y = this.topPos + PAGE_BTN_Y * this.scale;
        double w = PAGE_BTN_W * this.scale;
        double h = PAGE_BTN_H * this.scale;
        return mouseX >= x && mouseX < x + w && mouseY >= y && mouseY < y + h;
    }
}
