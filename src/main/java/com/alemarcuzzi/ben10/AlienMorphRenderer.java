package com.alemarcuzzi.ben10;

import com.mojang.blaze3d.matrix.MatrixStack;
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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/**
 * First complete morph pass for the main Ben 10 continuities.
 * Body parts are rendered as a separate alien silhouette, not as the player's skin.
 * The model is deliberately Minecraft-shaped, with individual anatomy add-ons per form.
 */
@Mod.EventBusSubscriber(modid = Ben10Mod.MODID, value = Dist.CLIENT, bus = Mod.EventBusSubscriber.Bus.FORGE)
public final class AlienMorphRenderer {
    private static final Map<UUID, Integer> FORMS = new ConcurrentHashMap<>();
    private static final ResourceLocation WHITE = new ResourceLocation(Ben10Mod.MODID, "textures/entity/alien_white.png");

    // Palette sampled from each character's dominant screen colors. Accent pieces add contrast.
    private static final int[] COLORS = {
        0xF26422, 0xB9232C, 0x70D6D1, 0x0874B8, 0xC87531, 0x8DAD65, 0x7DAF31, 0xA8B98C, 0x171D1D, 0xD7E2DF,
        0xD9D5B5, 0x3D963B, 0x777B83, 0xC1A36D, 0x56616C, 0x9EBB42, 0xD9D9D2, 0x293252, 0xB52A35, 0x82A96E,
        0xE6C72A, 0x67B6D0, 0x348A43, 0xD9E5E6, 0xA4A04D, 0xC74842, 0x7959B5, 0x9D6035, 0x3D6094, 0x4A619D,
        0x79C83E, 0x171820, 0xB5A64D, 0x788BA8, 0xA84A3B, 0xD45E2A, 0xB92D31, 0x83A968, 0xD96A32, 0xD69A58,
        0xA7864A, 0x29356A, 0xA58C3F, 0x7C9D58, 0x285083, 0xAD5732, 0xC8D5D7, 0x293E36, 0xC23A3D, 0x80383D,
        0x78AF43, 0xB05A3A, 0x6FA0BB, 0xC5D9BB, 0x9C765C, 0xDDBA50, 0xA27B36, 0x4D9EB4, 0x73963A, 0x66788C,
        0x929C9B, 0xBCA274, 0x79354C, 0xB95C22, 0x2B85C0, 0x647E2C, 0x573E70, 0x2E9DBD, 0x9D452F, 0x75513A,
        0xB96748, 0x427C9D, 0xA16337, 0x71454E, 0x398FBD, 0x83A64C, 0x6AA6B9, 0x456D99
    };

    private AlienMorphRenderer() {}

    public static void setForm(UUID playerId, int form) {
        if (form < 0) FORMS.remove(playerId);
        else FORMS.put(playerId, form);
    }

    @SubscribeEvent
    public static void onRenderPlayer(RenderPlayerEvent.Pre event) {
        PlayerEntity player = event.getPlayer();
        Integer form = FORMS.get(player.getUUID());
        if (form == null || form < 0 || form >= Ben10Mod.ALIENS.length || form >= COLORS.length) return;

        event.setCanceled(true);
        float partial = event.getPartialRenderTick();
        float limbSwing = player.animationPosition;
        float limbAmount = player.animationSpeed;
        AlienModel model = new AlienModel(form);
        model.prepareMobModel(player, limbSwing, limbAmount, partial);
        model.setupAnim(player, limbSwing, limbAmount, player.tickCount + partial,
                player.yHeadRot - player.yBodyRot, player.xRot);

        MatrixStack stack = event.getMatrixStack();
        stack.pushPose();
        // Green Omnitrix pulse while the morph settles.
        float pulse = player.tickCount < 12
                ? 1.0F + (float)Math.sin((player.tickCount + partial) * Math.PI / 12.0D) * 0.07F
                : 1.0F;
        stack.scale(model.sizeScale * pulse, model.sizeScale * pulse, model.sizeScale * pulse);
        if (player.tickCount < 12) {
            stack.mulPose(Vector3f.YP.rotationDegrees((12.0F - player.tickCount - partial) * 2.0F));
        }
        IRenderTypeBuffer buffers = event.getBuffers();
        model.renderToBuffer(stack, buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE)),
                event.getLight(), OverlayTexture.NO_OVERLAY, model.red, model.green, model.blue, 1.0F);
        model.renderAccents(stack, buffers, event.getLight());
        stack.popPose();
    }

    private static final class Accent {
        final ModelRenderer part;
        final float r, g, b;
        Accent(ModelRenderer part, float r, float g, float b) {
            this.part = part; this.r = r; this.g = g; this.b = b;
        }
    }

    private static final class AlienModel extends BipedModel<PlayerEntity> {
        final float red, green, blue;
        final float sizeScale;
        private final List<Accent> accents = new ArrayList<>();
        private ModelRenderer leftWing;
        private ModelRenderer rightWing;
        private ModelRenderer tail;
        private ModelRenderer antenna;

        AlienModel(int form) {
            super(0.0F);
            int color = COLORS[form];
            red = ((color >> 16) & 255) / 255.0F;
            green = ((color >> 8) & 255) / 255.0F;
            blue = (color & 255) / 255.0F;
            sizeScale = getSizeScale(form);
            buildBase(form);
            int dark = (int)(((color >> 16) & 255) * 0.24F) << 16
                    | (int)(((color >> 8) & 255) * 0.24F) << 8
                    | (int)((color & 255) * 0.24F);
            addBadge();
            addAccent(-4, 1, -2.4F, 1, 8, 1, 0.035F, 0.035F, 0.035F);

            switch (form) {
                case 0: // Heatblast: volcanic crown, shoulder magma and flame ridges
                    add(head, -3, -10, -2, 6, 5, 6, 0, 0);
                    add(head, -5, -8, 0, 3, 5, 3, 0, 0);
                    add(head, 2, -9, 0, 3, 6, 3, 0, 0);
                    add(body, -5, -2, -3, 4, 7, 4, 0, 0);
                    add(body, 1, -4, -3, 4, 9, 4, 0, 0);
                    addAccent(-3, -7, -3, 6, 2, 1, 1.0F, 0.78F, 0.08F);
                    break;
                case 1: // Four Arms: broad torso, heavy forearms and second arm pair
                    add(body, -3, -1, -2, 14, 13, 5, 0, 0);
                    add(rightArm, -2, 1, -1, 5, 8, 5, 0, 0);
                    add(leftArm, -3, 1, -1, 5, 8, 5, 0, 0);
                    add(body, -10, 1, -2, 4, 9, 4, 0, 0);
                    add(body, 6, 1, -2, 4, 9, 4, 0, 0);
                    addAccent(-7, 4, -3, 14, 2, 1, 0.08F, 0.08F, 0.08F);
                    break;
                case 2: // Diamondhead: tall crystal crown and shoulder crystals
                    add(head, -4, -9, -5, 3, 7, 3, 0, 0);
                    add(head, 2, -10, -4, 3, 8, 3, 0, 0);
                    add(body, -7, 0, -3, 4, 8, 4, 0, 0);
                    add(body, 3, -2, -3, 4, 8, 4, 0, 0);
                    addAccent(-2, 2, -3, 4, 5, 1, 0.18F, 0.87F, 0.86F);
                    break;
                case 3: // XLR8: long aerodynamic crest, tail and ankle runners
                    add(head, -3, -8, -6, 6, 3, 5, 0, 0);
                    tail = add(body, -2, 8, 2, 4, 3, 10, 0, 0);
                    add(rightLeg, -1, 8, -1, 4, 4, 5, 0, 0);
                    add(leftLeg, -2, 8, -1, 4, 4, 5, 0, 0);
                    addAccent(-4, -3, -5, 8, 2, 1, 0.02F, 0.02F, 0.02F);
                    break;
                case 4: // Wildmutt: eyeless muzzle, sensory ridges and broad paws
                    add(head, -3, 1, -7, 6, 4, 5, 0, 0);
                    add(head, -5, -3, -4, 3, 3, 4, 0, 0);
                    add(head, 2, -3, -4, 3, 3, 4, 0, 0);
                    add(rightArm, -1, 8, -2, 5, 4, 5, 0, 0);
                    add(leftArm, -4, 8, -2, 5, 4, 5, 0, 0);
                    addAccent(-2, 2, -8, 4, 1, 1, 0.12F, 0.06F, 0.03F);
                    break;
                case 5: // Grey Matter: oversized head and compact body
                    add(head, -4, -3, -3, 8, 6, 6, 0, 0);
                    add(body, -3, 0, -2, 6, 7, 4, 0, 0);
                    addAccent(-3, -1, -4, 6, 2, 1, 0.55F, 0.75F, 0.35F);
                    break;
                case 6: // Stinkfly: antenna, two pairs of broad wings
                    antenna = add(head, -1, -10, -2, 2, 4, 2, 0, 0);
                    leftWing = add(body, -13, 0, 2, 12, 2, 7, 0, 0);
                    rightWing = add(body, 1, 0, 2, 12, 2, 7, 0, 0);
                    add(body, -9, 3, 3, 8, 2, 5, 0, 0);
                    add(body, 1, 3, 3, 8, 2, 5, 0, 0);
                    addAccent(-3, 3, -3, 6, 4, 1, 0.12F, 0.22F, 0.04F);
                    break;
                case 7: // Ripjaws: lower jaw, dorsal fin and gill plates
                    add(head, -3, 2, -7, 6, 4, 5, 0, 0);
                    add(head, -1, -9, 1, 2, 5, 3, 0, 0);
                    add(body, -2, 7, 2, 4, 4, 7, 0, 0);
                    add(body, -6, 2, 1, 3, 5, 2, 0, 0);
                    add(body, 3, 2, 1, 3, 5, 2, 0, 0);
                    break;
                case 8: // Upgrade: smooth armor plating and tech visor
                    add(body, -5, -1, -3, 10, 10, 6, 0, 0);
                    add(rightArm, -1, 0, -3, 4, 8, 5, 0, 0);
                    add(leftArm, -3, 0, -3, 4, 8, 5, 0, 0);
                    addAccent(-4, -6, -4, 8, 2, 1, 0.05F, 0.05F, 0.05F);
                    break;
                case 9: // Ghostfreak: smooth head, spinal tendrils
                    add(body, -1, 8, 2, 2, 9, 2, 0, 0);
                    add(body, -5, 10, 2, 2, 7, 2, 0, 0);
                    add(body, 3, 10, 2, 2, 7, 2, 0, 0);
                    add(head, -3, -8, -4, 6, 2, 2, 0, 0);
                    addAccent(-4, -5, -5, 8, 2, 1, 0.10F, 0.12F, 0.14F);
                    break;

                case 10: // Cannonbolt: rounded armored shell and belly plates
                    add(body, -6, 0, -3, 12, 12, 7, 0, 0);
                    add(body, -5, -2, 1, 10, 10, 5, 0, 0);
                    add(head, -4, -9, -3, 8, 3, 6, 0, 0);
                    break;
                case 11: // Wildvine: seed pods, vines and leafy crown
                    add(head, -1, -10, -2, 2, 5, 2, 0, 0);
                    add(body, -7, 0, 1, 3, 9, 3, 0, 0);
                    add(body, 4, 1, 1, 3, 9, 3, 0, 0);
                    add(body, -3, 9, 1, 2, 8, 2, 0, 0);
                    break;
                case 12: // Blitzwolfer: wolf ears and long muzzle
                    add(head, -5, -10, -2, 4, 5, 4, 0, 0);
                    add(head, 2, -10, -2, 4, 5, 4, 0, 0);
                    add(head, -3, 0, -7, 6, 4, 5, 0, 0);
                    break;
                case 13: // Snare-oh: wrapped head and mummy strips
                    add(head, -4, -8, -5, 8, 8, 1, 0, 0);
                    add(body, -5, 2, -3, 10, 2, 6, 0, 0);
                    add(body, -5, 7, -3, 10, 2, 6, 0, 0);
                    break;
                case 14: // Frankenstrike: bolts and raised shoulder mass
                    add(head, -1, -10, -2, 2, 5, 4, 0, 0);
                    add(body, -6, 0, -3, 4, 8, 5, 0, 0);
                    add(body, 3, 0, -3, 4, 8, 5, 0, 0);
                    break;
                case 15: // Upchuck: large rounded belly and mouth
                case 32: // Murk Upchuck
                    add(body, -6, 3, -4, 12, 8, 7, 0, 0);
                    add(head, -3, 0, -6, 6, 4, 4, 0, 0);
                    addAccent(-2, 2, -7, 4, 1, 1, 0.10F, 0.10F, 0.08F);
                    break;
                case 16: // Ditto: small head and duplicate-like cheek plates
                    add(head, -1, -9, -3, 2, 4, 2, 0, 0);
                    add(body, -5, 1, -3, 3, 5, 4, 0, 0);
                    add(body, 2, 1, -3, 3, 5, 4, 0, 0);
                    break;
                case 17: // Eye Guy: eyes across torso and forehead
                    add(head, -6, -4, -5, 3, 3, 2, 0, 0);
                    add(head, 3, -4, -5, 3, 3, 2, 0, 0);
                    add(body, -6, 2, -3, 3, 3, 2, 0, 0);
                    add(body, 3, 6, -3, 3, 3, 2, 0, 0);
                    break;
                case 18: // Way Big: tall cosmic crest and broad shoulders
                    add(head, -5, -11, -3, 10, 5, 6, 0, 0);
                    add(body, -8, -2, -3, 16, 13, 6, 0, 0);
                    add(body, -10, 0, -2, 4, 9, 4, 0, 0);
                    add(body, 6, 0, -2, 4, 9, 4, 0, 0);
                    break;
                case 19: // Spitter: cheek sacs and broad mouth
                    add(head, -5, 0, -6, 10, 5, 5, 0, 0);
                    add(head, -7, -1, -1, 3, 5, 4, 0, 0);
                    add(head, 4, -1, -1, 3, 5, 4, 0, 0);
                    break;
                case 20: // Buzzshock: antennae and electrical side fins
                    add(head, -4, -11, 0, 2, 5, 2, 0, 0);
                    add(head, 2, -11, 0, 2, 5, 2, 0, 0);
                    add(body, -7, 1, 1, 3, 5, 3, 0, 0);
                    add(body, 4, 1, 1, 3, 5, 3, 0, 0);
                    break;
                case 21: // Arctiguana: icy crest and muzzle
                    add(head, -3, -10, -2, 6, 4, 4, 0, 0);
                    add(head, -2, 0, -7, 4, 4, 5, 0, 0);
                    add(body, -5, 1, 1, 3, 7, 3, 0, 0);
                    break;
                case 22: // Swampfire
                    add(head, -3, -10, -2, 6, 4, 4, 0, 0);
                    add(body, -6, 0, -3, 3, 8, 4, 0, 0);
                    add(body, 3, 0, -3, 3, 8, 4, 0, 0);
                    add(body, -2, 8, 1, 4, 6, 3, 0, 0);
                    break;
                case 23: // Echo Echo: speaker head and sound discs
                    add(head, -5, -8, -5, 10, 8, 2, 0, 0);
                    add(head, -6, -4, -1, 2, 4, 3, 0, 0);
                    add(head, 4, -4, -1, 2, 4, 3, 0, 0);
                    break;
                case 24: // Humungousaur: dinosaur brow, dorsal plates and tail
                    add(head, -4, -7, -5, 8, 5, 5, 0, 0);
                    for (int i = 0; i < 4; i++) add(body, -3, -1 + i * 3, 2, 6, 2, 3, 0, 0);
                    tail = add(body, -2, 8, 2, 4, 3, 9, 0, 0);
                    break;
                case 25: // Jetray: head crest and arm fins
                case 26: // Chromastone: crystal ridge
                    add(head, -2, -10, -2, 4, 5, 4, 0, 0);
                    add(body, -7, 0, 2, 4, 8, 2, 0, 0);
                    add(body, 3, 0, 2, 4, 8, 2, 0, 0);
                    break;
                case 27: // Brainstorm: domed brain shell and pincers
                    add(head, -5, -10, -4, 10, 5, 8, 0, 0);
                    add(rightArm, -2, 7, -3, 4, 4, 4, 0, 0);
                    add(leftArm, -2, 7, -3, 4, 4, 4, 0, 0);
                    break;
                case 28: // Spidermonkey: extra limbs and tail
                    add(body, -7, 2, -2, 3, 8, 3, 0, 0);
                    add(body, 4, 2, -2, 3, 8, 3, 0, 0);
                    tail = add(body, -1, 8, 2, 2, 2, 10, 0, 0);
                    break;
                case 29: // Big Chill: broad wings and crown
                    leftWing = add(body, -14, -1, 2, 12, 2, 9, 0, 0);
                    rightWing = add(body, 2, -1, 2, 12, 2, 9, 0, 0);
                    add(head, -2, -11, -2, 4, 5, 4, 0, 0);
                    break;
                case 30: // Goop: floating head and anti-gravity core
                    add(head, -3, -9, -4, 6, 6, 6, 0, 0);
                    add(body, -6, 5, -4, 12, 8, 7, 0, 0);
                    add(body, -2, 10, 3, 4, 4, 3, 0, 0);
                    break;
                case 31: // Alien X: horned cosmic head and star marks
                    add(head, -5, -10, -2, 3, 6, 3, 0, 0);
                    add(head, 2, -10, -2, 3, 6, 3, 0, 0);
                    addAccent(-3, -5, -5, 6, 2, 1, 0.75F, 0.75F, 0.82F);
                    break;
                case 33: // Nanomech
                    add(head, -3, -8, -4, 6, 5, 6, 0, 0);
                    add(body, -3, 0, -2, 6, 8, 4, 0, 0);
                    leftWing = add(body, -8, 2, 2, 6, 1, 5, 0, 0);
                    rightWing = add(body, 2, 2, 2, 6, 1, 5, 0, 0);
                    break;
                case 34: // Lodestar: magnetic helmet and floating plates
                    add(head, -5, -10, -3, 10, 5, 6, 0, 0);
                    add(body, -7, 2, -3, 4, 6, 4, 0, 0);
                    add(body, 3, 2, -3, 4, 6, 4, 0, 0);
                    break;
                case 35: // Rath: tiger brow, ears and claws
                    add(head, -5, -10, -2, 4, 4, 4, 0, 0);
                    add(head, 2, -10, -2, 4, 4, 4, 0, 0);
                    add(rightArm, -2, 8, -2, 4, 4, 4, 0, 0);
                    add(leftArm, -2, 8, -2, 4, 4, 4, 0, 0);
                    break;
                case 36: // Water Hazard: armor shell and water cannons
                    add(head, -4, -8, -5, 8, 5, 5, 0, 0);
                    add(rightArm, -2, 3, -3, 5, 6, 5, 0, 0);
                    add(leftArm, -3, 3, -3, 5, 6, 5, 0, 0);
                    break;
                case 37: // Terraspin: domed turtle shell and flippers
                    add(body, -7, 1, 1, 14, 8, 7, 0, 0);
                    add(head, -4, -7, -5, 8, 5, 5, 0, 0);
                    add(rightArm, -3, 5, -1, 6, 4, 5, 0, 0);
                    add(leftArm, -3, 5, -1, 6, 4, 5, 0, 0);
                    break;
                case 38: // NRG: containment armor and energy core
                    add(body, -6, -1, -3, 12, 13, 6, 0, 0);
                    add(head, -4, -9, -3, 8, 8, 6, 0, 0);
                    addAccent(-3, 3, -4, 6, 5, 1, 1.0F, 0.45F, 0.08F);
                    break;
                case 39: // Ampfibian: tentacles and electric jelly head
                    add(head, -4, -9, -3, 8, 6, 6, 0, 0);
                    add(body, -7, 5, 2, 2, 9, 2, 0, 0);
                    add(body, 5, 5, 2, 2, 9, 2, 0, 0);
                    break;
                case 40: // Armodrillo: drill forearms and heavy armor
                    add(rightArm, -2, 6, -2, 6, 5, 5, 0, 0);
                    add(leftArm, -4, 6, -2, 6, 5, 5, 0, 0);
                    add(body, -6, 0, -3, 12, 10, 6, 0, 0);
                    break;
                case 41: // Fasttrack: catlike ears and speed calves
                    add(head, -5, -10, -2, 4, 5, 4, 0, 0);
                    add(head, 2, -10, -2, 4, 5, 4, 0, 0);
                    add(rightLeg, -1, 8, -1, 4, 4, 5, 0, 0);
                    add(leftLeg, -2, 8, -1, 4, 4, 5, 0, 0);
                    break;
                case 42: // Clockwork: clock face and gear shoulders
                    add(head, -5, -9, -5, 10, 8, 2, 0, 0);
                    add(body, -6, 1, -3, 12, 9, 6, 0, 0);
                    addAccent(-3, -6, -6, 6, 5, 1, 0.75F, 0.67F, 0.25F);
                    break;
                case 43: // Chamalien: chameleon eyes and curled tail
                    add(head, -6, -5, -4, 4, 3, 3, 0, 0);
                    add(head, 2, -5, -4, 4, 3, 3, 0, 0);
                    tail = add(body, -1, 9, 2, 2, 2, 9, 0, 0);
                    break;
                case 44: // Eatle: horn and armored mandibles
                    add(head, -2, -12, -1, 4, 6, 4, 0, 0);
                    add(head, -4, 0, -6, 8, 4, 4, 0, 0);
                    add(body, -6, 1, -3, 12, 9, 6, 0, 0);
                    break;
                case 45: // Juryrigg: oversized ears and tool-like forearms
                    add(head, -7, -6, -2, 4, 5, 4, 0, 0);
                    add(head, 3, -6, -2, 4, 5, 4, 0, 0);
                    add(rightArm, -2, 6, -2, 5, 5, 5, 0, 0);
                    add(leftArm, -3, 6, -2, 5, 5, 5, 0, 0);
                    break;
                case 46: // Shocksquatch: fur mane and heavy fists
                    add(head, -5, -9, -4, 10, 7, 7, 0, 0);
                    add(body, -7, 0, -2, 14, 10, 5, 0, 0);
                    break;

                case 47: // Feedback: cable tendrils and plug-like fingers
                    add(head, -4, -9, -3, 8, 6, 6, 0, 0);
                    add(body, -7, 2, 2, 3, 10, 3, 0, 0);
                    add(body, 4, 2, 2, 3, 10, 3, 0, 0);
                    break;
                case 48: // Bloxx: modular block armor
                    add(body, -6, 0, -3, 12, 5, 6, 0, 0);
                    add(body, -5, 6, -3, 10, 6, 6, 0, 0);
                    add(rightArm, -2, 1, -2, 5, 8, 5, 0, 0);
                    add(leftArm, -3, 1, -2, 5, 8, 5, 0, 0);
                    break;
                case 49: // Gravattack: planetary core and orbiting bands
                    add(body, -7, 0, -4, 14, 12, 7, 0, 0);
                    add(head, -4, -9, -4, 8, 7, 6, 0, 0);
                    addAccent(-5, 2, -5, 10, 2, 1, 0.85F, 0.63F, 0.18F);
                    break;
                case 50: // Crashhopper: long spring legs and insect crest
                    add(head, -3, -10, -3, 6, 5, 5, 0, 0);
                    add(rightLeg, -1, 8, -1, 4, 7, 4, 0, 0);
                    add(leftLeg, -2, 8, -1, 4, 7, 4, 0, 0);
                    break;
                case 51: // Ball Weevil: round carapace and horn
                    add(body, -6, 0, -4, 12, 12, 8, 0, 0);
                    add(head, -2, -10, -4, 4, 5, 5, 0, 0);
                    break;
                case 52: // Walkatrout: fish head and side fins
                    add(head, -4, -8, -6, 8, 7, 6, 0, 0);
                    add(body, -7, 2, 1, 3, 6, 2, 0, 0);
                    add(body, 4, 2, 1, 3, 6, 2, 0, 0);
                    break;
                case 53: // Pesky Dust: small moth wings and antennae
                    leftWing = add(body, -10, 0, 2, 8, 2, 6, 0, 0);
                    rightWing = add(body, 2, 0, 2, 8, 2, 6, 0, 0);
                    antenna = add(head, -3, -11, 0, 2, 4, 2, 0, 0);
                    break;
                case 54: // Mole-Stache: nose, whiskers and long mustache
                    add(head, -4, 0, -7, 8, 3, 5, 0, 0);
                    add(head, -8, 1, -5, 4, 2, 2, 0, 0);
                    add(head, 4, 1, -5, 4, 2, 2, 0, 0);
                    break;
                case 55: // The Worst: thick torso and rounded armor
                    add(body, -7, -1, -3, 14, 14, 6, 0, 0);
                    add(head, -4, -8, -4, 8, 7, 6, 0, 0);
                    break;
                case 56: // Kickin Hawk: beak and talons
                    add(head, -3, -9, -4, 6, 6, 5, 0, 0);
                    add(head, -2, -2, -8, 4, 3, 4, 0, 0);
                    add(rightLeg, -1, 8, -2, 4, 5, 5, 0, 0);
                    add(leftLeg, -2, 8, -2, 4, 5, 5, 0, 0);
                    break;
                case 57: // Astrodactyl: flight wings and long crest
                    leftWing = add(body, -14, -1, 2, 12, 2, 9, 0, 0);
                    rightWing = add(body, 2, -1, 2, 12, 2, 9, 0, 0);
                    add(head, -2, -11, -2, 4, 7, 4, 0, 0);
                    break;
                case 58: // Bullfrag: frog eyes and powerful legs
                    add(head, -5, -10, -3, 4, 5, 4, 0, 0);
                    add(head, 2, -10, -3, 4, 5, 4, 0, 0);
                    add(rightLeg, -1, 8, -1, 4, 5, 5, 0, 0);
                    add(leftLeg, -2, 8, -1, 4, 5, 5, 0, 0);
                    break;
                case 59: // Atomix: reactor crown and chest core
                    add(head, -3, -11, -2, 6, 5, 5, 0, 0);
                    add(body, -7, 0, -3, 14, 12, 6, 0, 0);
                    addAccent(-3, 3, -4, 6, 6, 1, 0.25F, 0.90F, 0.46F);
                    break;
                case 60: // Gutrot: gas canisters and respirator
                    add(head, -4, -8, -5, 8, 6, 6, 0, 0);
                    add(body, -7, 1, -3, 4, 8, 5, 0, 0);
                    add(body, 3, 1, -3, 4, 8, 5, 0, 0);
                    break;
                case 61: // Toepick: sealed mask and heavy shoulders
                    add(head, -5, -9, -5, 10, 8, 3, 0, 0);
                    add(body, -7, 0, -3, 4, 8, 5, 0, 0);
                    add(body, 3, 0, -3, 4, 8, 5, 0, 0);
                    break;
                case 62: // Whampire: bat wings, ears and fangs
                    leftWing = add(body, -12, 0, 2, 10, 2, 8, 0, 0);
                    rightWing = add(body, 2, 0, 2, 10, 2, 8, 0, 0);
                    add(head, -5, -11, -2, 3, 5, 3, 0, 0);
                    add(head, 2, -11, -2, 3, 5, 3, 0, 0);
                    break;

                case 63: // Ultimate Swampfire
                    add(head, -4, -11, -2, 8, 5, 4, 0, 0);
                    add(body, -6, 0, -3, 4, 9, 5, 0, 0);
                    add(body, 2, 0, -3, 4, 9, 5, 0, 0);
                    break;
                case 64: // Ultimate Echo Echo: enhanced speaker discs
                    add(head, -6, -9, -5, 12, 8, 2, 0, 0);
                    add(body, -6, 0, -3, 12, 10, 6, 0, 0);
                    break;
                case 65: // Ultimate Humungousaur: heavy dinosaur plates
                    add(head, -5, -9, -5, 10, 6, 6, 0, 0);
                    for (int i = 0; i < 5; i++) add(body, -4, -2 + i * 3, 2, 8, 2, 3, 0, 0);
                    break;
                case 66: // Ultimate Spidermonkey
                    add(body, -7, 2, -2, 3, 9, 3, 0, 0);
                    add(body, 4, 2, -2, 3, 9, 3, 0, 0);
                    tail = add(body, -1, 9, 2, 2, 2, 10, 0, 0);
                    break;
                case 67: // Ultimate Big Chill
                    leftWing = add(body, -15, -1, 2, 13, 2, 10, 0, 0);
                    rightWing = add(body, 2, -1, 2, 13, 2, 10, 0, 0);
                    add(head, -3, -11, -2, 6, 5, 4, 0, 0);
                    break;
                case 68: // Ultimate Wildmutt
                    add(head, -4, 0, -8, 8, 5, 6, 0, 0);
                    add(head, -6, -5, -3, 3, 4, 4, 0, 0);
                    add(head, 3, -5, -3, 3, 4, 4, 0, 0);
                    break;
                case 69: // Ultimate Cannonbolt
                    add(body, -7, -1, -4, 14, 14, 8, 0, 0);
                    add(head, -4, -9, -5, 8, 5, 7, 0, 0);
                    break;
                case 70: // Ultimate Way Big
                    add(head, -6, -12, -3, 12, 6, 7, 0, 0);
                    add(body, -9, -2, -3, 18, 15, 7, 0, 0);
                    break;
                case 71: // Ultimate Arctiguana
                    add(head, -4, -11, -3, 8, 6, 5, 0, 0);
                    add(body, -6, 1, -3, 12, 8, 6, 0, 0);
                    break;
                case 72: // Ultimate Rath
                    add(head, -6, -10, -3, 4, 5, 4, 0, 0);
                    add(head, 3, -10, -3, 4, 5, 4, 0, 0);
                    add(rightArm, -2, 7, -2, 5, 5, 5, 0, 0);
                    add(leftArm, -3, 7, -2, 5, 5, 5, 0, 0);
                    break;
                case 73: // Ultimate Gravattack
                    add(body, -8, -1, -4, 16, 14, 8, 0, 0);
                    add(head, -5, -10, -4, 10, 7, 6, 0, 0);
                    break;

                case 74: // Reboot Overflow: water tanks and forearm blasters
                    add(body, -6, 0, -3, 12, 10, 6, 0, 0);
                    add(rightArm, -2, 4, -3, 5, 7, 5, 0, 0);
                    add(leftArm, -3, 4, -3, 5, 7, 5, 0, 0);
                    break;
                case 75: // Reboot Slapback: duplicate-stack body plates
                    add(body, -6, 0, -3, 12, 5, 6, 0, 0);
                    add(body, -5, 5, -3, 10, 5, 6, 0, 0);
                    add(body, -4, 10, -3, 8, 4, 6, 0, 0);
                    break;
                case 76: // Reboot Shock Rock: energy armor and crystal spikes
                    add(head, -4, -11, -3, 8, 5, 5, 0, 0);
                    add(body, -7, 0, -3, 3, 9, 5, 0, 0);
                    add(body, 4, 0, -3, 3, 9, 5, 0, 0);
                    break;
                case 77: // Reboot Gax: cephalopod head and tentacle arms
                    add(head, -5, -10, -4, 10, 7, 7, 0, 0);
                    add(body, -7, 4, 2, 3, 9, 3, 0, 0);
                    add(body, 4, 4, 2, 3, 9, 3, 0, 0);
                    break;
            }
            // Classic-series pixel-block detailing: separate color plates and recognizable silhouettes.
            switch (form) {
                case 0: // Heatblast — black volcanic body, glowing yellow magma and flame crown
                    add(head, -3, -13, -1, 2, 5, 3, 0, 0);
                    add(head, 1, -12, -1, 2, 4, 3, 0, 0);
                    addAccent(-3, -7, -3.5F, 6, 2, 1, 1.0F, 0.78F, 0.12F);
                    addAccent(-3, 2, -3.2F, 2, 7, 1, 1.0F, 0.72F, 0.08F);
                    addAccent(1, 5, -3.2F, 2, 5, 1, 1.0F, 0.42F, 0.04F);
                    addAccent(-4, 8, -2.5F, 3, 2, 1, 1.0F, 0.76F, 0.10F);
                    break;
                case 1: // Four Arms — white chest panel, black center stripe, four distinct arms
                    addAccent(-5, 1, -3.25F, 10, 8, 1, 0.90F, 0.88F, 0.80F);
                    addAccent(-1, 1, -3.45F, 2, 10, 1, 0.035F, 0.035F, 0.035F);
                    addAccent(-6, 10, -3.2F, 12, 2, 1, 0.025F, 0.025F, 0.025F);
                    addAccent(-8, 4, -1.5F, 3, 3, 2, 0.06F, 0.06F, 0.06F);
                    addAccent(5, 4, -1.5F, 3, 3, 2, 0.06F, 0.06F, 0.06F);
                    break;
                case 2: // Diamondhead — angular shoulder crystals, chest crystal and cyan facets
                    add(head, -6, -4, 1, 3, 6, 3, 0, 0);
                    add(head, 3, -4, 1, 3, 6, 3, 0, 0);
                    add(body, -8, 1, 0, 3, 7, 3, 0, 0);
                    add(body, 5, 1, 0, 3, 7, 3, 0, 0);
                    addAccent(-2, 2, -3.35F, 4, 5, 1, 0.15F, 0.96F, 0.88F);
                    addAccent(-4, -5, -3.2F, 2, 2, 1, 0.05F, 0.18F, 0.20F);
                    addAccent(2, -5, -3.2F, 2, 2, 1, 0.05F, 0.18F, 0.20F);
                    break;
                case 3: // XLR8 — black aerodynamic visor, cyan chest lines and runner calves
                    add(head, -4, -5, -3.6F, 8, 3, 1, 0, 0);
                    addAccent(-3, -5, -3.9F, 6, 2, 1, 0.015F, 0.025F, 0.04F);
                    addAccent(-3, 2, -2.3F, 2, 8, 1, 0.10F, 0.85F, 0.95F);
                    addAccent(1, 2, -2.3F, 2, 8, 1, 0.10F, 0.85F, 0.95F);
                    add(rightLeg, -1, 8, -3, 4, 3, 2, 0, 0);
                    add(leftLeg, -2, 8, -3, 4, 3, 2, 0, 0);
                    break;
                case 4: // Wildmutt — eyeless muzzle, mane ridges, heavy paws and claws
                    for (int i = 0; i < 4; i++) add(head, -5 + i * 3, -8, 2, 2, 4, 3, 0, 0);
                    addAccent(-3, 1, -3.4F, 6, 2, 1, 0.16F, 0.08F, 0.025F);
                    addAccent(-5, 7, -2.8F, 2, 3, 1, 0.10F, 0.06F, 0.025F);
                    addAccent(3, 7, -2.8F, 2, 3, 1, 0.10F, 0.06F, 0.025F);
                    add(rightArm, -1, 8, -2, 5, 3, 5, 0, 0);
                    add(leftArm, -4, 8, -2, 5, 3, 5, 0, 0);
                    break;
                case 5: // Grey Matter — Galvan head, large luminous eyes, tiny limbs
                    addAccent(-3, -5, -4.2F, 2, 2, 1, 0.88F, 0.96F, 0.42F);
                    addAccent(1, -5, -4.2F, 2, 2, 1, 0.88F, 0.96F, 0.42F);
                    addAccent(-2, 2, -2.6F, 4, 3, 1, 0.32F, 0.50F, 0.22F);
                    add(rightLeg, -1, 5, -2, 3, 3, 3, 0, 0);
                    add(leftLeg, -2, 5, -2, 3, 3, 3, 0, 0);
                    break;
                case 6: // Stinkfly — four insect wings, compound eyes, segmented abdomen
                    add(head, -5, -5, -4, 3, 4, 3, 0, 0);
                    add(head, 2, -5, -4, 3, 4, 3, 0, 0);
                    add(body, -2, 8, 1, 4, 5, 5, 0, 0);
                    addAccent(-2, -5, -4.2F, 4, 3, 1, 0.84F, 0.90F, 0.30F);
                    addAccent(-2, 5, -2.8F, 4, 1, 1, 0.18F, 0.30F, 0.05F);
                    addAccent(-12, 1, 1, 8, 1, 1, 0.78F, 0.90F, 0.38F);
                    addAccent(4, 1, 1, 8, 1, 1, 0.78F, 0.90F, 0.38F);
                    break;
                case 7: // Ripjaws — shark jaw, gill slits, dorsal fin and webbed hands
                    add(head, -2, -12, 0, 4, 4, 3, 0, 0);
                    addAccent(-3, 1, -4.2F, 6, 3, 1, 0.12F, 0.18F, 0.13F);
                    addAccent(-2, 2, -4.5F, 4, 1, 1, 0.92F, 0.90F, 0.74F);
                    addAccent(-7, 3, -1.0F, 2, 5, 1, 0.48F, 0.18F, 0.16F);
                    addAccent(5, 3, -1.0F, 2, 5, 1, 0.48F, 0.18F, 0.16F);
                    add(body, -1, 10, 2, 2, 4, 5, 0, 0);
                    break;
                case 8: // Upgrade — black techno-organic body with neon green circuit paths
                    addAccent(-5, 1, -3.4F, 2, 9, 1, 0.12F, 0.95F, 0.16F);
                    addAccent(3, 1, -3.4F, 2, 9, 1, 0.12F, 0.95F, 0.16F);
                    addAccent(-3, 7, -3.45F, 6, 2, 1, 0.10F, 0.90F, 0.12F);
                    addAccent(-3, -5, -3.5F, 6, 2, 1, 0.12F, 0.96F, 0.18F);
                    addAccent(-5, 3, -2.0F, 2, 5, 1, 0.12F, 0.92F, 0.14F);
                    addAccent(3, 3, -2.0F, 2, 5, 1, 0.12F, 0.92F, 0.14F);
                    break;
                case 9: // Ghostfreak — pale ectoplasmic body, black chest stripe and single eye
                    addAccent(-4, 0, -3.25F, 8, 10, 1, 0.90F, 0.91F, 0.89F);
                    addAccent(-1, 0, -3.5F, 2, 10, 1, 0.035F, 0.045F, 0.06F);
                    addAccent(-2, -5, -4.0F, 4, 2, 1, 0.08F, 0.72F, 0.66F);
                    add(head, -4, -7, 1, 2, 6, 2, 0, 0);
                    add(head, 2, -7, 1, 2, 6, 2, 0, 0);
                    add(body, -6, 10, 2, 2, 8, 2, 0, 0);
                    add(body, 4, 10, 2, 2, 8, 2, 0, 0);
                    break;
            }
            // Contrast marks: the insignia is a separate color layer, not a flat skin tint.
            if (dark != 0) addAccent(-1, 10, -2.4F, 2, 2, 1,
                    ((dark >> 16) & 255) / 255.0F,
                    ((dark >> 8) & 255) / 255.0F,
                    (dark & 255) / 255.0F);
        }

        private float getSizeScale(int form) {
            if (form == 5 || form == 33 || form == 75) return 0.72F;
            if (form == 18 || form == 70) return 1.45F;
            if (form == 24 || form == 64 || form == 49 || form == 73) return 1.18F;
            if (form == 31 || form == 59 || form == 67) return 1.10F;
            return 1.0F;
        }

        /**
         * Replace the vanilla Steve cuboids with species-specific body proportions.
         * The normal BipedModel animation still drives these custom parts.
         */
        private void buildBase(int form) {
            float hw = 8, hh = 8, hd = 8;
            float bw = 8, bh = 12, bd = 4;
            float aw = 4, ah = 12, ad = 4;
            float lw = 4, lh = 12, ld = 4;
            switch (form) {
                case 1: bw = 12; bd = 6; aw = 5; ah = 12; lw = 5; break;
                case 2: hw = 7; hh = 9; hd = 7; bw = 8; bh = 13; bd = 4; break;
                case 3: hw = 7; hh = 8; hd = 6; bw = 6; bh = 13; bd = 3; aw = 3; ah = 11; lw = 3; lh = 14; break;
                case 4: hw = 9; hh = 7; hd = 8; bw = 10; bh = 10; bd = 5; aw = 5; ah = 10; lw = 5; lh = 10; break;
                case 5: hw = 9; hh = 9; hd = 8; bw = 5; bh = 8; bd = 4; aw = 2; ah = 6; lw = 3; lh = 7; break;
                case 6: hw = 7; hh = 7; hd = 7; bw = 6; bh = 13; bd = 4; aw = 3; ah = 10; lw = 3; lh = 10; break;
                case 7: hw = 9; hh = 7; hd = 8; bw = 8; bh = 12; bd = 5; aw = 5; break;
                case 8: hw = 7; hh = 8; hd = 6; bw = 8; bh = 13; bd = 4; aw = 5; break;
                case 9: hw = 7; hh = 9; hd = 6; bw = 6; bh = 13; bd = 3; aw = 3; lw = 3; break;
                case 10: bw = 10; bh = 11; bd = 7; hw = 8; hh = 7; hd = 7; aw = 4; ah = 10; lw = 5; break;
                case 11: bw = 7; bh = 13; bd = 4; hw = 7; hh = 8; hd = 7; aw = 3; ah = 12; break;
                case 12: hw = 9; hh = 7; hd = 8; bw = 9; bh = 11; bd = 5; aw = 5; ah = 11; break;
                case 13: hw = 8; hh = 9; hd = 6; bw = 7; bh = 13; bd = 3; aw = 3; lw = 3; break;
                case 14: bw = 10; bh = 13; bd = 6; aw = 6; ah = 12; lw = 5; break;
                case 15: hw = 9; hh = 8; hd = 8; bw = 9; bh = 11; bd = 6; aw = 4; ah = 10; break;
                case 16: hw = 7; hh = 8; hd = 7; bw = 7; bh = 11; bd = 4; break;
                case 17: hw = 9; hh = 8; hd = 8; bw = 9; bh = 13; bd = 5; break;
                case 18: hw = 10; hh = 10; hd = 8; bw = 13; bh = 15; bd = 7; aw = 6; ah = 14; lw = 6; lh = 14; break;
                case 19: hw = 10; hh = 7; hd = 8; bw = 10; bh = 11; bd = 6; aw = 5; break;
                case 20: hw = 7; hh = 7; hd = 7; bw = 7; bh = 10; bd = 4; aw = 3; ah = 9; lw = 3; lh = 9; break;
                case 21: hw = 8; hh = 7; hd = 8; bw = 8; bh = 12; bd = 5; break;
                case 22: bw = 9; bh = 13; bd = 5; hw = 8; hh = 8; hd = 7; aw = 4; break;
                case 23: hw = 8; hh = 8; hd = 8; bw = 7; bh = 12; bd = 4; break;
                case 24: hw = 9; hh = 8; hd = 8; bw = 11; bh = 14; bd = 6; aw = 6; ah = 13; lw = 6; lh = 14; break;
                case 25: hw = 8; hh = 8; hd = 7; bw = 7; bh = 12; bd = 4; aw = 4; lw = 3; lh = 13; break;
                case 26: hw = 8; hh = 8; hd = 7; bw = 8; bh = 13; bd = 5; break;
                case 27: hw = 10; hh = 8; hd = 9; bw = 8; bh = 12; bd = 5; aw = 3; break;
                case 28: hw = 8; hh = 8; hd = 7; bw = 7; bh = 12; bd = 4; aw = 3; ah = 10; break;
                case 29: hw = 7; hh = 9; hd = 7; bw = 6; bh = 13; bd = 4; aw = 3; ah = 12; break;
                case 30: hw = 7; hh = 7; hd = 7; bw = 8; bh = 10; bd = 6; aw = 4; break;
                case 31: hw = 8; hh = 9; hd = 7; bw = 9; bh = 13; bd = 5; aw = 4; ah = 13; break;
                case 32: hw = 9; hh = 8; hd = 8; bw = 9; bh = 11; bd = 6; break;
                case 33: hw = 6; hh = 6; hd = 6; bw = 5; bh = 8; bd = 3; aw = 2; ah = 6; lw = 2; lh = 7; break;
                case 34: hw = 8; hh = 8; hd = 8; bw = 9; bh = 12; bd = 5; aw = 5; break;
                case 35: hw = 8; hh = 8; hd = 7; bw = 9; bh = 13; bd = 5; aw = 5; ah = 12; lw = 5; break;
                case 36: bw = 10; bh = 12; bd = 6; aw = 5; ah = 12; break;
                case 37: bw = 11; bh = 11; bd = 7; hw = 8; hh = 7; hd = 7; aw = 5; ah = 10; break;
                case 38: hw = 8; hh = 8; hd = 7; bw = 10; bh = 13; bd = 6; aw = 5; break;
                case 39: hw = 8; hh = 8; hd = 8; bw = 7; bh = 12; bd = 4; aw = 3; break;
                case 40: bw = 11; bh = 13; bd = 7; aw = 6; ah = 12; lw = 5; break;
                case 41: hw = 8; hh = 8; hd = 7; bw = 7; bh = 13; bd = 4; aw = 4; lw = 4; lh = 14; break;
                case 42: hw = 9; hh = 9; hd = 8; bw = 9; bh = 13; bd = 5; aw = 4; break;
                case 43: hw = 8; hh = 7; hd = 8; bw = 7; bh = 12; bd = 4; break;
                case 44: hw = 9; hh = 8; hd = 8; bw = 10; bh = 12; bd = 6; aw = 5; break;
                case 45: hw = 8; hh = 8; hd = 7; bw = 7; bh = 10; bd = 4; aw = 4; ah = 9; lw = 3; lh = 9; break;
                case 46: hw = 9; hh = 9; hd = 8; bw = 11; bh = 13; bd = 6; aw = 6; break;
                case 47: hw = 8; hh = 8; hd = 8; bw = 8; bh = 13; bd = 5; aw = 4; break;
                case 48: bw = 10; bh = 12; bd = 6; aw = 5; break;
                case 49: hw = 9; hh = 9; hd = 8; bw = 12; bh = 14; bd = 7; aw = 5; break;
                case 50: hw = 8; hh = 7; hd = 7; bw = 7; bh = 11; bd = 4; lw = 4; lh = 15; break;
                case 51: hw = 7; hh = 7; hd = 7; bw = 11; bh = 11; bd = 8; aw = 5; break;
                case 52: hw = 9; hh = 7; hd = 8; bw = 8; bh = 12; bd = 5; aw = 4; break;
                case 53: hw = 7; hh = 7; hd = 7; bw = 6; bh = 10; bd = 4; aw = 3; lw = 3; break;
                case 54: hw = 9; hh = 8; hd = 8; bw = 8; bh = 11; bd = 5; break;
                case 55: bw = 11; bh = 14; bd = 7; hw = 8; hh = 8; hd = 8; aw = 5; break;
                case 56: hw = 8; hh = 8; hd = 7; bw = 8; bh = 12; bd = 4; lw = 4; lh = 13; break;
                case 57: hw = 8; hh = 8; hd = 7; bw = 7; bh = 12; bd = 4; aw = 4; break;
                case 58: hw = 8; hh = 7; hd = 8; bw = 9; bh = 12; bd = 5; lw = 5; lh = 13; break;
                case 59: hw = 8; hh = 8; hd = 7; bw = 12; bh = 14; bd = 7; aw = 5; break;
                case 60: hw = 8; hh = 8; hd = 8; bw = 9; bh = 13; bd = 6; break;
                case 61: hw = 9; hh = 9; hd = 8; bw = 10; bh = 13; bd = 6; break;
                case 62: hw = 8; hh = 8; hd = 8; bw = 7; bh = 13; bd = 4; aw = 4; break;
                case 63: bw = 10; bh = 14; bd = 6; hw = 9; hh = 9; hd = 8; aw = 5; break;
                case 64: hw = 9; hh = 9; hd = 8; bw = 10; bh = 12; bd = 5; break;
                case 65: hw = 10; hh = 9; hd = 9; bw = 13; bh = 15; bd = 7; aw = 6; ah = 14; lw = 6; lh = 14; break;
                case 66: hw = 8; hh = 8; hd = 8; bw = 8; bh = 12; bd = 5; aw = 4; break;
                case 67: bw = 7; bh = 13; bd = 4; aw = 3; break;
                case 68: hw = 9; hh = 7; hd = 9; bw = 10; bh = 11; bd = 6; aw = 5; break;
                case 69: bw = 12; bh = 12; bd = 8; hw = 8; hh = 7; hd = 8; aw = 5; break;
                case 70: hw = 11; hh = 10; hd = 9; bw = 14; bh = 16; bd = 8; aw = 7; ah = 15; lw = 7; lh = 15; break;
                case 71: hw = 8; hh = 8; hd = 8; bw = 9; bh = 13; bd = 6; break;
                case 72: hw = 9; hh = 8; hd = 8; bw = 10; bh = 13; bd = 6; aw = 5; break;
                case 73: bw = 13; bh = 14; bd = 8; hw = 10; hh = 9; hd = 9; aw = 6; break;
                case 74: bw = 9; bh = 12; bd = 6; aw = 5; break;
                case 75: bw = 8; bh = 13; bd = 5; aw = 4; ah = 11; break;
                case 76: bw = 10; bh = 13; bd = 6; hw = 9; hh = 8; hd = 8; aw = 5; break;
                case 77: hw = 10; hh = 9; hd = 9; bw = 8; bh = 12; bd = 5; aw = 4; break;
            }

            head = new ModelRenderer(this, 0, 0);
            head.setPos(0, 0, 0);
            head.addBox(-hw / 2.0F, -hh, -hd / 2.0F, hw, hh, hd);
            hat = new ModelRenderer(this, 0, 0);
            hat.setPos(0, 0, 0);
            hat.visible = false;

            body = new ModelRenderer(this, 16, 16);
            body.setPos(0, 0, 0);
            body.addBox(-bw / 2.0F, 0, -bd / 2.0F, bw, bh, bd);

            rightArm = new ModelRenderer(this, 40, 16);
            rightArm.setPos(-bw / 2.0F - aw / 2.0F + 0.5F, 2, 0);
            rightArm.addBox(-aw / 2.0F, -2, -ad / 2.0F, aw, ah, ad);

            leftArm = new ModelRenderer(this, 32, 48);
            leftArm.setPos(bw / 2.0F + aw / 2.0F - 0.5F, 2, 0);
            leftArm.addBox(-aw / 2.0F, -2, -ad / 2.0F, aw, ah, ad);

            rightLeg = new ModelRenderer(this, 0, 16);
            rightLeg.setPos(-bw * 0.25F, bh, 0);
            rightLeg.addBox(-lw / 2.0F, 0, -ld / 2.0F, lw, lh, ld);

            leftLeg = new ModelRenderer(this, 16, 48);
            leftLeg.setPos(bw * 0.25F, bh, 0);
            leftLeg.addBox(-lw / 2.0F, 0, -ld / 2.0F, lw, lh, ld);
        }

        private ModelRenderer add(ModelRenderer parent, float x, float y, float z,
                                  int width, int height, int depth, int u, int v) {
            ModelRenderer part = new ModelRenderer(this, u, v);
            part.setPos(x, y, z);
            part.addBox(0, 0, 0, width, height, depth);
            parent.addChild(part);
            return part;
        }

        private void addBadge() {
            addAccent(-3, 3, -2.6F, 6, 6, 1, 0.015F, 0.015F, 0.015F);
            addAccent(-2, 4, -3.0F, 4, 4, 1, 0.20F, 0.92F, 0.10F);
        }

        private void addAccent(float x, float y, float z, int w, int h, int d,
                               float r, float g, float b) {
            ModelRenderer part = new ModelRenderer(this, 0, 0);
            part.setPos(x, y, z);
            part.addBox(0, 0, 0, w, h, d);
            accents.add(new Accent(part, r, g, b));
        }

        void renderAccents(MatrixStack stack, IRenderTypeBuffer buffers, int light) {
            com.mojang.blaze3d.vertex.IVertexBuilder builder = buffers.getBuffer(RenderType.entityCutoutNoCull(WHITE));
            for (Accent accent : accents) {
                accent.part.render(stack, builder, light, OverlayTexture.NO_OVERLAY,
                        accent.r, accent.g, accent.b, 1.0F);
            }
        }

        @Override
        public void setupAnim(PlayerEntity entity, float limbSwing, float limbAmount,
                              float ageInTicks, float netHeadYaw, float headPitch) {
            super.setupAnim(entity, limbSwing, limbAmount, ageInTicks, netHeadYaw, headPitch);
            float flap = (float)Math.sin(ageInTicks * 0.55F) * 0.42F;
            if (leftWing != null) leftWing.zRot = flap;
            if (rightWing != null) rightWing.zRot = -flap;
            if (tail != null) tail.yRot = (float)Math.sin(ageInTicks * 0.18F) * 0.22F;
            if (antenna != null) antenna.zRot = (float)Math.sin(ageInTicks * 0.34F) * 0.12F;
        }
    }
}
