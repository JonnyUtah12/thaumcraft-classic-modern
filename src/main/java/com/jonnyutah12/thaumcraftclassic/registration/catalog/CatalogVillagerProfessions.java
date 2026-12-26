package com.jonnyutah12.thaumcraftclassic.registration.catalog;

import com.google.common.collect.ImmutableSet;
import com.jonnyutah12.thaumcraftclassic.ThaumcraftClassic;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.ai.village.poi.PoiType;
import net.minecraft.world.entity.npc.VillagerProfession;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * Wizard and banker villager professions (TC-M5-05c-fu3, t_9aff3edb).
 *
 * <p>The original registered both professions through Forge's numeric
 * {@code VillagerRegistry} in one block inside
 * {@code Thaumcraft.init(FMLInitializationEvent)} — reference
 * {@code thaumcraft/common/Thaumcraft.java:156-163}: {@code registerVillagerId}
 * for ids 190/191 ({@code ConfigEntities.java:70-71}), a village creation
 * handler each, and a trade handler each. 1.21.1 has no numeric villager ids:
 * professions are named entries of the built-in
 * {@code BuiltInRegistries.VILLAGER_PROFESSION}, so the two ids retire with
 * their config rows ({@code content-mapping.csv} rows 954-955 stay unported —
 * the measurement card t_e4e13a1e confirmed them as numeric-id relics) and the
 * professions mint new ledger rows under kind {@code villager_profession}.</p>
 *
 * <h2>Workstation-less shape</h2>
 * Neither original profession had a job-site block, so both ship with
 * {@link PoiType#NONE} as held and acquirable job site — the exact shape of
 * vanilla {@code NITWIT} ({@code VillagerProfession.java}:
 * {@code register("nitwit", PoiType.NONE, PoiType.NONE, null)}; {@code PoiType.NONE}
 * is the always-false {@code Predicate<Holder<PoiType>>}). No requested items,
 * no secondary POI, no work sound. A workstation-less profession is legal on
 * this target precisely because NITWIT proves it (docs/architecture/
 * worldgen-village-pieces.md §2).</p>
 *
 * <h2>What rides other cards</h2>
 * The 15 wizard / 12 banker trade lists ship on the trade cards
 * (t_3ad13d50 / t_cea78bf6) through NeoForge's {@code VillagerTradesEvent},
 * the successor of the original's {@code IVillageTradeHandler}. The
 * wizard-tower / banker-house village pieces stay gated by the TC-M5-05c-fu1
 * placement ruling (rows 1025-1026), so until a piece lands no generated
 * villager acquires either profession — faithful, since the original tied
 * acquisition to those pieces.</p>
 */
public final class CatalogVillagerProfessions {

    public static final DeferredRegister<VillagerProfession> VILLAGER_PROFESSIONS =
            DeferredRegister.create(Registries.VILLAGER_PROFESSION, ThaumcraftClassic.MOD_ID);

    /**
     * Wizard (original numeric villager id 190, {@code ConfigEntities.java:70};
     * skin {@code textures/models/wizard.png}, {@code ClientProxy.java:460}).
     */
    public static final DeferredHolder<VillagerProfession, VillagerProfession> WIZARD =
            VILLAGER_PROFESSIONS.register("wizard", () -> workstationLess("wizard"));

    /**
     * Banker (original numeric villager id 191, {@code ConfigEntities.java:71};
     * skin {@code textures/models/moneychanger.png}, {@code ClientProxy.java:461}).
     */
    public static final DeferredHolder<VillagerProfession, VillagerProfession> BANKER =
            VILLAGER_PROFESSIONS.register("banker", () -> workstationLess("banker"));

    private CatalogVillagerProfessions() {
    }

    public static void init(final IEventBus modEventBus) {
        VILLAGER_PROFESSIONS.register(modEventBus);
    }

    /**
     * The NITWIT shape: both job-site predicates are {@code PoiType.NONE}
     * (always false — no block in the world is this profession's workstation),
     * no requested items, no secondary POI, no work sound.
     */
    private static VillagerProfession workstationLess(final String name) {
        return new VillagerProfession(name, PoiType.NONE, PoiType.NONE,
                ImmutableSet.of(), ImmutableSet.of(), null);
    }

    /**
     * The display key vanilla composes for a profession —
     * {@code Villager.getTypeName()} (reference {@code Villager.java:758-763})
     * builds {@code <entity.minecraft.villager> + "." + [<ns>.] + <path>},
     * inserting the namespace only for non-minecraft professions. This is the
     * single home of that composition: the localization audit and the game
     * probes both read it, so a rename cannot drift one side.
     */
    public static String displayNameKey(final ResourceLocation professionId) {
        return "entity.minecraft.villager."
                + ("minecraft".equals(professionId.getNamespace())
                        ? "" : professionId.getNamespace() + ".")
                + professionId.getPath();
    }

    /**
     * The clothing path vanilla's {@code VillagerProfessionLayer} composes for
     * a profession (TC-M5-05c-fu3 asset lane, t_9325fdb4). Measured: the
     * layer's {@code getResourceLocation} applies
     * {@code location.withPath(p -> "textures/entity/villager/profession/"
     * + p + ".png")} to {@code BuiltInRegistries.VILLAGER_PROFESSION.getKey(
     * profession)}, and {@code withPath} keeps the namespace — so a modded
     * profession's skin rides the mod's own namespace and the file name is
     * the registry path, not the 1.7.10 file name (the banker's original
     * {@code moneychanger.png}, {@code ClientProxy.java:461}, therefore
     * rides as {@code banker.png}; the overlay renames it at copy time,
     * {@code build.gradle} {@code villagerSkinRenames}). This is the single
     * home of that composition: the asset-mapping contract
     * ({@code OriginalTextureOverlayTest}) and the game probe both read it,
     * so a rename cannot drift one side.
     */
    public static ResourceLocation professionSkinPath(final ResourceLocation professionId) {
        return professionId.withPath(p -> "textures/entity/villager/profession/" + p + ".png");
    }
}
