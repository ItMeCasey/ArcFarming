package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.FarmConfig;
import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.block.FencePostBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.state.BlockEntityRenderState;
import net.minecraft.client.renderer.feature.ModelFeatureRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.state.level.CameraRenderState;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.Identifier;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

/**
 * The ribbons of light between fence posts. Each post draws the spans it owns: a sheet as tall as the posts, with straight
 * top and bottom, darker edges whose thickness varies, snaking sideways in ripples of different sizes that travel along it.
 */
public final class FenceRenderer implements BlockEntityRenderer<FencePostBlockEntity, FenceRenderer.State> {
    private static final Identifier WHITE = ModContent.id("textures/misc/white.png");
    private static final int FULL_BRIGHT = 15728880;
    private static final int STEPS_PER_BLOCK = 12;
    private static final float HEIGHT = 2.0F;
    /** Where the sheet meets a post, out from the post's center. */
    private static final float POST = 0.29F;

    public static final class State extends BlockEntityRenderState {
        int south;
        int east;
        float time;
        long seed;
    }

    @Override
    public State createRenderState() {
        return new State();
    }

    @Override
    public void extractRenderState(FencePostBlockEntity post, State state, float partialTicks, Vec3 cameraPosition,
            ModelFeatureRenderer.@Nullable CrumblingOverlay breakProgress) {
        BlockEntityRenderState.extractBase(post, state, breakProgress);
        state.south = post.southSpan();
        state.east = post.eastSpan();
        state.time = (post.getLevel().getGameTime() % 240000L + partialTicks) / 20.0F;
        state.seed = post.getBlockPos().asLong();
    }

    @Override
    public AABB getRenderBoundingBox(FencePostBlockEntity post) {
        return new AABB(post.getBlockPos()).expandTowards(post.eastSpan() + 1, 1, post.southSpan() + 1).inflate(0.6);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.south > 0) {
            sheet(state, poseStack, collector, state.south, false);
        }
        if (state.east > 0) {
            sheet(state, poseStack, collector, state.east, true);
        }
    }

    private static void sheet(State state, PoseStack poseStack, SubmitNodeCollector collector, int length, boolean east) {
        float time = state.time;
        // each span gets its own ripples
        float phase = (float) ((state.seed ^ (east ? 0x9E3779B97F4A7C15L : 0L)) * 0x5DEECE66DL >>> 40) / 1000.0F;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(WHITE), (pose, out) -> {
            float start = POST;
            float end = length - POST;
            int steps = (int) Math.ceil((end - start) * STEPS_PER_BLOCK);
            for (int i = 0; i < steps; i++) {
                float s0 = start + (end - start) * i / steps;
                float s1 = start + (end - start) * (i + 1) / steps;
                Column a = column(s0, start, end, time, phase);
                Column b = column(s1, start, end, time, phase);
                for (int band = 0; band < a.y.length - 1; band++) {
                    quad(pose, out, east, a, b, band);
                }
            }
        });
    }

    /** One vertical cut through the sheet: how far it has snaked, and the heights where its shading changes. */
    private record Column(float along, float across, float[] y, int[] color) {
    }

    private static Column column(float s, float start, float end, float time, float phase) {
        float pinned = smooth((s - start) / 0.9F) * smooth((end - s) / 0.9F);
        float size = 0.19F + 0.09F * sin(0.41F * s - 0.6F * time + phase * 1.7F);
        float wave = 0.55F * sin(1.45F * s - 2.1F * time + phase)
                + 0.32F * sin(0.73F * s - 1.2F * time + phase * 2.3F)
                + 0.20F * sin(2.9F * s - 3.3F * time + phase * 0.6F);
        float across = size * wave * pinned * 1.5F;

        float bottom = 0.17F + 0.07F * sin(1.9F * s - 1.7F * time + phase) + 0.04F * sin(4.3F * s - 2.6F * time);
        float top = 0.17F + 0.07F * sin(1.6F * s - 1.5F * time + phase + 2.0F) + 0.04F * sin(3.7F * s - 2.9F * time + 1.0F);
        float side = 0.26F + 0.10F * sin(1.3F * time + phase);
        float otherSide = 0.26F + 0.10F * sin(1.1F * time + phase + 2.5F);
        float sideEdge = Math.max(1 - smooth((s - start) / side), 1 - smooth((end - s) / otherSide));

        float shimmer = 0.5F + 0.5F * sin(1.2F * s - 1.9F * time + phase);
        int clear = mix(color(120, 232, 255, 34), color(150, 240, 255, 66), shimmer);
        int rim = color(6, 130, 185, 215);
        int middle = mix(clear, rim, sideEdge);
        float[] y = {0, bottom * 0.45F, bottom, HEIGHT - top, HEIGHT - top * 0.45F, HEIGHT};
        int[] colors = {rim, mix(middle, rim, 0.6F), middle, middle, mix(middle, rim, 0.6F), rim};
        return new Column(s, across, y, colors);
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, boolean east, Column a, Column b, int band) {
        // both windings, so the sheet shows from either side
        vertex(pose, out, east, a, band);
        vertex(pose, out, east, b, band);
        vertex(pose, out, east, b, band + 1);
        vertex(pose, out, east, a, band + 1);
        vertex(pose, out, east, a, band + 1);
        vertex(pose, out, east, b, band + 1);
        vertex(pose, out, east, b, band);
        vertex(pose, out, east, a, band);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, boolean east, Column c, int index) {
        float x = 0.5F + (east ? c.along : c.across);
        float z = 0.5F + (east ? c.across : c.along);
        int argb = c.color[index];
        out.addVertex(pose, x, c.y[index], z)
                .setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, argb >>> 24)
                .setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }

    private static int color(int r, int g, int b, int a) {
        return a << 24 | r << 16 | g << 8 | b;
    }

    private static int mix(int from, int to, float t) {
        int result = 0;
        for (int shift = 0; shift < 32; shift += 8) {
            int f = from >>> shift & 255;
            int g = to >>> shift & 255;
            result |= (int) (f + (g - f) * t) << shift;
        }
        return result;
    }

    private static float smooth(float t) {
        float c = Math.clamp(t, 0.0F, 1.0F);
        return c * c * (3 - 2 * c);
    }

    private static float sin(float x) {
        return (float) Math.sin(x);
    }
}
