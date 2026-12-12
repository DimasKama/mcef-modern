package net.dimaskama.mcef.testmod;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import net.dimaskama.mcef.api.MCEFApi;
import net.dimaskama.mcef.api.MCEFBrowser;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.GuiPipeline;
import net.minecraft.client.gui.render.TextureSetup;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.CharacterEvent;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.renderer.state.gui.BlitRenderState;
import net.minecraft.network.chat.Component;
import org.joml.Matrix3x2f;

public class MCEFTestModScreen extends Screen {

    private final Screen parent;
    private MCEFBrowser browser;

    public MCEFTestModScreen(Screen parent) {
        super(Component.empty());
        this.parent = parent;
    }

    @Override
    protected void init() {
        if (browser == null) {
            browser = MCEFApi.getInstance().createBrowser(
                    "https://youtu.be/dQw4w9WgXcQ",
                    false
            );
        }
        browser.resize(width, height);
        browser.setFocus(true);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor guiGraphics) {
        GpuTextureView gpuTextureView = browser.getTextureView();
        if (gpuTextureView != null) {
            guiGraphics.guiRenderState.addGuiElement(new BlitRenderState(
                    GuiPipeline.TEXTURED,
                    TextureSetup.singleTexture(gpuTextureView, RenderSystem.getSamplerCache().getClampToEdge(FilterMode.LINEAR)),
                    new Matrix3x2f(guiGraphics.pose()),
                    0,
                    0,
                    width,
                    height,
                    0.0F,
                    1.0F,
                    0.0F,
                    1.0F,
                    0xFFFFFFFF,
                    guiGraphics.scissorStack.peek()
            ));
        }
        guiGraphics.requestCursor(browser.getCursorType());
    }

    @Override
    public void onClose() {
        minecraft.gui.setScreen(parent);
    }

    @Override
    public void removed() {
        if (browser != null) {
            browser.close();
            browser = null;
        }
    }

    // The browser consumes all keyboard input: don't let vanilla treat Space/Enter/arrows
    // as GUI navigation (which hides the cursor) or trigger global hotkeys
    @Override
    public boolean isInputCaptured() {
        return true;
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubled) {
        browser.onMouseClicked(event, doubled);
        return super.mouseClicked(event, doubled);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        browser.onMouseReleased(event);
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        browser.onMouseScrolled((int) mouseX, (int) mouseY, verticalAmount);
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public void mouseMoved(double x, double y) {
        browser.onMouseMoved((int) x, (int) y);
        super.mouseMoved(x, y);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        browser.onKeyPressed(event);
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        browser.onKeyReleased(event);
        return super.keyReleased(event);
    }

    @Override
    public boolean charTyped(CharacterEvent event) {
        browser.onCharTyped(event);
        return super.charTyped(event);
    }

}
