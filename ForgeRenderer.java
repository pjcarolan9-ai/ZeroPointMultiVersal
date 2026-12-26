package com.zeropoint.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import com.zeropoint.ForgeStationEntity;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** The scepter floats and turns; the shards circle it and spiral inwards while forging. */
public class ForgeRenderer implements BlockEntityRenderer<ForgeStationEntity> {
    public ForgeRenderer(BlockEntityRendererProvider.Context context) {}

    @Override
    public void render(ForgeStationEntity forge, float partial, PoseStack pose, MultiBufferSource buffers,
                       int light, int overlay) {
        if (forge.getLevel() == null) return;
        float time = forge.getLevel().getGameTime() % 24000 + partial;
        float k = forge.progress == 0 ? 0 : Math.min(1, (forge.progress + partial) / ForgeStationEntity.FORGE_TIME);
        float spin = time * 2 + k * k * 1800;
        float lift = 1.55f + 0.5f * k + (float) Math.sin(time * 0.08) * 0.05f;
        draw(forge, forge.items.get(0), pose, buffers, overlay, 0.5, lift, 0.5, spin, 1.6f);
        for (int i = 1; i < 4; i++) {
            double q = Math.toRadians(spin * 0.6 + i * 120), r = 0.95 * (1 - k);
            draw(forge, forge.items.get(i), pose, buffers, overlay, 0.5 + Math.cos(q) * r, lift + 0.35 * k,
                    0.5 + Math.sin(q) * r, -spin, 1f - 0.6f * k);
        }
    }

    private void draw(ForgeStationEntity forge, ItemStack stack, PoseStack pose, MultiBufferSource buffers,
                      int overlay, double x, double y, double z, float spin, float scale) {
        if (stack.isEmpty()) return;
        pose.pushPose();
        pose.translate(x, y, z);
        pose.mulPose(Axis.YP.rotationDegrees(spin));
        pose.scale(scale, scale, scale);
        Minecraft.getInstance().getItemRenderer().renderStatic(stack, ItemDisplayContext.GROUND, 0xF000F0, overlay,
                pose, buffers, forge.getLevel(), 0);
        pose.popPose();
    }
}
