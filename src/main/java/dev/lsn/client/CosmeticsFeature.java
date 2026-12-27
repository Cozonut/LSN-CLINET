package dev.lsn.client;

import dev.lsn.client.module.Cosmetics;
import dev.lsn.client.module.Headband;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayers;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.command.OrderedRenderCommandQueue;
import net.minecraft.client.render.entity.feature.FeatureRenderer;
import net.minecraft.client.render.entity.feature.FeatureRendererContext;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.render.entity.state.PlayerEntityRenderState;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Bandana, hats, wings and pets. All measurements are in skin pixels; y points down. */
public class CosmeticsFeature extends FeatureRenderer<PlayerEntityRenderState, PlayerEntityModel> {
    public CosmeticsFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int light,
                       PlayerEntityRenderState state, float limbAngle, float limbDistance) {
        var player = MinecraftClient.getInstance().player;
        if (state.invisible || player == null || state.id != player.getId()) return;
        double t = System.currentTimeMillis() / 1000.0;

        matrices.push();
        getContextModel().head.applyTransform(matrices);
        if (Headband.enabled) {
            String flag = "headband/" + Headband.country;
            float r = 4.7f, top = -7.2f, bottom = -4.7f;
            quad(matrices, queue, light, flag, -1, -r, top, -r, r, top, -r, r, bottom, -r, -r, bottom, -r);
            quad(matrices, queue, light, flag, -1, r, top, -r, r, top, r, r, bottom, r, r, bottom, -r);
            quad(matrices, queue, light, flag, -1, r, top, r, -r, top, r, -r, bottom, r, r, bottom, r);
            quad(matrices, queue, light, flag, -1, -r, top, r, -r, top, -r, -r, bottom, -r, -r, bottom, r);
        }
        if (Cosmetics.hatOn) {
            if (Cosmetics.hat == 0) {          // halo: four thin bars above the head
                box(matrices, queue, light, 0xFFFFE45C, -4, -11.5f, -4, 4, -10.8f, -3);
                box(matrices, queue, light, 0xFFFFE45C, -4, -11.5f, 3, 4, -10.8f, 4);
                box(matrices, queue, light, 0xFFFFE45C, -4, -11.5f, -3, -3, -10.8f, 3);
                box(matrices, queue, light, 0xFFFFE45C, 3, -11.5f, -3, 4, -10.8f, 3);
            } else if (Cosmetics.hat == 1) {   // crown
                box(matrices, queue, light, 0xFFF2B824, -4.6f, -10, -4.6f, 4.6f, -8.4f, 4.6f);
                for (float x = -4.6f; x <= 3.1f; x += 3.85f) {
                    for (float z = -4.6f; z <= 3.1f; z += 7.7f) box(matrices, queue, light, 0xFFF2B824, x, -12, z, x + 1.5f, -10, z + 1.5f);
                }
            } else {                           // top hat
                box(matrices, queue, light, 0xFF17171C, -5.5f, -9.2f, -5.5f, 5.5f, -8.4f, 5.5f);
                box(matrices, queue, light, 0xFF17171C, -3.5f, -15, -3.5f, 3.5f, -9.2f, 3.5f);
                box(matrices, queue, light, 0xFF9B45FF, -3.6f, -11, -3.6f, 3.6f, -9.6f, 3.6f);
            }
        }
        matrices.pop();

        if (Cosmetics.wingsOn) {
            int colour = Cosmetics.wings == 0 ? 0xFFF4F4FA : Cosmetics.wings == 1 ? 0xFF8A1620 : 0xFF9B45FF;
            float flap = 30 + 18 * (float) Math.sin(t * 3);
            for (int side = -1; side <= 1; side += 2) {
                matrices.push();
                matrices.translate(side / 16f, 2 / 16f, 3.2f / 16f);
                matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-side * flap));
                // Three feathers of different lengths
                box(matrices, queue, light, colour, Math.min(0, side * 14), -3, 0, Math.max(0, side * 14), 0, 0.5f);
                box(matrices, queue, light, colour, Math.min(0, side * 11), 0, 0, Math.max(0, side * 11), 3, 0.5f);
                box(matrices, queue, light, colour, Math.min(0, side * 7), 3, 0, Math.max(0, side * 7), 6, 0.5f);
                matrices.pop();
            }
        }

        if (Cosmetics.petOn) {   // hovers beside your shoulder
            matrices.push();
            matrices.translate(-11 / 16f, (-5 + 1.5f * (float) Math.sin(t * 2.5)) / 16f, 0);
            matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(10 * (float) Math.sin(t)));
            int[] colours = {0xFF6FCF5F, 0xFFF0A44B, 0xFFF4F4FF, 0xFFFFD23F};
            box(matrices, queue, light, colours[Cosmetics.pet], -2.5f, -2.5f, -2.5f, 2.5f, 2.5f, 2.5f);
            quad(matrices, queue, light, "pet/" + Cosmetics.pet, -1, -2.5f, -2.5f, -2.55f, 2.5f, -2.5f, -2.55f,
                    2.5f, 2.5f, -2.55f, -2.5f, 2.5f, -2.55f);
            matrices.pop();
        }
    }

    private static void box(MatrixStack m, OrderedRenderCommandQueue q, int light, int c,
                            float x1, float y1, float z1, float x2, float y2, float z2) {
        quad(m, q, light, "white", c, x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1);
        quad(m, q, light, "white", c, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        quad(m, q, light, "white", c, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        quad(m, q, light, "white", c, x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1);
        quad(m, q, light, "white", c, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        quad(m, q, light, "white", c, x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2);
    }

    // Corners go top-left, top-right, bottom-right, bottom-left
    private static void quad(MatrixStack matrices, OrderedRenderCommandQueue queue, int light, String texture,
                             int colour, float... p) {
        var id = Identifier.of("lsnclient", "textures/" + texture + ".png");
        queue.submitCustom(matrices, RenderLayers.entityCutoutNoCull(id), (entry, buffer) -> {
            float[] u = {0, 1, 1, 0}, v = {0, 0, 1, 1};
            for (int i = 0; i < 4; i++) {
                vertex(entry, buffer, light, colour, p[i * 3] / 16, p[i * 3 + 1] / 16, p[i * 3 + 2] / 16, u[i], v[i]);
            }
        });
    }

    private static void vertex(MatrixStack.Entry entry, VertexConsumer buffer, int light, int colour,
                               float x, float y, float z, float u, float v) {
        buffer.vertex(entry, x, y, z).color(colour).texture(u, v).overlay(OverlayTexture.DEFAULT_UV)
                .light(light).normal(entry, 0, -1, 0);
    }
}
