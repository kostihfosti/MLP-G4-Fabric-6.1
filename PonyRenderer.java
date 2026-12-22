package com.ponymod;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraftforge.client.event.RenderPlayerEvent;
import org.joml.Matrix3f;
import org.joml.Matrix4f;

/** Модель собрана из кубиков. Размеры в пикселях (1/16 блока), перёд смотрит в -Z. */
public class PonyRenderer {
    private static final ResourceLocation WHITE = new ResourceLocation(PonyMod.ID, "textures/white.png");

    private final PoseStack pose;
    private final VertexConsumer buffer;
    private final int light, overlay;

    private PonyRenderer(PoseStack pose, VertexConsumer buffer, int light, int overlay) {
        this.pose = pose;
        this.buffer = buffer;
        this.light = light;
        this.overlay = overlay;
    }

    public static void render(RenderPlayerEvent.Pre e, CompoundTag t) {
        Player p = e.getEntity();
        float pt = e.getPartialTick();
        PoseStack pose = e.getPoseStack();
        int overlay = OverlayTexture.pack(0f, p.hurtTime > 0);
        PonyRenderer r = new PonyRenderer(pose,
                e.getMultiBufferSource().getBuffer(RenderType.entityCutoutNoCull(WHITE)), e.getPackedLight(), overlay);

        float bodyYaw = Mth.rotLerp(pt, p.yBodyRotO, p.yBodyRot);
        float headYaw = Mth.wrapDegrees(Mth.rotLerp(pt, p.yHeadRotO, p.yHeadRot) - bodyYaw);
        float pitch = Mth.lerp(pt, p.xRotO, p.getXRot());
        float walk = p.walkAnimation.position(pt);
        float amount = Math.min(1f, p.walkAnimation.speed(pt));
        float swing = Mth.cos(walk * 0.67f) * amount * 40f;

        int body = t.getInt("body"), mane = t.getInt("mane"), tail = t.getInt("tail"), eyes = t.getInt("eyes");
        int type = t.getInt("type");

        pose.pushPose();
        pose.mulPose(Axis.YP.rotationDegrees(180 - bodyYaw));
        if (p.isCrouching()) pose.translate(0, -0.1, 0);
        pose.scale(1 / 16f, 1 / 16f, 1 / 16f);

        // туловище и шея
        r.box(-5, 9, -7, 5, 17, 10, body);
        r.box(-3, 15, -8, 3, 21, -3, body);

        // ноги: по диагонали в такт
        r.leg(-3, -5, swing, body);
        r.leg(3, -5, -swing, body);
        r.leg(-3, 8, -swing, body);
        r.leg(3, 8, swing, body);

        // голова
        pose.pushPose();
        pose.translate(0, 19, -6);
        pose.mulPose(Axis.YP.rotationDegrees(-headYaw));
        pose.mulPose(Axis.XP.rotationDegrees(-pitch));
        r.box(-5, -1, -7, 5, 9, 2, body);       // голова
        r.box(-3, -1, -10, 3, 3, -7, body);     // мордочка
        r.box(-4.5f, 9, -2, -2.5f, 12, 0, body);   // уши
        r.box(2.5f, 9, -2, 4.5f, 12, 0, body);
        for (int side = -1; side <= 1; side += 2) {
            float x = side * 2.6f;
            r.box(x - 1.4f, 2, -7.2f, x + 1.4f, 6, -7, 0xFFFFFF);
            r.box(x - 1f, 2, -7.35f, x + 1f, 5, -7.2f, eyes);
            r.box(x - 0.5f, 2.5f, -7.45f, x + 0.5f, 4, -7.35f, 0x101010);
        }
        r.box(-2, 9, -7.5f, 2, 11, -2, mane);        // чёлка
        r.box(-2, 3, 2, 2, 11, 4, mane);             // грива сзади
        r.box(-2, 9, -2, 2, 11, 2, mane);
        if (type == PonyData.UNICORN) {
            r.box(-1, 9, -6.5f, 1, 12, -4.5f, body);
            r.box(-0.5f, 12, -6, 0.5f, 15, -5, body);
        }
        pose.popPose();

        r.box(-1.5f, 12, 2 - 8, 1.5f, 18.5f, -2, mane); // грива на шее

        // хвост
        pose.pushPose();
        pose.translate(0, 16, 10);
        pose.mulPose(Axis.YP.rotationDegrees(Mth.sin((p.tickCount + pt) * 0.1f) * 8));
        r.box(-2, -3, 0, 2, 1, 4, tail);
        r.box(-2.5f, -12, 2, 2.5f, -1, 6, tail);
        pose.popPose();

        if (type == PonyData.PEGASUS) {
            boolean air = !p.onGround() && !p.isInWater() && !p.isPassenger();
            float flap = air ? 20 + Mth.sin((p.tickCount + pt) * 0.8f) * 35 : -75;
            for (int side = -1; side <= 1; side += 2) {
                pose.pushPose();
                pose.translate(side * 5.2f, 15, -1);
                pose.mulPose(Axis.ZP.rotationDegrees(side * flap));
                for (int i = 0; i < 3; i++) {
                    float len = 12 - i * 2.5f;
                    r.box(Math.min(0, side * len), -i * 0.2f, -3 + i * 3, Math.max(0, side * len), 1 - i * 0.2f, i * 3, body);
                }
                pose.popPose();
            }
        }
        pose.popPose();
    }

    private void leg(float x, float z, float angle, int color) {
        pose.pushPose();
        pose.translate(x, 10, z);
        pose.mulPose(Axis.XP.rotationDegrees(angle));
        box(-2, -10, -2, 2, 0, 2, color);
        pose.popPose();
    }

    private void box(float x1, float y1, float z1, float x2, float y2, float z2, int c) {
        quad(c, 0, -1, 0, x1, y1, z1, x2, y1, z1, x2, y1, z2, x1, y1, z2);
        quad(c, 0, 1, 0, x1, y2, z2, x2, y2, z2, x2, y2, z1, x1, y2, z1);
        quad(c, 0, 0, -1, x1, y2, z1, x2, y2, z1, x2, y1, z1, x1, y1, z1);
        quad(c, 0, 0, 1, x1, y1, z2, x2, y1, z2, x2, y2, z2, x1, y2, z2);
        quad(c, -1, 0, 0, x1, y1, z1, x1, y1, z2, x1, y2, z2, x1, y2, z1);
        quad(c, 1, 0, 0, x2, y2, z1, x2, y2, z2, x2, y1, z2, x2, y1, z1);
    }

    private void quad(int c, float nx, float ny, float nz, float... v) {
        Matrix4f m = pose.last().pose();
        Matrix3f n = pose.last().normal();
        for (int i = 0; i < 12; i += 3) {
            buffer.vertex(m, v[i], v[i + 1], v[i + 2])
                    .color(c >> 16 & 255, c >> 8 & 255, c & 255, 255)
                    .uv(0.5f, 0.5f).overlayCoords(overlay).uv2(light)
                    .normal(n, nx, ny, nz).endVertex();
        }
    }
}
