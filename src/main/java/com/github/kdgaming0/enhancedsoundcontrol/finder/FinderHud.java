package com.github.kdgaming0.enhancedsoundcontrol.finder;

import com.github.kdgaming0.enhancedsoundcontrol.EnhancedSoundControl;
import com.github.kdgaming0.enhancedui.UiTheme;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Mth;
import net.minecraft.util.Util;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3fc;
import org.jspecify.annotations.NonNull;

import java.util.List;

//? if fabric {
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElement;
//?} else
//import net.neoforged.neoforge.client.gui.GuiLayer;
//? if <26.4
import net.minecraft.client.DeltaTracker;

/**
 * Draws {@link SoundFinder}'s markers on the HUD: each world position is projected onto the screen, so
 * markers show through walls. A marker off screen or behind the camera becomes an arrow at the screen
 * edge pointing towards it. A status line at the top names the sound and the time left.
 */
//? if fabric {
public final class FinderHud implements HudElement {
//?} else
//public final class FinderHud implements GuiLayer {

    public static final Identifier ID = Identifier.fromNamespaceAndPath(EnhancedSoundControl.MOD_ID, "sound_finder");

    private static final Identifier ARROW = Identifier.fromNamespaceAndPath(EnhancedSoundControl.MOD_ID, "icon/finder_arrow");
    private static final int ARROW_SIZE = 20;
    private static final int EDGE_MARGIN = 18;
    private static final int DOT_RADIUS = 3;
    private static final int LABEL_GAP = 4;
    private static final int LABEL_PADDING = 2;
    private static final int STATUS_Y = 4;

    private static final int MARKER_RGB = ARGB.transparent(UiTheme.ON_DARK.accent());
    private static final int OUTLINE_RGB = 0x000000;
    private static final int TEXT_RGB = ARGB.transparent(UiTheme.ON_DARK.textStrong());
    private static final int LABEL_BACKGROUND_ALPHA = 0x80;

    private static final float MIN_FADE = 0.05F;

    private final SoundFinder finder;
    private Component statusName;
    private long statusSeconds = -1;
    private Component statusText = Component.empty();

    public FinderHud(SoundFinder finder) {
        this.finder = finder;
    }

    //? if neoforge && <26.4 {
    /*@Override
    public void render(@NonNull GuiGraphicsExtractor graphics, @NonNull DeltaTracker deltaTracker) {
        extractRenderState(graphics);
    }
    *///?}

    //? if neoforge && >=26.4 {
    /*@Override
    public void render(@NonNull GuiGraphicsExtractor graphics) {
        extractRenderState(graphics);
    }
    *///?}

    //? if fabric && <26.4 {
    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, @NonNull DeltaTracker deltaTracker) {
        extractRenderState(graphics);
    }
    //?}

    //? if fabric && >=26.4
    //@Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics) {
        if (!finder.hasTarget()) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        LocalPlayer player = minecraft.player;
        long now = Util.getMillis();
        if (player == null || !finder.isActive(now)) {
            return;
        }

        Font font = minecraft.font;
        //? if >=26.2 {
        Camera camera = minecraft.gameRenderer.mainCamera();
        //?} else
        //Camera camera = minecraft.gameRenderer.getMainCamera();
        List<SoundFinder.Marker> markers = finder.markers(now);
        for (int i = markers.size() - 1; i >= 0; i--) {
            SoundFinder.Marker marker = markers.get(i);
            if (marker.fade() >= MIN_FADE) {
                drawMarker(graphics, font, minecraft, camera, player, marker);
            }
        }

        long seconds = (finder.remainingMs(now) + 999) / 1000;
        Component name = finder.name();
        if (seconds != statusSeconds || name != statusName) {
            statusSeconds = seconds;
            statusName = name;
            statusText = Component.translatable("enhancedsoundcontrol.finder.status", name, seconds);
        }
        graphics.centeredText(font, statusText, graphics.guiWidth() / 2, STATUS_Y, ARGB.opaque(TEXT_RGB));
    }

    private void drawMarker(GuiGraphicsExtractor graphics, Font font, Minecraft minecraft, Camera camera,
                            LocalPlayer player, SoundFinder.Marker marker) {
        int width = graphics.guiWidth();
        int height = graphics.guiHeight();
        Vec3 pos = marker.position();
        Vec3 camPos = camera.position();
        double dx = pos.x - camPos.x;
        double dy = pos.y - camPos.y;
        double dz = pos.z - camPos.z;
        boolean inFront = dot(dx, dy, dz, camera.forwardVector()) > 0;
        long blocks = Math.round(pos.distanceTo(player.position()));
        Component distance = Component.translatable("enhancedsoundcontrol.finder.distance", blocks);

        if (inFront) {
            Vec3 ndc = minecraft.gameRenderer.projectPointToScreen(pos);
            int x = (int) ((ndc.x + 1) / 2 * width);
            int y = (int) ((1 - ndc.y) / 2 * height);
            if (x >= EDGE_MARGIN && x <= width - EDGE_MARGIN && y >= EDGE_MARGIN && y <= height - EDGE_MARGIN) {
                drawOnScreen(graphics, font, x, y, Component.translatable("enhancedsoundcontrol.finder.label",
                        finder.name(), distance), marker.fade());
                return;
            }
        }
        float right = (float) -dot(dx, dy, dz, camera.leftVector());
        float down = (float) -dot(dx, dy, dz, camera.upVector());
        drawEdgeArrow(graphics, font, width, height, right, down, distance, marker.fade());
    }

    private static void drawOnScreen(GuiGraphicsExtractor graphics, Font font, int x, int y, Component label, float fade) {
        graphics.fill(x - DOT_RADIUS - 1, y - DOT_RADIUS - 1, x + DOT_RADIUS + 1, y + DOT_RADIUS + 1, ARGB.color(fade, OUTLINE_RGB));
        graphics.fill(x - DOT_RADIUS, y - DOT_RADIUS, x + DOT_RADIUS, y + DOT_RADIUS, ARGB.color(fade, MARKER_RGB));

        int labelWidth = font.width(label);
        int labelX = x - labelWidth / 2;
        int labelY = y - DOT_RADIUS - LABEL_GAP - font.lineHeight;
        graphics.fill(labelX - LABEL_PADDING, labelY - LABEL_PADDING, labelX + labelWidth + LABEL_PADDING,
                labelY + font.lineHeight, ARGB.color(fade * LABEL_BACKGROUND_ALPHA / 255F, OUTLINE_RGB));
        graphics.text(font, label, labelX, labelY, ARGB.color(fade, TEXT_RGB), false);
    }

    /**
     * An arrow just inside the screen edge, in direction ({@code right}, {@code down}) from the centre,
     * with the distance beside it on the screen side.
     */
    private static void drawEdgeArrow(GuiGraphicsExtractor graphics, Font font, int width, int height,
                                      float right, float down, Component distance, float fade) {
        if (right == 0 && down == 0) {
            down = 1;
        }
        float halfWidth = width / 2F - EDGE_MARGIN;
        float halfHeight = height / 2F - EDGE_MARGIN;
        float scale = Math.min(right != 0 ? halfWidth / Math.abs(right) : Float.MAX_VALUE,
                down != 0 ? halfHeight / Math.abs(down) : Float.MAX_VALUE);
        float x = width / 2F + right * scale;
        float y = height / 2F + down * scale;
        float angle = (float) Mth.atan2(down, right);

        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().rotate(angle);
        graphics.blitSprite(RenderPipelines.GUI_TEXTURED, ARROW, -ARROW_SIZE / 2, -ARROW_SIZE / 2,
                ARROW_SIZE, ARROW_SIZE, ARGB.color(fade, MARKER_RGB));
        graphics.pose().popMatrix();

        int textWidth = font.width(distance);
        float inward = ARROW_SIZE / 2F + LABEL_GAP;
        int textX = (int) (x - Math.cos(angle) * (inward + textWidth / 2F)) - textWidth / 2;
        int textY = (int) (y - Math.sin(angle) * (inward + font.lineHeight / 2F)) - font.lineHeight / 2;
        graphics.fill(textX - LABEL_PADDING, textY - LABEL_PADDING, textX + textWidth + LABEL_PADDING,
                textY + font.lineHeight, ARGB.color(fade * LABEL_BACKGROUND_ALPHA / 255F, OUTLINE_RGB));
        graphics.text(font, distance, textX, textY, ARGB.color(fade, TEXT_RGB), false);
    }

    private static double dot(double x, double y, double z, Vector3fc axis) {
        return x * axis.x() + y * axis.y() + z * axis.z();
    }
}
