package com.batman.mod;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class PoliceRenderer extends MobEntityRenderer<PoliceEntity, PoliceModel> {
    private static final Identifier TEXTURE = Identifier.of(BatmanMod.MOD_ID, "textures/entity/police.png");

    public PoliceRenderer(EntityRendererFactory.Context context) {
        super(context, new PoliceModel(context.getPart(BatmanModClient.POLICE_LAYER)), 0.5f);
    }

    @Override
    public Identifier getTexture(PoliceEntity entity) {
        return TEXTURE;
    }
}
