package com.gtnh.processingplus.recipes.chains.infrastructure;

import static com.gtnh.processingplus.recipes.PPRecipeHelper.*;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.gtnh.processingplus.GTNHProcessingPlus;
import com.gtnh.processingplus.blocks.BlockGTNHPPCasings;
import com.gtnh.processingplus.blocks.GTNHPPBlocks;
import com.gtnh.processingplus.recipes.GTNHPPRecipeMaps;

import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.OrePrefixes;
import gregtech.api.enums.TierEU;
import gregtech.api.recipe.RecipeMaps;
import gregtech.api.util.BlastFurnaceGasStat;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;

public class DAFRecipes {

    public static void init() {
        casingRecipe();
        casingRecipeLuV();
        casingRecipeUV();
        casingRecipeUEV();
        controllerRecipe();
        migrateEBFRecipes();
    }

    // -------------------------------------------------------------------------
    // GT's atmosphere-furnace work. Every EBF recipe whose only fluid is an inert gas becomes an Inert-mode
    // recipe, and every one whose only fluid is Oxygen an Oxidizing-mode one. The gas is stripped (the DAF
    // supplies its own atmosphere at 1 mB/t) and so is the coil heat, since the DAF has no coils: recipes
    // hotter than MAX_EBF_HEAT stay in the EBF. GT registers one copy per inert gas; only the Nitrogen copy
    // is taken, since Nitrogen is the DAF's own inert atmosphere.
    // -------------------------------------------------------------------------
    private static final int MAX_EBF_HEAT = 5400;

    private static void migrateEBFRecipes() {
        FluidStack nitrogen = BlastFurnaceGasStat.Nitrogen.gas;
        FluidStack oxygen = Materials.Oxygen.getGas(1);
        int inert = 0, oxidizing = 0;
        for (GTRecipe r : RecipeMaps.blastFurnaceRecipes.getAllRecipes()) {
            if (r.mFluidInputs == null || r.mFluidInputs.length != 1 || r.mFluidInputs[0] == null) continue;
            if (r.mSpecialValue > MAX_EBF_HEAT) continue;
            // The DAF's NEI page fits 4 item inputs/outputs and 2 fluid outputs.
            if (r.mInputs.length > 4 || r.mOutputs.length > 4) continue;
            if (r.mFluidOutputs != null && r.mFluidOutputs.length > 2) continue;
            FluidStack gas = r.mFluidInputs[0];
            boolean isInert = gas.isFluidEqual(nitrogen);
            boolean isOxidizing = oxygen != null && gas.isFluidEqual(oxygen);
            if (!isInert && !isOxidizing) continue;
            GTRecipe copy = r.copy();
            copy.mFluidInputs = new FluidStack[0];
            copy.mSpecialValue = 0;
            if (isInert) {
                GTNHPPRecipeMaps.sDAFInertRecipes.addRecipe(copy);
                inert++;
            } else {
                GTNHPPRecipeMaps.sDAFOxidizingRecipes.addRecipe(copy);
                oxidizing++;
            }
        }
        GTNHProcessingPlus.LOG.info(
            "DAF: added {} inert and {} oxidizing recipe(s) from the EBF (up to {}K).",
            inert,
            oxidizing,
            MAX_EBF_HEAT);
    }

    // Dual-Sealed Atmosphere Casing: sealed pressure vessel, mid-tier inputs
    private static void casingRecipe() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.TungstenSteel, 1),
                plate(Materials.TungstenSteel, 4),
                plate(Materials.StainlessSteel, 4),
                circuit(6))
            .itemOutputs(new ItemStack(GTNHPPBlocks.CASINGS, 1, BlockGTNHPPCasings.DAF_CASING))
            .duration(30 * SECONDS)
            .eut(TierEU.RECIPE_LV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    // Advanced Atmosphere Casing: LuV chamber shell, titanium-sealed
    private static void casingRecipeLuV() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Titanium, 1),
                plate(Materials.Titanium, 4),
                plate(Materials.TungstenSteel, 2),
                plate(Materials.Iridium, 2),
                circuit(8))
            .itemOutputs(new ItemStack(GTNHPPBlocks.CASINGS, 1, BlockGTNHPPCasings.DAF_CASING_LUV))
            .duration(45 * SECONDS)
            .eut(TierEU.RECIPE_EV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    // Pristine Atmosphere Casing: UV chamber shell, osmium-framed with iridium lining
    private static void casingRecipeUV() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Osmium, 1),
                plate(Materials.Osmium, 4),
                plate(Materials.Iridium, 4),
                circuit(10))
            .itemOutputs(new ItemStack(GTNHPPBlocks.CASINGS, 1, BlockGTNHPPCasings.DAF_CASING_UV))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_IV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    // Absolute Atmosphere Casing: UEV chamber shell, neutronium-framed with osmium lining
    private static void casingRecipeUEV() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Neutronium, 1),
                plate(Materials.Neutronium, 4),
                plate(Materials.Osmium, 4),
                circuit(12))
            .itemOutputs(new ItemStack(GTNHPPBlocks.CASINGS, 1, BlockGTNHPPCasings.DAF_CASING_UEV))
            .duration(90 * SECONDS)
            .eut(TierEU.RECIPE_LuV)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    // DAF controller: assembled at ZPM from LuV hull + UV-tier internals
    private static void controllerRecipe() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                ItemList.Hull_LuV.get(1),
                new ItemStack(GTNHPPBlocks.CASINGS, 4, BlockGTNHPPCasings.DAF_CASING),
                ItemList.Electric_Pump_UV.get(2),
                ItemList.Field_Generator_LuV.get(1),
                GTOreDictUnificator.get(OrePrefixes.circuit, Materials.LuV, 4),
                GTOreDictUnificator.get(OrePrefixes.circuit, Materials.ZPM, 2),
                item("wireGt01SuperconductorUV", 4))
            .fluidInputs(molten(Materials.SolderingAlloy, 2304))
            .itemOutputs(GTNHPPBlocks.DAF.getStackForm(1))
            .duration(60 * SECONDS)
            .eut(TierEU.RECIPE_ZPM)
            .addTo(RecipeMaps.assemblerRecipes);
    }
}
