package com.gtnh.processingplus.recipes.chains.materials;

import static com.gtnh.processingplus.recipes.PPRecipeHelper.*;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeBuilder.TICKS;

import net.minecraft.item.ItemStack;

import com.gtnh.processingplus.blocks.BlockGTNHPPCasings;
import com.gtnh.processingplus.blocks.GTNHPPBlocks;
import com.gtnh.processingplus.materials.PrPMaterials;
import com.gtnh.processingplus.recipes.GTNHPPRecipeMaps;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipeConstants;

public class Nylon66Recipes {

    public static void init() {
        step1_PhenolToCyclohexanol();
        step2_CyclohexanolEquilibrium();
        step3_AdipicAcidSynthesis();
        step4_GreenRoute();
        step5_ButadieneRoute();
        step6_PolymerChain();
        step0_HydroxylammoniumSulfateSynthesis();
        step7_CaprolactamRoute();
        pcvControllerRecipe();
        pcvCasingRecipes();
    }

    // =========================================================
    // PCV casings: the PTFE-lined reaction vessel, and the carbon fiber shell the hatches mount on.
    // =========================================================
    private static void pcvCasingRecipes() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Casing_Chemically_Inert.get(1),
                plate(Materials.Polytetrafluoroethylene, 4),
                plate(Materials.Titanium, 2))
            .itemOutputs(new ItemStack(GTNHPPBlocks.CASINGS, 1, BlockGTNHPPCasings.PCV_CASING))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(RecipeMaps.assemblerRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Titanium, 1),
                plate(PrPMaterials.CarbonFiberComposite, 6))
            .itemOutputs(new ItemStack(GTNHPPBlocks.CASINGS, 1, BlockGTNHPPCasings.CF_COMPOSITE_CASING))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    // =========================================================
    // 1. Phenol → Cyclohexanol
    // =========================================================
    private static void step1_PhenolToCyclohexanol() {

        GTValues.RA.stdBuilder()
            .itemInputs(circuit(1), item("catalystCobaltTitanium", 1))
            .fluidInputs(fluid(Materials.Phenol, 1000), fluid(Materials.Hydrogen, 3000))
            .fluidOutputs(fluid(PrPMaterials.Cyclohexanol, 1000))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .metadata(GTRecipeConstants.CHEMPLANT_CASING_TIER, 3)
            .addTo(RecipeMaps.chemicalPlantRecipes);
    }

    // =========================================================
    // 2. Cyclohexanol → Cyclohexanone (oxidation)
    // =========================================================
    private static void step2_CyclohexanolEquilibrium() {

        GTValues.RA.stdBuilder()
            .itemInputs(circuit(2))
            .fluidInputs(fluid(PrPMaterials.Cyclohexanol, 1000), fluid(Materials.Oxygen, 500))
            .fluidOutputs(fluid("cyclohexanone", 1000), fluid(Materials.Water, 500))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(GTNHPPRecipeMaps.sCSTRRecipes);
    }

    // =========================================================
    // 3. Adipic Acid synthesis
    // =========================================================
    private static void step3_AdipicAcidSynthesis() {

        GTValues.RA.stdBuilder()
            .itemInputs(circuit(24), item("catalystCobaltTitanium", 1))
            .fluidInputs(fluid("cyclohexanone", 1000), fluid(Materials.NitricAcid, 4000))
            .fluidOutputs(
                fluid(PrPMaterials.AdipicAcid, 2000),
                fluid(Materials.NitrousOxide, 2000),
                fluid(Materials.Water, 2000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .metadata(GTRecipeConstants.CHEMPLANT_CASING_TIER, 6)
            .addTo(RecipeMaps.chemicalPlantRecipes);
    }

    // =========================================================
    // 4. Green route
    // =========================================================
    private static void step4_GreenRoute() {
        GTValues.RA.stdBuilder()
            .itemInputs(circuit(4))
            .fluidInputs(fluid(PrPMaterials.Cyclohexanol, 1000), fluid(Materials.PhosphoricAcid, 100))
            .fluidOutputs(fluid(PrPMaterials.Cyclohexene, 1000), fluid(Materials.Water, 1000))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .metadata(GTRecipeConstants.COIL_HEAT, 1200)
            .addTo(GTNHPPRecipeMaps.sHTRFRecipes);
        GTValues.RA.stdBuilder()
            .itemInputs(circuit(4))
            .fluidInputs(fluid(PrPMaterials.Cyclohexene, 1000), fluid("fluid.hydrogenperoxide", 3000))
            // Green H2O2 route: clean: no nitrous oxide byproduct (that's the dirty HNO3 route only).
            .fluidOutputs(fluid(PrPMaterials.AdipicAcid, 3000), fluid(Materials.Water, 3000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(GTNHPPRecipeMaps.sCSTRRecipes);
    }

    // =========================================================
    // 5. Butadiene route
    // =========================================================
    private static void step5_ButadieneRoute() {

        GTValues.RA.stdBuilder()
            .itemInputs(circuit(5), item("catalystCobaltTitanium", 1))
            .fluidInputs(
                fluid(Materials.Butadiene, 2000),
                fluid(Materials.CarbonMonoxide, 2000),
                fluid(Materials.Water, 2000))
            // Butadiene carbonylation route: clean: no nitrous oxide byproduct.
            .fluidOutputs(fluid(PrPMaterials.AdipicAcid, 1000), fluid(Materials.Water, 1000))
            .duration(25 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .metadata(GTRecipeConstants.CHEMPLANT_CASING_TIER, 7)
            .addTo(RecipeMaps.chemicalPlantRecipes);
    }

    // =========================================================
    // 6. Nylon polymerization
    // =========================================================
    private static void step6_PolymerChain() {

        // Adipic Acid + NH3 → Adiponitrile (liquid) + Water (CSTR)
        GTValues.RA.stdBuilder()
            .itemInputs(circuit(6))
            .fluidInputs(fluid(PrPMaterials.AdipicAcid, 2000), fluid(Materials.Ammonia, 2000))
            .fluidOutputs(fluid(PrPMaterials.Adiponitrile, 1000), fluid(Materials.Water, 2000))
            .duration(350 * TICKS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(GTNHPPRecipeMaps.sCSTRRecipes);

        // Adiponitrile + 4 H2 → HMD (liquid) (CSTR)
        GTValues.RA.stdBuilder()
            .itemInputs(circuit(7))
            .fluidInputs(fluid(PrPMaterials.Adiponitrile, 1000), fluid(Materials.Hydrogen, 4000))
            .fluidOutputs(fluid(PrPMaterials.HMD, 1000))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(GTNHPPRecipeMaps.sCSTRRecipes);

        // HMD + Adipic Acid → molten Nylon-6,6 + Water (LuV PCV, 1:1 molar)
        // LuV-tier so a LuV energy hatch runs it, no ZPM energy hatch required before ZPM components.
        GTValues.RA.stdBuilder()
            .itemInputs(circuit(8))
            .fluidInputs(fluid(PrPMaterials.HMD, 4000), fluid(PrPMaterials.AdipicAcid, 4000))
            .fluidOutputs(molten(PrPMaterials.Nylon66, 1152), fluid(Materials.Water, 4000))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(GTNHPPRecipeMaps.sPCVRecipes);
    }

    // =========================================================
    // 0. Hydroxylammonium Sulfate synthesis (UV LCR)
    // 2 NH3 + H2O2 + H2SO4 → (NH3OH)2SO4 + H2O
    // =========================================================
    private static void step0_HydroxylammoniumSulfateSynthesis() {

        GTValues.RA.stdBuilder()
            .itemInputs(circuit(10))
            .fluidInputs(
                fluid(Materials.Ammonia, 2000),
                fluid("fluid.hydrogenperoxide", 1000),
                fluid(Materials.SulfuricAcid, 1000))
            .itemOutputs(dust(PrPMaterials.HydroxylammoniumSulfate, 1))
            .fluidOutputs(fluid(Materials.Water, 2000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_HV)
            .addTo(GTNHPPRecipeMaps.sCSTRRecipes);
    }

    // =========================================================
    // 7. Caprolactam route: third path branching from cyclohexanone
    // =========================================================
    private static void step7_CaprolactamRoute() {

        // A: Cyclohexanone + Hydroxylammonium Sulfate → Cyclohexanone Oxime + H2SO4
        GTValues.RA.stdBuilder()
            .itemInputs(circuit(7), dust(PrPMaterials.HydroxylammoniumSulfate, 2))
            .fluidInputs(fluid("cyclohexanone", 2000))
            .fluidOutputs(fluid(Materials.SulfuricAcid, 1000))
            .itemOutputs(dust(PrPMaterials.CyclohexanoneOxime, 2))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .metadata(GTRecipeConstants.CHEMPLANT_CASING_TIER, 5)
            .addTo(RecipeMaps.chemicalPlantRecipes);

        // B: Cyclohexanone Oxime + H2SO4 → Caprolactam (Beckmann rearrangement)
        GTValues.RA.stdBuilder()
            .itemInputs(circuit(8), dust(PrPMaterials.CyclohexanoneOxime, 1))
            .fluidInputs(fluid(Materials.SulfuricAcid, 500))
            .fluidOutputs(fluid(PrPMaterials.Caprolactam, 1000))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .metadata(GTRecipeConstants.CHEMPLANT_CASING_TIER, 5)
            .addTo(RecipeMaps.chemicalPlantRecipes);

        // C: Caprolactam + H2O → molten Nylon-6 (ring-opening polymerization, Chemical Plant)
        // Note: ROP of caprolactam produces Nylon-6, not Nylon-6,6. Distinct polymer.
        GTValues.RA.stdBuilder()
            .itemInputs(circuit(9))
            .fluidInputs(fluid(PrPMaterials.Caprolactam, 4000), fluid(Materials.Water, 500))
            .fluidOutputs(molten(Materials.Polycaprolactam, 1152))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .metadata(GTRecipeConstants.CHEMPLANT_CASING_TIER, 5)
            .addTo(RecipeMaps.chemicalPlantRecipes);
    }

    // =========================================================
    // PCV controller: assembler recipe gated on the LuV Hull and built from LuV-tier parts, so it's
    // craftable as soon as LuV is reached.
    // =========================================================
    private static void pcvControllerRecipe() {

        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_LuV.get(1),
                GTOreDictUnificator.get(OrePrefixes.circuit, Materials.LuV, 4),
                GTOreDictUnificator.get(OrePrefixes.pipeLarge, Materials.StainlessSteel, 4),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.StainlessSteel, 2),
                plate(Materials.StainlessSteel, 8))
            .fluidInputs(molten(Materials.Polytetrafluoroethylene, 1152))
            .itemOutputs(GTNHPPBlocks.PCV.getStackForm(1))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(RecipeMaps.assemblerRecipes);
    }
}
