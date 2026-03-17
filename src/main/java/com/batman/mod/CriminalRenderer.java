package com.batman.mod;

import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.MobEntityRenderer;
import net.minecraft.util.Identifier;

public class CriminalRenderer extends MobEntityRenderer<CriminalEntity, CriminalModel> {
    private static final Identifier TEXTURE = Identifier.of(BatmanMod.MOD_ID, "textures/entity/criminal.png");

    public CriminalRenderer(EntityRendererFactory.Context context) {
        super(context, new CriminalModel(context.getPart(BatmanModClient.CRIMINAL_LAYER)), 0.5f);
    }

    @Override
    public Identifier getTexture(CriminalEntity entity) {
        return TEXTURE;
    }
}
