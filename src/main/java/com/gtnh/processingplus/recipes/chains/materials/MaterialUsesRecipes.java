package com.gtnh.processingplus.recipes.chains.materials;

import static com.gtnh.processingplus.recipes.PPRecipeHelper.*;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import com.gtnh.processingplus.materials.PrPMaterials;
import com.gtnh.processingplus.recipes.GTNHPPRecipeMaps;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;

public class MaterialUsesRecipes {

    public static void init() {
        paaAdhesive();
        hbnLubricant();
        aerogelInsulationPanel();
        loadedAerogelCatalyst();
        plasticSolidification();
    }

    // -------------------------------------------------------------------------
    // PAA Adhesive: moisture-cured polyamic acid bonding fluid
    //
    // ConcentratedPAA absorbs water and partially imidizes at room temperature,
    // forming a tacky adhesive network. Used as a bonding layer in SPC boards
    // and as a high-temp structural adhesive for Kapton lamination.
    // -------------------------------------------------------------------------
    private static void paaAdhesive() {
        GTValues.RA.stdBuilder()
            .itemInputs(dust(PrPMaterials.ConcentratedPAA, 1), circuit(3))
            .fluidInputs(fluid(Materials.Water, 1000))
            .fluidOutputs(fluid(PrPMaterials.PAAAdhesive, 1000))
            .duration(15 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(RecipeMaps.mixerNonCellRecipes);
    }

    // -------------------------------------------------------------------------
    // hBN Lubricant: hexagonal boron nitride suspended in ethanol carrier
    //
    // hBN's layered crystal structure shears under load, giving dry lubrication
    // stable to 900 °C in air. Ethanol carrier evaporates on application.
    // Required for CRV operation: protects the hBN lining during alloy contact.
    // -------------------------------------------------------------------------
    private static void hbnLubricant() {
        GTValues.RA.stdBuilder()
            .itemInputs(dust(PrPMaterials.HexagonalBoronNitride, 2), circuit(4))
            .fluidInputs(fluid(Materials.Ethanol, 1000))
            .fluidOutputs(fluid(PrPMaterials.HBNLubricant, 6000))
            .duration(10 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(RecipeMaps.mixerNonCellRecipes);
    }

    // -------------------------------------------------------------------------
    // Aerogel Insulation Panel: silica aerogel bonded to carbon fiber backing
    //
    // Aerogel provides extreme thermal resistance; CF backing prevents mechanical
    // fragility. Kapton facing and PAA Adhesive (a polyimide bond that survives the heat) make it a
    // real multilayer insulation blanket. Used in the CAC casings, the SPU structure
    // and Jiritsu Alloy.
    // -------------------------------------------------------------------------
    private static void aerogelInsulationPanel() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                plate(PrPMaterials.SilicaAerogel, 4),
                plate(PrPMaterials.CarbonFiberComposite, 2),
                foil(PrPMaterials.Kapton, 4),
                circuit(5))
            .fluidInputs(fluid(PrPMaterials.PAAAdhesive, 1000))
            .itemOutputs(plate(PrPMaterials.AerogelInsulationPanel, 4))
            .duration(20 * SECONDS)
            .eut(TierEU.RECIPE_UV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    // -------------------------------------------------------------------------
    // Thermoplastic solidification: molten polymer → plates via fluid solidifier
    // 144 mB = 1 plate (GT standard unit); mold is checked but not consumed.
    // PHSResin plates are the precursor for PHSResin foils (bender auto-recipe).
    // -------------------------------------------------------------------------
    private static void plasticSolidification() {
        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Shape_Mold_Plate.get(0))
            .fluidInputs(molten(PrPMaterials.Nylon66, 144))
            .itemOutputs(plate(PrPMaterials.Nylon66, 1))
            .duration(4 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(RecipeMaps.fluidSolidifierRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Shape_Mold_Plate.get(0))
            .fluidInputs(molten(PrPMaterials.PolylacticAcid, 144))
            .itemOutputs(plate(PrPMaterials.PolylacticAcid, 1))
            .duration(4 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(RecipeMaps.fluidSolidifierRecipes);

        GTValues.RA.stdBuilder()
            .itemInputs(ItemList.Shape_Mold_Plate.get(0))
            .fluidInputs(molten(PrPMaterials.PHSResin, 144))
            .itemOutputs(plate(PrPMaterials.PHSResin, 1))
            .duration(4 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(RecipeMaps.fluidSolidifierRecipes);
    }

    // -------------------------------------------------------------------------
    // Loaded Aerogel Catalyst Support: Pt/Pd nanoparticles in aerogel matrix
    //
    // HCl wets the aerogel surface, anchoring PGM particles into the pore walls; it comes back
    // out diluted.
    // The huge surface area of silica aerogel (>1000 m²/g) concentrates catalysis
    // far beyond conventional support materials. Consumed in CRV exotic reactions.
    // -------------------------------------------------------------------------
    private static void loadedAerogelCatalyst() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                plate(PrPMaterials.SilicaAerogel, 2),
                dustSmall(Materials.Platinum, 1),
                dustSmall(Materials.Palladium, 1),
                circuit(6))
            .fluidInputs(fluid(Materials.HydrochloricAcid, 1000))
            .fluidOutputs(fluid(Materials.DilutedHydrochloricAcid, 1000))
            .itemOutputs(dust(PrPMaterials.LoadedAerogelCatalystSupport, 2))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(GTNHPPRecipeMaps.sCSTRRecipes);
    }
}
