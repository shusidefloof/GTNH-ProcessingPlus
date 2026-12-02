package com.gtnh.processingplus.recipes.chains.materials;

import static com.gtnh.processingplus.recipes.PPRecipeHelper.*;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import com.gtnh.processingplus.materials.PrPMaterials;
import com.gtnh.processingplus.recipes.GTNHPPRecipeMaps;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.Materials;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTRecipeConstants;

public class CarbonFiberRecipes {

    public static void init() {
        step1_AcrylonitrileSynthesis();
        step2_Polymerization();
        step3_Spinning();
        step4_SolventRecovery();
        step5_Stabilization();
        stepAlt_CoalTarToMesophasePitch();
        stepAlt_PitchStabilization();
        step6_Carbonization();
        step7_Graphitization();
        step8_CompositeFinal();
    }

    // =========================================================
    // 1. Propene → Acrylonitrile (Ammoxidation)
    // =========================================================
    private static void step1_AcrylonitrileSynthesis() {

        GTValues.RA.stdBuilder()
            .itemInputs(circuit(5))
            .fluidInputs(fluid(Materials.Propene, 2000), fluid(Materials.Ammonia, 2000), fluid(Materials.Oxygen, 3000))
            .fluidOutputs(fluid(PrPMaterials.Acrylonitrile, 2000), fluid(Materials.Water, 6000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(RecipeMaps.multiblockChemicalReactorRecipes);
    }

    // =========================================================
    // 2. Acrylonitrile → PAN Solution
    // =========================================================
    private static void step2_Polymerization() {

        GTValues.RA.stdBuilder()
            .fluidInputs(fluid(PrPMaterials.Acrylonitrile, 4000), fluid(Materials.NMethylIIPyrrolidone, 1000))
            .fluidOutputs(fluid(PrPMaterials.PolyacrylonitrileSolution, 1000))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(GTNHPPRecipeMaps.sCSTRRecipes);
    }

    // =========================================================
    // 3. Wet Spinning (fiber formation)
    // =========================================================
    private static void step3_Spinning() {

        GTValues.RA.stdBuilder()
            .itemInputs(circuit(1))
            .fluidInputs(fluid(PrPMaterials.PolyacrylonitrileSolution, 1000), fluid(Materials.Water, 3000))
            .itemOutputs(dust(PrPMaterials.Polyacrylonitrile, 4))
            .fluidOutputs(fluid(PrPMaterials.DilutedNMP, 1500))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .metadata(GTRecipeConstants.CHEMPLANT_CASING_TIER, 4)
            .addTo(RecipeMaps.chemicalPlantRecipes);
    }

    // =========================================================
    // 4. Solvent Recovery
    // =========================================================
    private static void step4_SolventRecovery() {

        GTValues.RA.stdBuilder()
            .fluidInputs(fluid(PrPMaterials.DilutedNMP, 1500))
            .fluidOutputs(fluid(Materials.NMethylIIPyrrolidone, 950), fluid(Materials.Water, 550))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(RecipeMaps.distillationTowerRecipes);
    }

    // =========================================================
    // 5. Oxidative Stabilization
    // =========================================================
    private static void step5_Stabilization() {

        GTValues.RA.stdBuilder()
            .itemInputs(dust(PrPMaterials.Polyacrylonitrile, 4))
            .fluidInputs(fluid(Materials.Oxygen, 4)) // 4 mB/t continuous; 6000 mB total over 1500t
            .itemOutputs(dust(PrPMaterials.StabilizedPolyacrylonitrile, 4))
            .duration(75 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(GTNHPPRecipeMaps.sDAFOxidizingRecipes);
    }

    // =========================================================
    // 6. Carbonization
    // =========================================================
    private static void step6_Carbonization() {

        GTValues.RA.stdBuilder()
            .itemInputs(dust(PrPMaterials.StabilizedPolyacrylonitrile, 4))
            .fluidInputs(fluid(Materials.Nitrogen, 3)) // 3 mB/t continuous purge; 6000 mB total over 2000t
            .itemOutputs(dust(PrPMaterials.CarbonFiberTow, 3))
            .fluidOutputs(fluid(Materials.CarbonMonoxide, 500), fluid("hydrogencyanide", 250))
            .duration(100 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(GTNHPPRecipeMaps.sDAFInertRecipes);
    }

    // =========================================================
    // 7. Graphitization: 2500°C+ in Argon (HTRF, ZPM)
    // Aligns graphite crystal planes; produces aerospace-grade fiber.
    // Continuous Argon supply required: if it drops, process fails.
    // =========================================================
    private static void step7_Graphitization() {

        GTValues.RA.stdBuilder()
            .itemInputs(dust(PrPMaterials.CarbonFiberTow, 4))
            .fluidInputs(fluid(Materials.Argon, 16000))
            .itemOutputs(dust(PrPMaterials.GraphitizedCarbonFiber, 4))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .metadata(GTRecipeConstants.COIL_HEAT, 7000)
            .addTo(GTNHPPRecipeMaps.sHTRFRecipes);
    }

    // =========================================================
    // 8. Final Composite
    // =========================================================
    private static void step8_CompositeFinal() {

        GTValues.RA.stdBuilder()
            .itemInputs(dust(PrPMaterials.GraphitizedCarbonFiber, 4))
            .fluidInputs(fluid("molten.epoxid", 576))
            .itemOutputs(plate(PrPMaterials.CarbonFiberComposite, 4))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    // =========================================================
    // ALT: Coal Tar → Mesophase Pitch (CSTR, thermal treatment of liquid coal tar)
    // Pyrolyse Oven coal tar heat-treated to mesophase
    // =========================================================
    private static void stepAlt_CoalTarToMesophasePitch() {

        GTValues.RA.stdBuilder()
            .itemInputs(circuit(1))
            .fluidInputs(fluid("fluid.coaltar", 2000))
            .fluidOutputs(fluid(PrPMaterials.MesophasePitch, 1000))
            .duration(40 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(GTNHPPRecipeMaps.sCSTRRecipes);
    }

    // =========================================================
    // ALT: Mesophase Pitch oxidative stabilization (DAF, UV)
    // Skips PAN synthesis; lower yield: 3 stabilized PAN vs 4 from the PAN route
    // =========================================================
    private static void stepAlt_PitchStabilization() {

        GTValues.RA.stdBuilder()
            // Both fluids are continuous per-tick inputs; 15000 mB Pitch (5 mB/t) + 6000 mB O₂ (2 mB/t) total over
            // 3000t
            .fluidInputs(fluid(PrPMaterials.MesophasePitch, 5), fluid(Materials.Oxygen, 2))
            .itemOutputs(dust(PrPMaterials.StabilizedPolyacrylonitrile, 3))
            .duration(150 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(GTNHPPRecipeMaps.sDAFOxidizingRecipes);
    }
}
