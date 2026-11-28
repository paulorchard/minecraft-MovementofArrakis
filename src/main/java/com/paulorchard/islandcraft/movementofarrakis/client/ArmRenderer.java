package com.paulorchard.islandcraft.movementofarrakis.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.paulorchard.islandcraft.movementofarrakis.MovementOfArrakis;
import com.paulorchard.islandcraft.movementofarrakis.core.ArmPlacement;
import com.paulorchard.islandcraft.movementofarrakis.core.ArmSetting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayers;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.entity.layers.EquipmentLayerRenderer;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.client.resources.model.EquipmentClientInfo;
import net.minecraft.core.component.DataComponents;
import net.minecraft.util.Unit;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.PlayerModelPart;
import net.minecraft.world.entity.player.PlayerModelType;
import net.minecraft.world.entity.player.PlayerSkin;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.equipment.Equippable;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.SubmitCustomGeometryEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import org.joml.Matrix3f;
import org.joml.Quaternionf;
import org.jspecify.annotations.Nullable;

/**
 * Draws the local player's two arms as ordinary world geometry, so they stay on the ledge and blocks
 * hide them as usual. Uses its own copies of the model parts, so nothing else can pose them.
 */
@EventBusSubscriber(modid = MovementOfArrakis.MOD_ID, value = Dist.CLIENT)
public final class ArmRenderer {
    /** The player model is drawn at this scale. */
    private static final float PLAYER_SCALE = 0.9375F;
    private static final float ARM_PIXELS = 12.0F;
    /** An arm box runs from 2 pixels above its pivot to 10 below. */
    private static final float HAND_END = 10.0F;

    /** Index 0 right, 1 left. */
    private static ModelPart @Nullable [] wide;
    private static ModelPart[] slim;
    private static ModelPart[] armour;
    private static EquipmentLayerRenderer equipment;
    private static boolean logged;

    private ArmRenderer() {}

    /** Called on startup and again on every resource reload. */
    static void bake(EntityRenderersEvent.AddLayers event) {
        var context = event.getContext();
        wide = arms(context.bakeLayer(ModelLayers.PLAYER));
        slim = arms(context.bakeLayer(ModelLayers.PLAYER_SLIM));
        armour = arms(context.bakeLayer(ModelLayers.PLAYER_ARMOR.chest()));
        equipment = context.getEquipmentRenderer();
    }

    private static ModelPart[] arms(ModelPart root) {
        return new ModelPart[] {root.getChild("right_arm"), root.getChild("left_arm")};
    }

    @SubscribeEvent
    static void submit(SubmitCustomGeometryEvent event) {
        ArmPlacement[] placements = FirstPersonView.arms();
        Minecraft mc = Minecraft.getInstance();
        LocalPlayer player = mc.player;
        // As vanilla's hands: not with the HUD hidden (F1).
        if (placements == null || player == null || wide == null || mc.options.hideGui) return;

        PlayerSkin skin = player.getSkin();
        boolean isSlim = skin.model() == PlayerModelType.SLIM;
        ModelPart[] parts = isSlim ? slim : wide;
        Vec3 camera = event.getLevelRenderState().cameraRenderState.pos;
        float partial = mc.gameRenderer.getMainCamera().getCameraEntityPartialTicks(mc.getDeltaTracker());
        int light = mc.getEntityRenderDispatcher().getPackedLightCoords(player, partial);
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);

        for (int i = 0; i < 2; i++) {
            ModelPart arm = parts[i];
            // Where the middle of this arm's hand end is, in model pixels from the part's origin.
            float centre = (isSlim ? 0.5F : 1.0F) * (i == 0 ? -1 : 1);
            PoseStack pose = event.getPoseStack();
            pose.pushPose();
            place(pose, placements[i], camera, arm.x + centre, arm.y + HAND_END, arm.z);
            if (!player.isInvisible()) {
                arm.getChild(i == 0 ? "right_sleeve" : "left_sleeve").visible = player.isModelPartShown(
                        i == 0 ? PlayerModelPart.RIGHT_SLEEVE : PlayerModelPart.LEFT_SLEEVE);
                event.getSubmitNodeCollector().submitModelPart(arm, pose,
                        RenderTypes.entityTranslucent(skin.body().texturePath()), light, OverlayTexture.NO_OVERLAY, null);
            }
            submitArmour(chest, armour[i], pose, event.getSubmitNodeCollector(), light);
            pose.popPose();
        }
        if (!logged) {
            logged = true;
            MovementOfArrakis.LOGGER.info("First-person arms drawn ({} skin)", isSlim ? "slim" : "wide");
        }
    }

    private static void place(PoseStack pose, ArmPlacement p, Vec3 camera, float handX, float handY, float handZ) {
        pose.translate(p.hand()[0] - camera.x, p.hand()[1] - camera.y, p.hand()[2] - camera.z);
        double[] x = p.axisX(), y = p.axisY(), z = p.axisZ();
        Matrix3f basis = new Matrix3f(
                (float) x[0], (float) x[1], (float) x[2],
                (float) y[0], (float) y[1], (float) y[2],
                (float) z[0], (float) z[1], (float) z[2]);
        pose.mulPose(new Quaternionf().setFromNormalized(basis));
        float thick = PLAYER_SCALE * (float) ClientConfig.arm(ArmSetting.thick);
        float length = (float) ClientConfig.arm(ArmSetting.armLen) / (ARM_PIXELS / 16.0F);
        pose.scale(thick, length, thick);
        pose.translate(-handX / 16.0F, -handY / 16.0F, -handZ / 16.0F);
    }

    /** The chest piece's arm, with its layers, dye, glint and trim, as vanilla's armour layer draws it. */
    private static void submitArmour(ItemStack chest, ModelPart arm, PoseStack pose, SubmitNodeCollector output, int light) {
        Equippable equippable = chest.get(DataComponents.EQUIPPABLE);
        if (equippable == null || equippable.slot() != EquipmentSlot.CHEST || equippable.assetId().isEmpty()) return;
        Model.Simple model = new Model.Simple(arm, RenderTypes::armorCutoutNoCull);
        EquipmentClientInfo.LayerType layer = EquipmentClientInfo.LayerType.HUMANOID;
        // Armour that brings its own model would be drawn whole, so it is left off.
        if (IClientItemExtensions.of(chest).getHumanoidArmorModel(chest, layer, model) != model) return;
        equipment.renderLayers(layer, equippable.assetId().get(), model, Unit.INSTANCE, chest, pose, output, light, 0);
    }
}
