package com.github.kdgaming0.enhancedsoundcontrol.ui;

import com.daqem.uilib.api.widget.IWidget;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarratedElementType;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.locale.Language;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;
import java.util.function.Function;
import java.util.function.Predicate;
import java.util.function.Supplier;

/**
 * A box showing a summary of the current choice that opens a list of options below it.
 *
 * <p>Single-select closes after a pick; multi-select stays open and shows a checkbox per option. An
 * optional "clear" row at the top (e.g. "All categories") is ticked when nothing is selected.
 *
 * <p>The dropdown holds no selection of its own: it asks {@code isSelected} and reports picks through
 * {@code onPick}, so the caller's state stays the only source of truth.
 *
 * <p>The open list has to draw above and take input before everything else, which a widget can't do
 * by itself. The owning screen must therefore: add it before the widgets it can cover, call
 * {@link #extractPopup} after everything else is drawn, and close it on Escape (see {@link #isOpen()}).
 */
public class Dropdown<T> extends AbstractWidget implements IWidget {

    public static final int HEIGHT = 16;
    private static final int OPTION_HEIGHT = 12;
    private static final int PADDING_X = 4;
    private static final int CHECKBOX_SIZE = 7;
    private static final int ARROW_WIDTH = 5;
    private static final int POPUP_MARGIN = 4;
    private static final int SCROLLBAR_WIDTH = 2;


    /**
     * Asked whenever the list is used, so the options can change while the dropdown exists.
     */
    private final Supplier<List<T>> options;
    private final Function<T, Component> optionLabel;
    private final Predicate<T> isSelected;
    private final Consumer<T> onPick;
    private final Supplier<Component> summary;
    private final boolean multiSelect;
    private final @Nullable Component clearLabel;
    private final @Nullable Runnable onClear;

    private boolean open;
    /**
     * Keyboard highlight within the popup rows, or -1.
     */
    private int highlighted = -1;
    /**
     * First visible row when the popup has more rows than fit on screen.
     */
    private int scrollOffset;
    private @Nullable Component cachedSummaryComponent;
    private int cachedSummaryWidth = -1;
    private @Nullable Language cachedSummaryLanguage;
    private String cachedSummaryText = "";

    private Dropdown(Builder<T> builder, int x, int y, int width) {
        super(x, y, width, HEIGHT, builder.title);
        this.options = builder.options;
        this.optionLabel = builder.optionLabel;
        this.isSelected = builder.isSelected;
        this.onPick = builder.onPick;
        this.summary = builder.summary;
        this.multiSelect = builder.multiSelect;
        this.clearLabel = builder.clearLabel;
        this.onClear = builder.onClear;
    }

    public static <T> Builder<T> builder(Component title) {
        return new Builder<>(title);
    }

    public boolean isOpen() {
        return open;
    }

    public void close() {
        open = false;
        highlighted = -1;
        scrollOffset = 0;
    }

    private void toggleOpen() {
        if (open) {
            close();
        } else {
            open = true;
        }
    }

    private int rowCount() {
        return options.get().size() + (clearLabel != null ? 1 : 0);
    }

    private record PopupBounds(int top, int height, int visibleRows) {
    }

    private PopupBounds popupBounds() {
        int totalRows = rowCount();
        int fullHeight = totalRows * OPTION_HEIGHT + 2;
        int below = getY() + getHeight();
        Minecraft minecraft = Minecraft.getInstance();
        int screenHeight = minecraft.gui.screen() != null ? minecraft.gui.screen().height : Integer.MAX_VALUE;
        int spaceBelow = Math.max(0, screenHeight - below - POPUP_MARGIN);
        int spaceAbove = Math.max(0, getY() - POPUP_MARGIN);
        if (fullHeight <= spaceBelow) {
            return new PopupBounds(below, fullHeight, totalRows);
        }
        if (fullHeight <= spaceAbove) {
            return new PopupBounds(getY() - fullHeight, fullHeight, totalRows);
        }
        boolean openBelow = spaceBelow >= spaceAbove;
        int available = openBelow ? spaceBelow : spaceAbove;
        int visibleRows = Math.min(totalRows, Math.max(1, (available - 2) / OPTION_HEIGHT));
        int height = visibleRows * OPTION_HEIGHT + 2;
        int top = openBelow ? below : getY() - height;
        return new PopupBounds(top, height, visibleRows);
    }

    private int maxScroll(PopupBounds bounds) {
        return Math.max(0, rowCount() - bounds.visibleRows());
    }

    private int clampedScroll(PopupBounds bounds) {
        int clamped = Math.clamp(scrollOffset, 0, maxScroll(bounds));
        scrollOffset = clamped;
        return clamped;
    }

    private boolean isOverBox(double mouseX, double mouseY) {
        return mouseX >= getX() && mouseX < getX() + getWidth() && mouseY >= getY() && mouseY < getY() + getHeight();
    }

    public boolean isOverPopup(double mouseX, double mouseY) {
        return open && rowAt(mouseX, mouseY) != -2;
    }

    private int rowAt(double mouseX, double mouseY) {
        PopupBounds bounds = popupBounds();
        if (mouseX < getX() || mouseX >= getX() + getWidth()
                || mouseY < bounds.top() || mouseY >= bounds.top() + bounds.height()) {
            return -2;
        }
        int visibleIndex = (int) (mouseY - bounds.top() - 1) / OPTION_HEIGHT;
        if (visibleIndex < 0 || visibleIndex >= bounds.visibleRows()) {
            return -1;
        }
        int row = clampedScroll(bounds) + visibleIndex;
        return row >= 0 && row < rowCount() ? row : -1;
    }

    private void pickRow(int row) {
        if (clearLabel != null) {
            if (row == 0) {
                Objects.requireNonNull(onClear).run();
                if (!multiSelect) close();
                return;
            }
            row--;
        }
        onPick.accept(options.get().get(row));
        if (!multiSelect) close();
    }

    private boolean isRowSelected(int row) {
        if (clearLabel != null) {
            if (row == 0) return options.get().stream().noneMatch(isSelected);
            row--;
        }
        return isSelected.test(options.get().get(row));
    }

    private Component rowLabel(int row) {
        if (clearLabel != null) {
            if (row == 0) return clearLabel;
            row--;
        }
        return optionLabel.apply(options.get().get(row));
    }

    // Input

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return visible && (isOverBox(mouseX, mouseY) || isOverPopup(mouseX, mouseY));
    }

    @Override
    public boolean mouseClicked(@NotNull MouseButtonEvent event, boolean doubleClick) {
        if (!visible || !active || !isValidClickButton(event.buttonInfo())) {
            return false;
        }
        if (open) {
            int row = rowAt(event.x(), event.y());
            if (row >= 0) {
                pickRow(row);
                playDownSound(Minecraft.getInstance().getSoundManager());
                return true;
            }
            if (row == -1) {
                return true;
            }
            close();
            return true;
        }
        if (isOverBox(event.x(), event.y())) {
            toggleOpen();
            playDownSound(Minecraft.getInstance().getSoundManager());
            return true;
        }
        return false;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (!isOverPopup(mouseX, mouseY)) {
            return false;
        }
        PopupBounds bounds = popupBounds();
        int max = maxScroll(bounds);
        if (max > 0 && scrollY != 0) {
            int delta = scrollY > 0 ? -1 : 1;
            scrollOffset = Math.clamp(scrollOffset + delta, 0, max);
        }
        return true;
    }

    @Override
    public boolean keyPressed(@NotNull KeyEvent event) {
        if (!visible || !active) {
            return false;
        }
        if (!open) {
            if (event.isSelection() || event.isConfirmation()) {
                open = true;
                highlighted = 0;
                return true;
            }
            return false;
        }
        if (event.isEscape()) {
            close();
            return true;
        }
        int count = rowCount();
        if (highlighted >= count) {
            highlighted = count - 1;
        }
        if (event.isUp() || event.isDown()) {
            if (count == 0) {
                return true;
            }
            highlighted = highlighted < 0
                    ? (event.isDown() ? 0 : count - 1)
                    : Math.floorMod(highlighted + (event.isDown() ? 1 : -1), count);
            PopupBounds bounds = popupBounds();
            if (highlighted < scrollOffset) {
                scrollOffset = highlighted;
            } else if (highlighted >= scrollOffset + bounds.visibleRows()) {
                scrollOffset = highlighted - bounds.visibleRows() + 1;
            }
            clampedScroll(bounds);
            return true;
        }
        if ((event.isSelection() || event.isConfirmation()) && highlighted >= 0) {
            pickRow(highlighted);
            return true;
        }
        return false;
    }

    @Override
    public void setFocused(boolean focused) {
        super.setFocused(focused);
        if (!focused) {
            close();
        }
    }

    public int preferredWidth() {
        Font font = Minecraft.getInstance().font;
        int widest = 0;
        for (int row = 0; row < rowCount(); row++) {
            widest = Math.max(widest, font.width(rowLabel(row)));
        }
        int box = widest + 3 * PADDING_X + ARROW_WIDTH;
        int list = widest + 2 * PADDING_X + (multiSelect ? CHECKBOX_SIZE + PADDING_X : 0);
        return Math.max(box, list);
    }

    // Drawing

    public static void frame(GuiGraphicsExtractor graphics, int x, int y, int width, int height, boolean active) {
        graphics.outline(x, y, width, height, active ? Palette.TEXT : Palette.TEXT_MUTED);
        graphics.fill(x + 1, y + 1, x + width - 1, y + height - 1, Palette.FIELD);
    }

    @Override
            //? if <26.4 {
    protected void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics, int mouseX, int mouseY,
                                            float partialTick) {
        //?} else
        //protected void extractWidgetRenderState(@NotNull GuiGraphicsExtractor graphics) {
        Font font = Minecraft.getInstance().font;
        int x = getX();
        int y = getY();
        int right = x + getWidth();

        frame(graphics, x, y, getWidth(), getHeight(), open || isHoveredOrFocused());

        int textWidth = getWidth() - 3 * PADDING_X - ARROW_WIDTH;
        Component sum = summary.get();
        Language language = Language.getInstance();
        if (sum != cachedSummaryComponent || textWidth != cachedSummaryWidth || language != cachedSummaryLanguage) {
            cachedSummaryComponent = sum;
            cachedSummaryWidth = textWidth;
            cachedSummaryLanguage = language;
            cachedSummaryText = Text.ellipsize(font, sum.getString(), textWidth);
        }
        graphics.text(font, cachedSummaryText,
                x + PADDING_X, y + (getHeight() - font.lineHeight) / 2 + 1, Palette.TEXT_SECONDARY, false);

        // A small triangle pointing down (closed) or up (open).
        int arrowX = right - PADDING_X - ARROW_WIDTH;
        int arrowY = y + (getHeight() - 3) / 2;
        for (int i = 0; i < 3; i++) {
            int rowY = open ? arrowY + 2 - i : arrowY + i;
            graphics.fill(arrowX + i, rowY, arrowX + ARROW_WIDTH - i, rowY + 1, Palette.TEXT_SECONDARY);
        }
    }

    /**
     * Draws the open list. Call after everything else so it sits on top; does nothing when closed.
     */
    public void extractPopup(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        if (!open || !visible) {
            return;
        }
        Font font = Minecraft.getInstance().font;
        int x = getX();
        PopupBounds bounds = popupBounds();
        int top = bounds.top();
        int right = x + getWidth();
        int totalRows = rowCount();
        int visibleRows = bounds.visibleRows();
        int max = maxScroll(bounds);
        int offset = clampedScroll(bounds);
        int textRight = right - PADDING_X - (max > 0 ? SCROLLBAR_WIDTH + 2 : 0);

        graphics.fill(x, top, right, top + bounds.height(), Palette.TEXT);
        graphics.fill(x + 1, top + 1, right - 1, top + bounds.height() - 1, Palette.POPUP);

        int hoveredRow = rowAt(mouseX, mouseY);
        for (int i = 0; i < visibleRows; i++) {
            int row = offset + i;
            int rowY = top + 1 + i * OPTION_HEIGHT;
            boolean selected = isRowSelected(row);
            if (row == hoveredRow || row == highlighted) {
                graphics.fill(x + 1, rowY, right - 1, rowY + OPTION_HEIGHT, Palette.SELECTED);
            }

            int textX = x + PADDING_X;
            if (multiSelect) {
                int boxY = rowY + (OPTION_HEIGHT - CHECKBOX_SIZE) / 2;
                graphics.outline(textX, boxY, CHECKBOX_SIZE, CHECKBOX_SIZE, Palette.TEXT_MUTED);
                if (selected) {
                    graphics.fill(textX + 2, boxY + 2, textX + CHECKBOX_SIZE - 2, boxY + CHECKBOX_SIZE - 2, Palette.ACCENT);
                }
                textX += CHECKBOX_SIZE + PADDING_X;
            } else if (selected) {
                graphics.fill(x + 1, rowY, x + 3, rowY + OPTION_HEIGHT, Palette.ACCENT);
            }

            graphics.text(font, Text.ellipsize(font, rowLabel(row).getString(), textRight - textX),
                    textX, rowY + (OPTION_HEIGHT - font.lineHeight) / 2 + 1,
                    selected ? Palette.TEXT : Palette.TEXT_SECONDARY, false);
        }

        if (max > 0) {
            int trackTop = top + 1;
            int trackHeight = bounds.height() - 2;
            int thumbHeight = Math.max(8, trackHeight * visibleRows / totalRows);
            int thumbTop = trackTop + (trackHeight - thumbHeight) * offset / max;
            graphics.fill(right - 1 - SCROLLBAR_WIDTH, thumbTop, right - 1, thumbTop + thumbHeight,
                    Palette.SCROLL_THUMB);
        }
    }

    @Override
    protected void updateWidgetNarration(@NotNull NarrationElementOutput output) {
        output.add(NarratedElementType.TITLE, Component.empty().append(getMessage()).append(": ").append(summary.get()));
    }

    public static final class Builder<T> {

        private final Component title;
        private Supplier<List<T>> options = List::of;
        private Function<T, Component> optionLabel = option -> Component.literal(String.valueOf(option));
        private Predicate<T> isSelected = _ -> false;
        private Consumer<T> onPick = _ -> {
        };
        private Supplier<Component> summary = Component::empty;
        private boolean multiSelect;
        private @Nullable Component clearLabel;
        private @Nullable Runnable onClear;

        private Builder(Component title) {
            this.title = title;
        }

        public Builder<T> options(List<T> options, Function<T, Component> label) {
            List<T> fixed = List.copyOf(options);
            return options(() -> fixed, label);
        }

        /**
         * Options that can change, e.g. with the selected sound. Asked each time the list is used.
         */
        public Builder<T> options(Supplier<List<T>> options, Function<T, Component> label) {
            this.options = options;
            this.optionLabel = label;
            return this;
        }

        public Builder<T> selected(Predicate<T> isSelected) {
            this.isSelected = isSelected;
            return this;
        }

        /**
         * Called with the clicked option: the new choice (single-select) or the one to toggle (multi).
         */
        public Builder<T> onPick(Consumer<T> onPick) {
            this.onPick = onPick;
            return this;
        }

        /**
         * The text shown in the closed box.
         */
        public Builder<T> summary(Supplier<Component> summary) {
            this.summary = summary;
            return this;
        }

        public Builder<T> multiSelect() {
            this.multiSelect = true;
            return this;
        }

        /**
         * Adds a first row that clears the selection; it shows as ticked when nothing is selected.
         */
        public Builder<T> clearOption(Component label, Runnable onClear) {
            this.clearLabel = label;
            this.onClear = onClear;
            return this;
        }

        public Dropdown<T> build(int x, int y, int width) {
            return new Dropdown<>(this, x, y, width);
        }
    }
}
