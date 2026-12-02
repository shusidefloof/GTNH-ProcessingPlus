package com.gtnh.processingplus.recipes.chains.infrastructure;

import static com.gtnh.processingplus.recipes.PPRecipeHelper.*;
import static gregtech.api.util.GTRecipeBuilder.SECONDS;
import static gregtech.api.util.GTRecipeConstants.AssemblyLine;
import static gregtech.api.util.GTRecipeConstants.RESEARCH_ITEM;
import static gregtech.api.util.GTRecipeConstants.SCANNING;

import net.minecraft.item.ItemStack;
import net.minecraftforge.fluids.FluidStack;

import com.gtnh.processingplus.GTNHProcessingPlus;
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
import gregtech.api.util.BlastFurnaceGasStat;
import gregtech.api.util.GTOreDictUnificator;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.recipe.Scanning;

public class CIDCRecipes {

    public static void init() {
        casingRecipe();
        controllerRecipe();
        dopedBoules();
    }

    // -------------------------------------------------------------------------
    // Doped silicon boules: GT's EBF boule recipes (Phosphorus, Naquadah, Europium, Americium) run here with
    // no gas, since the doping chamber is sealed, and a better yield: double the inputs make 3 boules instead
    // of 2, in double the time. Built from GT's Nitrogen copy of each recipe.
    // -------------------------------------------------------------------------
    private static void dopedBoules() {
        ItemStack[] boules = { ItemList.Circuit_Silicon_Ingot2.get(1), ItemList.Circuit_Silicon_Ingot3.get(1),
            ItemList.Circuit_Silicon_Ingot4.get(1), ItemList.Circuit_Silicon_Ingot5.get(1) };
        FluidStack nitrogen = BlastFurnaceGasStat.Nitrogen.gas;
        int added = 0;
        for (GTRecipe r : RecipeMaps.blastFurnaceRecipes.getAllRecipes()) {
            if (r.mOutputs == null || r.mOutputs.length != 1 || !isAny(r.mOutputs[0], boules)) continue;
            if (r.mFluidInputs == null || r.mFluidInputs.length != 1 || !r.mFluidInputs[0].isFluidEqual(nitrogen)) {
                continue;
            }
            GTRecipe copy = r.copy();
            for (ItemStack s : copy.mInputs) {
                if (s != null && !GTUtility.isAnyIntegratedCircuit(s)) s.stackSize *= 2;
            }
            copy.mOutputs[0].stackSize = 3;
            copy.mFluidInputs = new FluidStack[0];
            copy.mDuration *= 2;
            copy.mSpecialValue = 0;
            GTNHPPRecipeMaps.sCIDCRecipes.addRecipe(copy);
            added++;
        }
        GTNHProcessingPlus.LOG.info("CIDC: added {} doped silicon boule recipe(s).", added);
    }

    private static boolean isAny(ItemStack stack, ItemStack[] options) {
        for (ItemStack o : options) if (GTUtility.areStacksEqual(stack, o)) return true;
        return false;
    }

    // -------------------------------------------------------------------------
    // Isotopic Doping Casing: clean precision shell.
    // -------------------------------------------------------------------------
    private static void casingRecipe() {
        GTValues.RA.stdBuilder()
            .itemInputs(
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Iridium, 1),
                densePlate(PrPMaterials.Unobtanium, 6),
                plate(Materials.Duranium, 2),
                ItemList.Electric_Piston_LuV.get(2),
                foil(Materials.Tin, 4))
            .fluidInputs(fluid("molten.solderingalloy", 1440))
            .itemOutputs(new ItemStack(GTNHPPBlocks.CASINGS, 1, BlockGTNHPPCasings.ISOTOPIC_DOPING_CASING))
            .eut(TierEU.RECIPE_IV)
            .duration(10 * SECONDS)
            .addTo(RecipeMaps.assemblerRecipes);
    }

    // -------------------------------------------------------------------------
    // Controller: assembly-line recipe (UV), scanned from a UV hull.
    // -------------------------------------------------------------------------
    private static void controllerRecipe() {
        GTValues.RA.stdBuilder()
            .metadata(RESEARCH_ITEM, ItemList.Hull_UV.get(1))
            .metadata(SCANNING, new Scanning(60 * SECONDS, TierEU.RECIPE_UV))
            .itemInputs(
                ItemList.Hull_UV.get(8),
                new ItemStack(GTNHPPBlocks.CASINGS, 8, BlockGTNHPPCasings.ISOTOPIC_DOPING_CASING),
                new ItemStack(GTNHPPBlocks.CASINGS, 3, BlockGTNHPPCasings.SPC_CASING),
                GTOreDictUnificator.get(OrePrefixes.frameGt, Materials.Neutronium, 8),
                ItemList.Emitter_UV.get(16),
                plate(Materials.Duranium, 64),
                GTOreDictUnificator.get(OrePrefixes.circuit, Materials.UV, 8),
                item("wireGt01SuperconductorUV", 8))
            .fluidInputs(
                fluid("molten.indalloy140", 6912),
                molten(Materials.Tin, 4608),
                fluid(PrPMaterials.TriflicAcid, 4000))
            .itemOutputs(GTNHPPBlocks.CIDC.getStackForm(1))
            .eut(TierEU.RECIPE_UV)
            .duration(90 * SECONDS)
            .addTo(AssemblyLine);
    }
}
