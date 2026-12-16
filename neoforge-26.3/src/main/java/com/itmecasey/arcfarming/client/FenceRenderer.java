package com.itmecasey.arcfarming.client;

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

/** The fence between two posts: two laser lines. Each post draws the spans it owns, a handful of quads each. */
public final class FenceRenderer implements BlockEntityRenderer<FencePostBlockEntity, FenceRenderer.State> {
    private static final Identifier WHITE = ModContent.id("textures/misc/white.png");
    private static final int FULL_BRIGHT = 15728880;
    private static final float[] HEIGHTS = {0.36F, 0.74F};
    /** Where a laser meets a post, out from the post's center. */
    private static final float POST = 0.29F;
    // across a laser, from one soft edge to the other: distance from its center line, and the color there
    private static final float[] OFFSETS = {-0.085F, -0.03F, -0.012F, 0.012F, 0.03F, 0.085F};
    private static final int[] COLORS = {0x0000D2FF, 0x8000D2FF, 0xE6C8FAFF, 0xE6C8FAFF, 0x8000D2FF, 0x0000D2FF};

    public static final class State extends BlockEntityRenderState {
        int south;
        int east;
        float time;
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
    }

    @Override
    public AABB getRenderBoundingBox(FencePostBlockEntity post) {
        return new AABB(post.getBlockPos()).expandTowards(post.eastSpan(), 0, post.southSpan()).inflate(0.2);
    }

    @Override
    public void submit(State state, PoseStack poseStack, SubmitNodeCollector collector, CameraRenderState camera) {
        if (state.south > 0) {
            span(state, poseStack, collector, state.south, false);
        }
        if (state.east > 0) {
            span(state, poseStack, collector, state.east, true);
        }
    }

    private static void span(State state, PoseStack poseStack, SubmitNodeCollector collector, int length, boolean east) {
        float time = state.time;
        collector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(WHITE), (pose, out) -> {
            for (int rail = 0; rail < HEIGHTS.length; rail++) {
                float glow = 0.88F + 0.12F * (float) Math.sin(time * 2.2F + rail * 1.9F);
                // two crossed strips, so the line has width from the side and from above
                for (int plane = 0; plane < 2; plane++) {
                    for (int i = 0; i + 1 < OFFSETS.length; i++) {
                        vertex(pose, out, east, POST, HEIGHTS[rail], plane, i, glow);
                        vertex(pose, out, east, length - POST, HEIGHTS[rail], plane, i, glow);
                        vertex(pose, out, east, length - POST, HEIGHTS[rail], plane, i + 1, glow);
                        vertex(pose, out, east, POST, HEIGHTS[rail], plane, i + 1, glow);
                    }
                }
            }
        });
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, boolean east, float along, float height, int plane,
            int index, float glow) {
        float across = plane == 0 ? 0 : OFFSETS[index];
        float y = height + (plane == 0 ? OFFSETS[index] : 0);
        float x = 0.5F + (east ? along : across);
        float z = 0.5F + (east ? across : along);
        int argb = COLORS[index];
        out.addVertex(pose, x, y, z)
                .setColor(argb >> 16 & 255, argb >> 8 & 255, argb & 255, (int) ((argb >>> 24) * glow))
                .setUv(0.5F, 0.5F).setOverlay(OverlayTexture.NO_OVERLAY).setLight(FULL_BRIGHT).setNormal(pose, 0, 1, 0);
    }
}
