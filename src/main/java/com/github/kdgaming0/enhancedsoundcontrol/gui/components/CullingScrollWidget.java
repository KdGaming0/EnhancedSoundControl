package com.github.kdgaming0.enhancedsoundcontrol.gui.components;

import com.daqem.uilib.api.component.IComponent;
import com.daqem.uilib.api.widget.IWidget;
import com.daqem.uilib.gui.widget.ScrollContainerWidget;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.Nullable;

import java.util.List;

/**
 * ScrollContainerWidget with viewport culling: UILib's base class extracts
 * render state for every child component each frame, which makes the All
 * Sounds tab (~2000 rows) pay full text-layout cost for rows that are
 * scissored away anyway. This subclass only extracts rows intersecting the
 * visible area, while still repositioning every row (setY is what keeps
 * widget hit-testing correct, so it must run even for culled rows).
 *
 * <p>Also caches the flattened widget list: the base class rebuilds it with a
 * stream flatMap on every children() call (every input event), and sums
 * contentHeight with a stream per scrollbar query.
 */
class CullingScrollWidget extends ScrollContainerWidget {

    private @Nullable List<IWidget> widgetCache;

    CullingScrollWidget(int width, int height, int contentSpacing) {
        super(width, height, contentSpacing);
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor guiGraphics, int mouseX, int mouseY, float partialTick) {
        guiGraphics.enableScissor(this.getX(), this.getY(), this.getX() + this.width, this.getY() + this.height);

        List<IComponent> components = getComponents();
        int spacing = getContentSpacing();
        int currentY = -(int) this.scrollAmount();
        for (int i = 0; i < components.size(); i++) {
            IComponent component = components.get(i);
            component.setY(currentY);
            int rowHeight = component.getHeight();
            if (currentY + rowHeight > 0 && currentY < this.height) {
                component.extractRenderStateBase(guiGraphics, mouseX, mouseY, partialTick, this.width, this.height);
            }
            currentY += rowHeight;
            if (i < components.size() - 1) {
                currentY += spacing;
            }
        }

        guiGraphics.disableScissor();
        this.extractScrollbar(guiGraphics, mouseX, mouseY);
    }

    @Override
    protected int contentHeight() {
        List<IComponent> components = getComponents();
        if (components.isEmpty()) {
            return 0;
        }
        int height = 0;
        for (IComponent component : components) {
            height += component.getHeight();
        }
        return height + getContentSpacing() * (components.size() - 1);
    }

    @Override
    public List<IWidget> getWidgets() {
        List<IWidget> cached = widgetCache;
        if (cached == null) {
            cached = super.getWidgets();
            widgetCache = cached;
        }
        return cached;
    }

    @Override
    public void addComponent(IComponent component) {
        widgetCache = null;
        super.addComponent(component);
    }

    @Override
    public void addComponents(List<? extends IComponent> components) {
        widgetCache = null;
        super.addComponents(components);
    }

    @Override
    public void removeComponent(IComponent component) {
        widgetCache = null;
        super.removeComponent(component);
    }

    @Override
    public void removeComponents(List<? extends IComponent> components) {
        widgetCache = null;
        super.removeComponents(components);
    }

    @Override
    public void clearComponents() {
        widgetCache = null;
        super.clearComponents();
    }
}
