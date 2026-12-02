package com.alemarcuzzi.ben10;

import com.mojang.blaze3d.matrix.MatrixStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.IRenderTypeBuffer;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.entity.model.BipedModel;
import net.minecraft.client.renderer.model.ModelRenderer;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.util.ResourceLocation;
import net.minecraft.util.math.vector.Vector3f;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.client.event.RenderPlayerEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Client-side alien body morphs. The server sends the selected form through MorphSyncPacket.
 * Each form uses a distinct silhouette and a palette tint over the player's skin texture.
 */
@Mod.EventBusSubscriber(modid = Ben10Mod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AlienMorphRenderer {
    private static final Map<UUID, Integer> FORMS = new ConcurrentHashMap<>();
    private AlienMorphRenderer() {}

    public static void setForm(UUID playerId, int form) {
        if (form < 0) FORMS.remove(playerId);
        else FORMS.put(playerId, form);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        PlayerEntity player = event.getPlayer();
        Integer form = FORMS.get(player.getUUID());
        if (form == null || form < 0 || form >= 10) return;

        event.setCanceled(true);
        float partial = event.getPartialTicks();
        float limbSwing = player.walkAnimation.position(partial);
        float limbAmount = player.walkAnimation.speed(partial);
        AlienModel model = new AlienModel(form);
        model.prepareMobModel(player, limbSwing, limbAmount, partial);
        model.setupAnim(player, limbSwing, limbAmount, player.tickCount + partial, player.yHeadRot - player.yBodyRot, player.getXRot());

        MatrixStack stack = event.getMatrixStack();
        stack.pushPose();
        stack.translate(0.0D, 0.0D, 0.0D);
        // A brief Omnitrix pulse accompanies the morph without changing the player's hitbox.
        float pulse = player.tickCount < 12 ? 1.0F + (float)Math.sin((player.tickCount + partial) * Math.PI / 12.0D) * 0.07F : 1.0F;
        stack.scale(pulse, pulse, pulse);
        if (player.tickCount < 12) stack.mulPose(Vector3f.YP.rotationDegrees((12.0F - player.tickCount - partial) * 2.0F));
        ResourceLocation skin = Minecraft.getInstance().getSkinManager().getInsecureSkinLocation(player.getGameProfile());
        IRenderTypeBuffer buffers = event.getBuffers();
        model.renderToBuffer(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(skin)),
                event.getLight(), OverlayTexture.NO_OVERLAY, model.red, model.green, model.blue, 1.0F);
        stack.popPose();
    }

    private static final class AlienModel extends BipedModel<PlayerEntity> {
        final float red, green, blue;

        AlienModel(int form) {
            super(0.0F);
            float[][] colors = {
                {1.00F, 0.36F, 0.08F}, // Heatblast
                {0.24F, 0.78F, 0.30F}, // Four Arms
                {0.22F, 0.88F, 0.94F}, // Diamondhead
                {0.16F, 0.88F, 0.42F}, // XLR8
                {0.84F, 0.54F, 0.25F}, // Wildmutt
                {0.48F, 0.78F, 0.58F}, // Grey Matter
                {0.36F, 0.80F, 0.38F}, // Stinkfly
                {0.28F, 0.62F, 0.82F}, // Ripjaws
                {0.18F, 0.78F, 0.42F}, // Upgrade
                {0.48F, 0.82F, 0.76F}  // Ghostfreak
            };
            red = colors[form][0]; green = colors[form][1]; blue = colors[form][2];

            switch (form) {
                case 0: // Heatblast: crown flames and shoulder fire ridges
                    add(head, 0, -10, -2, 8, 5, 7, 0, 0);
                    add(body, -5, -2, -3, 4, 7, 4, 0, 0);
                    add(body, 1, -4, -3, 4, 9, 4, 0, 0);
                    break;
                case 1: // Four Arms: broad torso and second pair of arms
                    add(body, -3, -1, -2, 14, 13, 5, 0, 0);
                    add(rightArm, -2, 1, -1, 5, 8, 5, 0, 0);
                    add(leftArm, -3, 1, -1, 5, 8, 5, 0, 0);
                    add(body, -10, 1, -2, 4, 9, 4, 0, 0);
                    add(body, 6, 1, -2, 4, 9, 4, 0, 0);
                    break;
                case 2: // Diamondhead: crystal spikes
                    add(head, -4, -9, -5, 3, 7, 3, 0, 0);
                    add(head, 2, -10, -4, 3, 8, 3, 0, 0);
                    add(body, -7, 0, -3, 4, 8, 4, 0, 0);
                    add(body, 3, -2, -3, 4, 8, 4, 0, 0);
                    break;
                case 3: // XLR8: aerodynamic crest and tail
                    add(head, -3, -8, -6, 6, 3, 5, 0, 0);
                    add(body, -2, 8, 2, 4, 3, 10, 0, 0);
                    add(rightLeg, -1, 8, -1, 4, 4, 5, 0, 0);
                    add(leftLeg, -2, 8, -1, 4, 4, 5, 0, 0);
                    break;
                case 4: // Wildmutt: muzzle and shoulder armor
                    add(head, -3, 1, -7, 6, 4, 5, 0, 0);
                    add(head, -5, -3, -4, 3, 3, 4, 0, 0);
                    add(head, 2, -3, -4, 3, 3, 4, 0, 0);
                    break;
                case 5: // Grey Matter: compact alien proportions
                    add(head, -4, -3, -3, 8, 6, 6, 0, 0);
                    add(body, -3, 0, -2, 6, 7, 4, 0, 0);
                    break;
                case 6: // Stinkfly: wings and antennae
                    add(head, -1, -10, -2, 2, 4, 2, 0, 0);
                    add(body, -13, 0, 2, 12, 2, 7, 0, 0);
                    add(body, 1, 0, 2, 12, 2, 7, 0, 0);
                    add(body, -9, 3, 3, 8, 2, 5, 0, 0);
                    add(body, 1, 3, 3, 8, 2, 5, 0, 0);
                    break;
                case 7: // Ripjaws: jaw and fin
                    add(head, -3, 2, -7, 6, 4, 5, 0, 0);
                    add(head, -1, -9, 1, 2, 5, 3, 0, 0);
                    add(body, -2, 7, 2, 4, 4, 7, 0, 0);
                    break;
                case 8: // Upgrade: smooth tech plating
                    add(body, -5, -1, -3, 10, 10, 6, 0, 0);
                    add(rightArm, -1, 0, -3, 4, 8, 5, 0, 0);
                    add(leftArm, -3, 0, -3, 4, 8, 5, 0, 0);
                    break;
                case 9: // Ghostfreak: trailing tendrils
                    add(body, -1, 8, 2, 2, 9, 2, 0, 0);
                    add(body, -5, 10, 2, 2, 7, 2, 0, 0);
                    add(body, 3, 10, 2, 2, 7, 2, 0, 0);
                    add(head, -3, -8, -4, 6, 2, 2, 0, 0);
                    break;
            }
        }

        private static void add(ModelRenderer parent, float x, float y, float z,
                                int width, int height, int depth, int u, int v) {
            ModelRenderer part = new ModelRenderer(64, 64, u, v);
            part.setPos(x, y, z);
            part.addBox(0, 0, 0, width, height, depth);
            parent.addChild(part);
        }
    }
}
