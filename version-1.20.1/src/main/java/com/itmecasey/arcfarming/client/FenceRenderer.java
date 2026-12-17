package com.itmecasey.arcfarming.client;

import com.itmecasey.arcfarming.ModContent;
import com.itmecasey.arcfarming.block.FencePostBlockEntity;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.AABB;

/** The fence between two posts: two laser lines. Each post draws the spans it owns, a handful of quads each. */
public final class FenceRenderer implements BlockEntityRenderer<FencePostBlockEntity> {
    private static final ResourceLocation WHITE = ModContent.id("textures/misc/white.png");
    private static final int FULL_BRIGHT = 15728880;
    private static final float PULSE_GAP = 3.2F;
    private static final float PULSE_TAIL = 0.55F;
    private static final float[] HEIGHTS = {0.36F, 0.74F};
    /** Where a laser meets a post, out from the post's center. */
    private static final float POST = 0.29F;
    // across a laser, from one soft edge to the other: distance from its center line, and the color there
    private static final float[] OFFSETS = {-0.085F, -0.03F, -0.012F, 0.012F, 0.03F, 0.085F};
    private static final int[] COLORS = {0x0000D2FF, 0x8000D2FF, 0xE6C8FAFF, 0xE6C8FAFF, 0x8000D2FF, 0x0000D2FF};

    /** NeoForge asks the renderer for this; Forge asks the block entity, which has the same box. */
    public AABB getRenderBoundingBox(FencePostBlockEntity post) {
        return new AABB(post.getBlockPos()).expandTowards(post.eastSpan(), 0, post.southSpan()).inflate(0.2);
    }

    @Override
    public void render(FencePostBlockEntity post, float partialTicks, PoseStack poseStack, MultiBufferSource buffers, int light, int overlay) {
        float time = (post.getLevel().getGameTime() % 240000L + partialTicks) / 20.0F;
        if (post.southSpan() > 0) {
            span(time, poseStack, buffers, post.southSpan(), false);
        }
        if (post.eastSpan() > 0) {
            span(time, poseStack, buffers, post.eastSpan(), true);
        }
    }

    private static void span(float time, PoseStack poseStack, MultiBufferSource buffers, int length, boolean east) {
        PoseStack.Pose pose = poseStack.last();
        VertexConsumer out = buffers.getBuffer(RenderType.entityTranslucentCull(WHITE));
            for (int rail = 0; rail < HEIGHTS.length; rail++) {
                float glow = 0.70F + 0.10F * (float) Math.sin(time * 2.2F + rail * 1.9F) + 0.06F * (float) Math.sin(time * 17.0F + rail * 4.0F);
                // two crossed strips, so the line has width from the side and from above
                for (int plane = 0; plane < 2; plane++) {
                    for (int i = 0; i + 1 < OFFSETS.length; i++) {
                        quad(pose, out, east, POST, length - POST, HEIGHTS[rail], plane, i, glow, glow);
                    }
                }
                // pulses of charge, one every few blocks, running opposite ways on the two rails
                float from = POST, to = length - POST;
                float shift = (time * 2.6F) % PULSE_GAP;
                if (rail == 1) {
                    shift = PULSE_GAP - shift;
                }
                for (float center = from + shift - PULSE_GAP; center < to + PULSE_TAIL; center += PULSE_GAP) {
                    for (int half = -1; half <= 1; half += 2) {
                        float end = center + half * PULSE_TAIL;
                        float a = net.minecraft.util.Mth.clamp(Math.min(center, end), from, to);
                        float b = net.minecraft.util.Mth.clamp(Math.max(center, end), from, to);
                        if (b - a < 0.01F) {
                            continue;
                        }
                        float ga = 1.6F * (1 - Math.abs(a - center) / PULSE_TAIL);
                        float gb = 1.6F * (1 - Math.abs(b - center) / PULSE_TAIL);
                        for (int plane = 0; plane < 2; plane++) {
                            for (int i = 0; i + 1 < OFFSETS.length; i++) {
                                quad(pose, out, east, a, b, HEIGHTS[rail], plane, i, ga, gb);
                            }
                        }
                    }
                }
            }
    }

    private static void quad(PoseStack.Pose pose, VertexConsumer out, boolean east, float from, float to, float height,
            int plane, int i, float glowFrom, float glowTo) {
        vertex(pose, out, east, from, height, plane, i, glowFrom);
        vertex(pose, out, east, to, height, plane, i, glowTo);
        vertex(pose, out, east, to, height, plane, i + 1, glowTo);
        vertex(pose, out, east, from, height, plane, i + 1, glowFrom);
        // and the other way round: the shader darkens back faces, so each side gets a front face of its own
        vertex(pose, out, east, from, height, plane, i + 1, glowFrom);
        vertex(pose, out, east, to, height, plane, i + 1, glowTo);
        vertex(pose, out, east, to, height, plane, i, glowTo);
        vertex(pose, out, east, from, height, plane, i, glowFrom);
    }

    private static void vertex(PoseStack.Pose pose, VertexConsumer out, boolean east, float along, float height, int plane,
            int index, float glow) {
        float across = plane == 0 ? 0 : OFFSETS[index];
        float y = height + (plane == 0 ? OFFSETS[index] : 0);
        float x = 0.5F + (east ? along : across);
        float z = 0.5F + (east ? across : along);
        int argb = COLORS[index];
        out.vertex(pose.pose(), x, y, z)
                .color(argb >> 16 & 255, argb >> 8 & 255, argb & 255, Math.min(255, (int) ((argb >>> 24) * glow)))
                .uv(0.5F, 0.5F).overlayCoords(OverlayTexture.NO_OVERLAY).uv2(FULL_BRIGHT).normal(pose.normal(), 0, 1, 0).endVertex();
    }
}
