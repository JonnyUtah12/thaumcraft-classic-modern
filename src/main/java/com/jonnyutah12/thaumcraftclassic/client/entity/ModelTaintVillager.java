package com.jonnyutah12.thaumcraftclassic.client.entity;

import com.jonnyutah12.thaumcraftclassic.entities.monster.EntityTaintVillager;
import net.minecraft.client.model.VillagerModel;
import net.minecraft.client.model.geom.ModelPart;

/**
 * The tainted villager's model — the platform's {@link VillagerModel} with
 * one correction (TC-M7-03-s batch 1). The reference hands the renderer a
 * plain {@code new ModelVillager(0.0F)} ({@code RenderTaintVillager.java:17}
 * via {@code ClientProxy.java:448}), and 1.7.10's {@code ModelVillager} is
 * head + hat + hat rim + nose + body + jacket + two legs — the tree 1.21.1's
 * {@code VillagerModel.createBodyModel()} still carries, plus one part the
 * 1.7.10 model never had: the fused {@code arms} cube (tex 44,22 / 40,38),
 * added when vanilla reworked the villager in 1.14. The reference's sheet
 * predates that rework, so the arms would sample other parts' pixels and
 * draw garbage the original never showed; hiding the part is the faithful
 * twin (BD row in the batch-1 ledger). Everything else — head follow, the
 * half-amplitude leg swing, the nose — stays the platform's own law.
 */
public class ModelTaintVillager extends VillagerModel<EntityTaintVillager> {

    public ModelTaintVillager(final ModelPart root) {
        super(root);
        // The 1.7.10 ModelVillager has no arms part; the reference sheet has
        // no arm pixels. Hide the 1.21.1 addition.
        root.getChild("arms").visible = false;
    }
}
