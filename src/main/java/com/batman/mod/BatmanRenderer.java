package com.batman.mod;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class BatmanRenderer extends MobEntityRenderer<BatmanEntity, BatmanModel> {
    private static final Identifier TEXTURE = Identifier.of(BatmanMod.MOD_ID, "textures/entity/batman_texture.png");

    public BatmanRenderer(EntityRendererFactory.Context ctx) {
        super(ctx, new BatmanModel(BatmanModel.getTexturedModelData().createModel()), 0.5f);
    }

    @Override
    public Identifier getTexture(BatmanEntity entity) {
        return TEXTURE;
    }
}
