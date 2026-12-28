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
    private MatrixStack m;
    private OrderedRenderCommandQueue q;
    private int light;

    public CosmeticsFeature(FeatureRendererContext<PlayerEntityRenderState, PlayerEntityModel> context) {
        super(context);
    }

    @Override
    public void render(MatrixStack matrices, OrderedRenderCommandQueue queue, int brightness,
                       PlayerEntityRenderState state, float headYaw, float headPitch) {
        var player = MinecraftClient.getInstance().player;
        if (state.invisible || player == null || state.id != player.getId()) return;
        m = matrices;
        q = queue;
        light = brightness;
        double t = System.currentTimeMillis() / 1000.0;
        float walk = Math.min(1, state.limbSwingAmplitude);
        float swing = (float) Math.sin(state.limbSwingAnimationProgress * 0.66f) * walk;

        m.push();
        getContextModel().head.applyTransform(m);
        if (Headband.enabled) bandana(t, walk, swing);
        if (Cosmetics.hatOn) hat();
        m.pop();
        if (Cosmetics.wingsOn) wings(t, walk);
        if (Cosmetics.petOn) pet(t);
    }

    // Wide enough to sit outside helmets and the second skin layer
    private void bandana(double t, float walk, float swing) {
        String flag = "headband/" + Headband.country;
        float r = 5.35f, top = -7.3f, bottom = -4.8f;
        quad(flag, -1, -r, top, -r, r, top, -r, r, bottom, -r, -r, bottom, -r);
        quad(flag, -1, r, top, -r, r, top, r, r, bottom, r, r, bottom, -r);
        quad(flag, -1, r, top, r, -r, top, r, -r, bottom, r, r, bottom, r);
        quad(flag, -1, -r, top, r, -r, top, -r, -r, bottom, -r, -r, bottom, r);
        // Two loose tails at the back that swing as you walk
        for (int side = -1; side <= 1; side += 2) {
            m.push();
            m.translate(side * 1.2f / 16, -6 / 16f, r / 16);
            m.multiply(RotationAxis.POSITIVE_X.rotationDegrees(12 + 35 * walk + 6 * (float) Math.sin(t * 2.2 + side)));
            m.multiply(RotationAxis.POSITIVE_Z.rotationDegrees(side * 8 + side * swing * 14));
            quad(flag, -1, -0.9f, 0, 0, 0.9f, 0, 0, 1.2f, 6, 0.6f, -1.2f, 6, 0.6f);
            m.pop();
        }
    }

    private void hat() {
        if (Cosmetics.hat == 0) {
            float bob = (float) Math.sin(System.currentTimeMillis() / 400.0) * 0.4f;
            for (int i = 0; i < 16; i++) {   // a round halo
                double a = i * Math.PI / 8;
                float x = (float) Math.cos(a) * 4.2f, z = (float) Math.sin(a) * 4.2f;
                box(0xFFFFE45C, x - 0.9f, -12 + bob, z - 0.9f, x + 0.9f, -11.2f + bob, z + 0.9f);
            }
        } else if (Cosmetics.hat == 1) {
            box(0xFFF2B824, -5.3f, -10, -5.3f, 5.3f, -8.4f, 5.3f);
            for (float x = -5.3f; x <= 3.9f; x += 4.5f) {
                for (float z = -5.3f; z <= 3.9f; z += 9) box(0xFFF2B824, x, -12, z, x + 1.5f, -10, z + 1.5f);
            }
        } else {
            box(0xFF17171C, -6.5f, -9.4f, -6.5f, 6.5f, -8.6f, 6.5f);
            box(0xFF17171C, -4, -15.5f, -4, 4, -9.4f, 4);
            box(0xFF9B45FF, -4.1f, -11.2f, -4.1f, 4.1f, -9.8f, 4.1f);
        }
    }

    // One tapered feather or bone from (x1,y1) to (x2,y2)
    private void blade(int colour, float x1, float y1, float x2, float y2, float w1, float w2, float z) {
        float dx = x2 - x1, dy = y2 - y1, len = (float) Math.max(0.01, Math.hypot(dx, dy));
        float nx = -dy / len, ny = dx / len;
        quad("white", colour, x1 + nx * w1, y1 + ny * w1, z, x2 + nx * w2, y2 + ny * w2, z,
                x2 - nx * w2, y2 - ny * w2, z, x1 - nx * w1, y1 - ny * w1, z);
    }

    private void wings(double t, float walk) {
        double speed = 2.2 + walk * 2;
        float inner = 28 + 14 * (float) Math.sin(t * speed);
        float outer = 16 * (float) Math.sin(t * speed - 0.9);   // the tips lag behind
        for (int s = -1; s <= 1; s += 2) {
            m.push();
            m.translate(s * 1.5f / 16, 3 / 16f, 3.4f / 16);
            m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-s * inner));
            if (Cosmetics.wings == 1) {   // bat wing: membrane between dark bones
                blade(0xFF2A2A31, 0, 0, s * 9, -6, 0.9f, 0.6f, 0);
                quad("white", 0xFF121216, 0, 0, 0.1f, s * 9, -6, 0.1f, s * 9, 3, 0.1f, s * 1, 6, 0.1f);
                m.translate(s * 9 / 16f, -6 / 16f, 0);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-s * outer));
                float[][] tips = {{11, -2}, {10, 5}, {5, 10}, {0, 9}};
                for (int i = 0; i < 3; i++) {
                    quad("white", 0xFF16161B, 0, 0, 0.15f, s * tips[i][0], tips[i][1], 0.15f,
                            s * (tips[i][0] + tips[i + 1][0]) * 0.36f, (tips[i][1] + tips[i + 1][1]) * 0.36f, 0.15f,
                            s * tips[i + 1][0], tips[i + 1][1], 0.15f);
                }
                for (float[] tip : tips) blade(0xFF34343D, 0, 0, s * tip[0], tip[1], 0.55f, 0.15f, 0);
            } else {
                int base = Cosmetics.wings == 0 ? 0xFFFFFFFF : 0xFFB57BFF;
                int shade = Cosmetics.wings == 0 ? 0xFFD5E2E8 : 0xFF7E3FD1;
                // long inner feathers, then a layer of small ones on top
                for (int i = 0; i < 9; i++) {
                    float x = s * i * 1.0f, y = -i * 0.7f;
                    blade(i % 2 == 0 ? shade : base, x, y, x + s * (1 + i * 0.35f), y + 7 + i * 0.45f, 0.9f, 0.25f, 0.02f * i);
                }
                for (int i = 0; i < 9; i++) blade(base, s * i, -i * 0.7f, s * (i + 1.2f), -i * 0.7f + 3.5f, 1.1f, 0.3f, 0.35f);
                m.translate(s * 8.5f / 16, -6 / 16f, 0);
                m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(-s * outer));
                for (int i = 0; i < 10; i++) {   // flight feathers fanning out to the tip
                    double a = 1.45 - i * 0.19;
                    float len = 9 + i * 0.6f, x = s * i * 0.55f, y = -i * 0.45f;
                    blade(i % 2 == 0 ? base : shade, x, y, x + s * (float) Math.cos(a) * len, y + (float) Math.sin(a) * len,
                            0.85f, 0.15f, 0.05f * i);
                }
                for (int i = 0; i < 7; i++) blade(base, s * i * 0.7f, -i * 0.55f, s * (i * 0.7f + 2.5f), -i * 0.55f + 3, 1, 0.3f, 0.7f);
            }
            m.pop();
        }
    }

    private void pet(double t) {
        boolean sits = Cosmetics.pet == 5;   // the capybara rides on your shoulder
        float bob = sits ? 0 : 1.2f * (float) Math.sin(t * 2.4);
        boolean blink = t % 3.5 < 0.14;
        m.push();
        if (sits) m.translate(-6.5f / 16, -2.6f / 16, 0);
        else m.translate(-12 / 16f, (-4 + bob) / 16, 0);
        m.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(8 * (float) Math.sin(t * 0.9)));
        float wag = (float) Math.sin(t * 6);
        switch (Cosmetics.pet) {
            case 0 -> {   // slime that squashes as it bobs
                float q = 0.35f * (float) Math.sin(t * 4.8);
                box(0xFF7BDB69, -2.8f - q, -2.5f + q, -2.8f - q, 2.8f + q, 2.8f, 2.8f + q);
                face(-2.9f - q, 0, 0xFF1D4A16, blink);
            }
            case 1 -> {   // cat
                head(0xFFF2A952, 0xFFF2A952, blink);
                box(0xFFF2A952, -1.8f, 2, -1.5f, 1.8f, 4.6f, 2);
                box(0xFFFFE2B8, -1, 2.4f, -1.7f, 1, 4.2f, -1.4f);
                box(0xFFC97F2F, -0.5f + wag, 1, 2.6f, 0.5f + wag, 3.8f, 3.4f);
            }
            case 2 -> {   // ghost with a wavy hem
                box(0xFFF4FBFF, -3, -3, -2.5f, 3, 2.2f, 2.5f);
                for (int i = 0; i < 4; i++) {
                    float x = -3 + i * 1.6f, drop = 1 + 0.6f * (float) Math.sin(t * 5 + i * 1.7);
                    box(0xFFE2F1FA, x, 2.2f, -2.5f, x + 1.2f, 2.2f + drop, 2.5f);
                }
                face(-2.6f, -0.6f, 0xFF23233A, blink);
                box(0xFF23233A, -0.5f, 0.7f, -2.6f, 0.5f, 1.8f, -2.5f);
            }
            case 3 -> {   // bee
                box(0xFFFFCF3A, -2.6f, -2.4f, -2.6f, 2.6f, 2.4f, 1);
                box(0xFF4A2A18, -2.6f, -2.4f, 1, 2.6f, 2.4f, 2.4f);
                box(0xFFFFCF3A, -2.6f, -2.4f, 2.4f, 2.6f, 2.4f, 3.6f);
                box(0xFF4A2A18, -2.6f, -2.4f, 3.6f, 2.6f, 2.4f, 4.6f);
                face(-2.7f, -0.4f, 0xFF1C2B4A, blink);
                for (int s = -1; s <= 1; s += 2) {
                    box(0xFF3A2416, s * 1.2f - 0.25f, -4.4f, -2.6f, s * 1.2f + 0.25f, -2.4f, -2.1f);
                    box(0xFF3A2416, s * 1.5f - 0.3f, 2.4f, -1, s * 1.5f + 0.3f, 3.4f, -0.4f);
                    float lift = 2.2f * (float) Math.sin(t * 28);
                    quad("white", 0xFFE4F8FF, s * 0.5f, -2.5f, -0.5f, s * 4.5f, -3.5f - lift, -0.5f,
                            s * 4.5f, -3.5f - lift, 2.5f, s * 0.5f, -2.5f, 1.5f);
                }
            }
            case 4 -> {   // little bear in a jumper
                head(0xFFF7F5F2, 0xFFF7F5F2, blink);
                box(0xFFD9853B, -2.4f, 2, -1.8f, 2.4f, 5.2f, 1.8f);
                for (int s = -1; s <= 1; s += 2) {
                    box(0xFFC9742E, s * 2.4f, 2.4f, -0.8f, s * 3.6f, 4.4f, 0.8f);
                    box(0xFFF7F5F2, s * 2.5f, 4.4f, -0.7f, s * 3.5f, 5.2f, 0.7f);
                    box(0xFFF7F5F2, s * 0.4f, 5.2f, -1.2f, s * 1.9f, 6.4f, 0.8f);
                }
            }
            default -> {   // capybara sitting on a little plank
                box(0xFF6B4A2E, -3.2f, 3, -4, 3.2f, 3.8f, 4);
                box(0xFFA87248, -2.2f, -0.4f, -2, 2.2f, 3, 3.4f);
                box(0xFFB57E52, -1.9f, -2.8f, -3.6f, 1.9f, 0.8f, 0);
                box(0xFF6E5345, -1.5f, -1.6f, -4.6f, 1.5f, 0.6f, -3.6f);
                for (int s = -1; s <= 1; s += 2) box(0xFF5C3D28, s * 1.1f, -3.8f, -1, s * 2, -2.8f, -0.3f);
                if (!blink) for (int s = -1; s <= 1; s += 2) box(0xFF1A120C, s * 0.8f, -2, -3.7f, s * 1.5f, -1.3f, -3.6f);
            }
        }
        m.pop();
    }

    private void head(int colour, int ears, boolean blink) {
        box(colour, -3, -3, -2.6f, 3, 2, 2.4f);
        for (int s = -1; s <= 1; s += 2) box(ears, s * 1.4f, -4.6f, -1, s * 3, -3, 0.4f);
        face(-2.7f, -0.8f, 0xFF1E1A22, blink);
        box(0xFF3A2A30, -0.4f, 0.3f, -2.75f, 0.4f, 0.9f, -2.65f);
    }

    // Big shiny eyes and rosy cheeks on the front face
    private void face(float z, float y, int eye, boolean blink) {
        for (int s = -1; s <= 1; s += 2) {
            box(eye, s * 0.8f, blink ? y + 0.6f : y - 0.4f, z - 0.05f, s * 1.9f, y + 0.9f, z);
            if (!blink) box(0xFFFFFFFF, s * 1.25f - 0.2f, y - 0.2f, z - 0.1f, s * 1.25f + 0.2f, y + 0.2f, z - 0.05f);
            box(0xFFFF9BB5, s * 1.7f, y + 1.2f, z - 0.05f, s * 2.5f, y + 1.7f, z);
        }
    }

    private void box(int c, float x1, float y1, float z1, float x2, float y2, float z2) {
        quad("white", c, x1, y1, z1, x2, y1, z1, x2, y2, z1, x1, y2, z1);
        quad("white", c, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        // slightly darker sides and underside give the shapes some depth
        int side = shade(c, 0.88f);
        quad("white", side, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        quad("white", side, x2, y1, z1, x2, y1, z2, x2, y2, z2, x2, y2, z1);
        quad("white", c, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        quad("white", shade(c, 0.75f), x1, y2, z1, x2, y2, z1, x2, y2, z2, x1, y2, z2);
    }

    private static int shade(int c, float f) {
        return (c & 0xFF000000) | (int) (((c >> 16) & 255) * f) << 16 | (int) (((c >> 8) & 255) * f) << 8 | (int) ((c & 255) * f);
    }

    // Corners go top-left, top-right, bottom-right, bottom-left
    private void quad(String texture, int colour, float... p) {
        var id = Identifier.of("lsnclient", "textures/" + texture + ".png");
        int l = light;
        q.submitCustom(m, RenderLayers.entityCutoutNoCull(id), (entry, buffer) -> {
            float[] u = {0, 1, 1, 0}, v = {0, 0, 1, 1};
            for (int i = 0; i < 4; i++) {
                vertex(entry, buffer, l, colour, p[i * 3] / 16, p[i * 3 + 1] / 16, p[i * 3 + 2] / 16, u[i], v[i]);
            }
        });
    }

    private static void vertex(MatrixStack.Entry entry, VertexConsumer buffer, int light, int colour,
                               float x, float y, float z, float u, float v) {
        buffer.vertex(entry, x, y, z).color(colour).texture(u, v).overlay(OverlayTexture.DEFAULT_UV)
                .light(light).normal(entry, 0, -1, 0);
    }
}
