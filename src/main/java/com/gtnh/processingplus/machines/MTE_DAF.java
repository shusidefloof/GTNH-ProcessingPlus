package com.gtnh.processingplus.machines;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlocksTiered;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_LARGE_CHEMICAL_REACTOR;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_LARGE_CHEMICAL_REACTOR_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_LARGE_CHEMICAL_REACTOR_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_LARGE_CHEMICAL_REACTOR_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.casingTexturePages;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;
import static gregtech.api.util.GTStructureUtility.chainItemPipeCasings;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;
import net.minecraftforge.fluids.FluidStack;

import org.apache.commons.lang3.tuple.Pair;
import org.jetbrains.annotations.NotNull;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.ITierConverter;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnh.processingplus.blocks.BlockGTNHPPCasings;
import com.gtnh.processingplus.blocks.GTNHPPBlocks;
import com.gtnh.processingplus.recipes.GTNHPPRecipeMaps;
import com.gtnh.processingplus.recipes.PPRecipeHelper;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.Materials;
import gregtech.api.enums.SoundResource;
import gregtech.api.gui.modularui.GTUITextures;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.modularui2.GTGuiTextures;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.tooltip.TooltipTier;
import gregtech.common.gui.modularui.multiblock.base.MTEMultiBlockBaseGui;

/**
 * Dual Atmosphere Furnace: a sealed multi-chamber reactor switchable between
 * oxidizing (O₂) and inert (N₂/Ar) atmospheres. Use the mode-switch GUI button to toggle.
 *
 * Consumes 1 mB/t of the active atmosphere gas while running.
 */
public class MTE_DAF extends MTEExtendedPowerMultiBlockBase<MTE_DAF> implements ISurvivalConstructable {

    private static final int CASING_INDEX = 11;
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int OFFSET_X = 9;
    private static final int OFFSET_Y = 3;
    private static final int OFFSET_Z = 1;

    private final static int PARALLELS = 4;
    private final static double SPEED_INCREASE_TIER = 0.25D;

    private static final String[] TIER_NAMES = { "Invalid", "IV", "LuV", "UV", "UEV" };

    private static final String[][] SHAPE_MAIN = {
        { " E   E       E   E ", " F   FBBBBBBBF   F ", " FD DF B   B FD DF ", " FD DF       FD DF ",
            " FD DF B   B FD DF ", " F   FBBBBBBBF   F ", " E   E       E   E " },
        { " F   FBBBBBBBF   F ", "  GGGGB     BGGGG  ", " BDCD AGGGGGA DCDB ", " BDCD AGA~AGA DCDB ",
            " BDCD AGGGGGA DCDB ", "  GGGGB     BGGGG  ", " F   FBBBBBBBF   F " },
        { " FD DFBB   BBFD DF ", " BDCD AGGGGGA DCDB ", "B                 B", "B                 B",
            "B                 B", " BDCD AGGGGGA DCDB", " FD DFBB   BBFD DF" },
        { " FD DFB     BFD DF", " BDCD AGAAAGA DCDB", "B                 B", "B                 B",
            "B                 B", " BDCD AGAAAGA DCDB ", " FD DFB     BFD DF " },
        { " FD DFBB   BBFD DF ", " BDCD AGGGGGA DCDB ", "B                 B", "B                 B",
            "B                 B", " BDCD AGGGGGA DCDB ", " FD DFBB   BBFD DF " },
        { " F   FBBBBBBBF   F ", "  GGGGB     BGGGG  ", " BDCD AGGGGGA DCDB ", " BDCD AGAAAGA DCDB ",
            " BDCD AGGGGGA DCDB ", "  GGGGB     BGGGG  ", " F   FBBBBBBBF   F " },
        { " E   E       E   E ", " F   FBBBBBBBF   F ", " FD DF B   B FD DF ", " FD DF       FD DF ",
            " FD DF B   B FD DF ", " F   FBBBBBBBF   F ", " E   E       E   E " } };

    private static final int MACHINEMODE_OXIDIZING = 0;
    private static final int MACHINEMODE_INERT = 1;

    private int mGlassTier = 0;
    private int mPipeCasingTier = -1;
    private byte mAtmoCasingTier = -1;
    /** 0 = structure invalid; 1 = IV; 2 = LuV; 3 = UV; 4 = UEV */
    private byte mSpecialTier = 0;

    private static IStructureDefinition<MTE_DAF> STRUCTURE_DEFINITION = null;

    public MTE_DAF(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    protected MTE_DAF(MTE_DAF prototype) {
        super(prototype.mName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTE_DAF(this);
    }

    @SuppressWarnings("unchecked")
    @Override
    public IStructureDefinition<MTE_DAF> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            ITierConverter<Byte> atmoCasingConverter = (block, meta) -> {
                if (block != GTNHPPBlocks.CASINGS) return null;
                switch (meta) {
                    case BlockGTNHPPCasings.DAF_CASING:
                        return (byte) 1;
                    case BlockGTNHPPCasings.DAF_CASING_LUV:
                        return (byte) 2;
                    case BlockGTNHPPCasings.DAF_CASING_UV:
                        return (byte) 3;
                    case BlockGTNHPPCasings.DAF_CASING_UEV:
                        return (byte) 4;
                    default:
                        return null;
                }
            };
            List<Pair<net.minecraft.block.Block, Integer>> atmoCasingReps = new ArrayList<>();
            atmoCasingReps
                .add(Pair.<net.minecraft.block.Block, Integer>of(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.DAF_CASING));
            atmoCasingReps.add(
                Pair.<net.minecraft.block.Block, Integer>of(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.DAF_CASING_LUV));
            atmoCasingReps.add(
                Pair.<net.minecraft.block.Block, Integer>of(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.DAF_CASING_UV));
            atmoCasingReps.add(
                Pair.<net.minecraft.block.Block, Integer>of(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.DAF_CASING_UEV));

            STRUCTURE_DEFINITION = StructureDefinition.<MTE_DAF>builder()
                .addShape(STRUCTURE_PIECE_MAIN, SHAPE_MAIN)
                .addElement('A', chainAllGlasses(-1, (mte, tier) -> mte.mGlassTier = tier, mte -> mte.mGlassTier))
                .addElement(
                    'B',
                    buildHatchAdder(MTE_DAF.class)
                        .atLeast(
                            Energy.or(ExoticEnergy),
                            InputBus,
                            InputHatch,
                            OutputBus,
                            OutputHatch,
                            Maintenance,
                            Muffler)
                        .casingIndex(CASING_INDEX)
                        .hint(1)
                        .buildAndChain(GregTechAPI.sBlockCasings1, 11))
                .addElement(
                    'C',
                    chainItemPipeCasings(-1, (mte, tier) -> mte.mPipeCasingTier = tier, mte -> mte.mPipeCasingTier))
                .addElement('D', ofBlock(GregTechAPI.sBlockCasingsNH, 0))
                .addElement('E', ofBlock(GregTechAPI.sBlockFrames, 312))
                .addElement('F', ofBlock(GameRegistry.findBlock("gregtech", "gt.sheetmetal"), 306))
                .addElement(
                    'G',
                    ofBlocksTiered(
                        atmoCasingConverter,
                        atmoCasingReps,
                        (byte) -1,
                        (mte, tier) -> mte.mAtmoCasingTier = tier,
                        mte -> mte.mAtmoCasingTier))
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(STRUCTURE_PIECE_MAIN, stackSize, hintsOnly, OFFSET_X, OFFSET_Y, OFFSET_Z);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(
            STRUCTURE_PIECE_MAIN,
            stackSize,
            OFFSET_X,
            OFFSET_Y,
            OFFSET_Z,
            elementBudget,
            env,
            false,
            true);
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        mGlassTier = -1;
        mPipeCasingTier = -1;
        mAtmoCasingTier = -1;
        mSpecialTier = 0;

        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;

        if (mAtmoCasingTier < 1 || mAtmoCasingTier > 4) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.daf_bad_atmo_casing"));
            return;
        }

        if (mGlassTier <= 0) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.daf_missing_glass"));
            return;
        }

        if (mPipeCasingTier <= 0) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.daf_missing_pipe_casing"));
            return;
        }

        mSpecialTier = mAtmoCasingTier;

        checkOneMaintenanceHatch(errors);
        checkHasEnergyHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
        if (PPRecipeHelper.recipeMapHasFluidInputs(getRecipeMap())) checkHasInputHatch(errors);
        if (PPRecipeHelper.recipeMapHasFluidOutputs(getRecipeMap())) checkHasOutputHatch(errors);
    }

    private class DAFProcessingLogic extends ProcessingLogic {

        GTRecipe getLastRecipe() {
            return lastRecipe;
        }

        @Nonnull
        @Override
        protected CheckRecipeResult validateRecipe(@Nonnull GTRecipe recipe) {
            return recipe.mSpecialValue <= mSpecialTier ? CheckRecipeResultRegistry.SUCCESSFUL
                : CheckRecipeResultRegistry.NO_RECIPE;

        }
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return machineMode == MACHINEMODE_INERT ? GTNHPPRecipeMaps.sDAFInertRecipes
            : GTNHPPRecipeMaps.sDAFOxidizingRecipes;
    }

    // getRecipeMap() only reflects whichever atmosphere is currently toggled
    @Override
    public Collection<RecipeMap<?>> getAvailableRecipeMaps() {
        return Arrays.asList(GTNHPPRecipeMaps.sDAFOxidizingRecipes, GTNHPPRecipeMaps.sDAFInertRecipes);
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new DAFProcessingLogic().setMaxParallelSupplier(this::getTrueParallel)
            .setSpeedBonusSupplier(this::getSpeedBonus);
    }

    /** The fluid the running recipe is waiting on, or null. While set, progress is held instead of advancing. */
    private FluidStack mWaitingFor = null;

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        if (!super.onRunningTick(aStack)) return false;

        // This tick's fluids: 1 mB/t of the active atmosphere gas plus the recipe's fluids (amounts in recipe = mB/t),
        // merged by fluid since the oxidizing recipes also take Oxygen. Nitrogen and Oxygen only exist as gases in GT,
        // so getFluid() returns null for them.
        List<FluidStack> perTick = new ArrayList<>();
        addPerTick(
            perTick,
            machineMode == MACHINEMODE_INERT ? Materials.Nitrogen.getGas(1) : Materials.Oxygen.getGas(1));
        GTRecipe recipe = ((DAFProcessingLogic) processingLogic).getLastRecipe();
        if (recipe != null && recipe.mFluidInputs != null) {
            for (FluidStack fs : recipe.mFluidInputs) {
                if (fs != null && fs.amount > 0) addPerTick(perTick, fs);
            }
        }

        // If anything has run out, pause instead of stopping: stopping would throw away the recipe's inputs. Nothing
        // is drained and progress is held (see incrementProgressTime) until the hatch is refilled.
        mWaitingFor = null;
        for (FluidStack fs : perTick) {
            if (!depleteInput(fs, true)) {
                mWaitingFor = fs;
                return true;
            }
        }
        for (FluidStack fs : perTick) depleteInput(fs);
        return true;
    }

    private static void addPerTick(List<FluidStack> perTick, FluidStack add) {
        for (FluidStack fs : perTick) {
            if (fs.getFluid() == add.getFluid()) {
                fs.amount += add.amount;
                return;
            }
        }
        perTick.add(new FluidStack(add.getFluid(), add.amount));
    }

    @Override
    protected void incrementProgressTime() {
        if (mWaitingFor == null) super.incrementProgressTime();
    }

    @Override
    public boolean supportsMachineModeSwitch() {
        return true;
    }

    @Override
    public String getMachineModeKey() {
        return "GT5U.GTNHPP_DAF.mode." + machineMode;
    }

    @Override
    public void setMachineModeIcons() {
        machineModeIcons.add(GTUITextures.OVERLAY_BUTTON_MACHINEMODE_DEFAULT);
        machineModeIcons.add(GTUITextures.OVERLAY_BUTTON_MACHINEMODE_CHEMBATH);
    }

    @Override
    protected @NotNull MTEMultiBlockBaseGui<?> getGui() {
        return new MTEMultiBlockBaseGui<>(this).withMachineModeIcons(
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_DEFAULT,
            GTGuiTextures.OVERLAY_BUTTON_MACHINEMODE_CHEMBATH);
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setByte("mSpecialTier", mSpecialTier);
        aNBT.setByte("mAtmoCasingTier", mAtmoCasingTier);
        aNBT.setInteger("mGlassTier", mGlassTier);
        aNBT.setInteger("mPipeCasingTier", mPipeCasingTier);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        mSpecialTier = aNBT.getByte("mSpecialTier");
        mAtmoCasingTier = aNBT.getByte("mAtmoCasingTier");
        mGlassTier = aNBT.getInteger("mGlassTier");
        mPipeCasingTier = aNBT.getInteger("mPipeCasingTier");
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        if (side == aFacing) {
            if (aActive) return new ITexture[] { casingTexturePages[0][CASING_INDEX], TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_LARGE_CHEMICAL_REACTOR_ACTIVE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_LARGE_CHEMICAL_REACTOR_ACTIVE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] { casingTexturePages[0][CASING_INDEX], TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_LARGE_CHEMICAL_REACTOR)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_LARGE_CHEMICAL_REACTOR_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { casingTexturePages[0][CASING_INDEX] };
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType("Atmosphere Furnace, DAF")
            .addInfo(
                "Switch between " + EnumChatFormatting.RED
                    + "Oxidizing (O₂)"
                    + EnumChatFormatting.GRAY
                    + " and "
                    + EnumChatFormatting.AQUA
                    + "Inert (N₂/Ar)"
                    + EnumChatFormatting.GRAY
                    + " mode with the mode button in the GUI")
            .addInfo("Consumes 1 mB/t of atmosphere gas while running")
            .addInfo("Recipe fluid inputs are consumed continuously (mB/t) while running")
            .addInfo("If a fluid runs out, the recipe pauses until it is refilled (still using power)")
            .addVoltageParallelInfo(PARALLELS)
            .addDynamicSpeedBonusInfo((float) SPEED_INCREASE_TIER, TooltipTier.ITEM_PIPE_CASING)
            .addSupportAny()
            .beginStructureBlock(19, 7, 7, false)
            .addController("Center, 4th layer, 2nd slice from the front")
            .addCasing("134", "Heat Proof Machine Casing", false)
            .addCasing("96", "Air Filter Turbine Casing", false)
            .addCasing("80", "Atmosphere Casing (any tier)", false)
            .addOtherStructurePart("Stainless Steel Sheet Metal", "Side panels, 80")
            .addOtherStructurePart("BartWorks Glass (any tier)", "Inner chamber face, 35")
            .addOtherStructurePart("Item Pipe Casing (any tier)", "Inner column connectors, 24")
            .addOtherStructurePart("Kanthal Frame Box", "Corner pillars, 16")
            .addEnergyHatch("1+", "Any Heat Proof Machine Casing", 1)
            .addMaintenanceHatch("1", "Any Heat Proof Machine Casing", 1)
            .addMufflerHatch("1", "Any Heat Proof Machine Casing", 1)
            .addInputAny("1+", "Any Heat Proof Machine Casing", 1)
            .addOutputAny("1+", "Any Heat Proof Machine Casing", 1)
            .toolTipFinisher("_Shusi_");
        return tt;
    }

    // ── Info display ─────────────────────────────────────────────────────────────

    @Override
    public String[] getInfoData() {
        String tierName = mSpecialTier >= 0 && mSpecialTier < TIER_NAMES.length ? TIER_NAMES[mSpecialTier] : "?";
        return new String[] {
            StatCollector.translateToLocal("GT5U.multiblock.Progress") + ": "
                + EnumChatFormatting.GREEN
                + mProgresstime / 20
                + EnumChatFormatting.RESET
                + " s / "
                + EnumChatFormatting.YELLOW
                + mMaxProgresstime / 20
                + EnumChatFormatting.RESET
                + " s",
            "Atmosphere: " + (machineMode == MACHINEMODE_INERT ? EnumChatFormatting.AQUA + "Inert (N₂/Ar)"
                : EnumChatFormatting.RED + "Oxidizing (O₂)"),
            mWaitingFor == null ? "Fluids: " + EnumChatFormatting.GREEN + "OK" + EnumChatFormatting.RESET
                : "Paused, waiting for: " + EnumChatFormatting.RED
                    + mWaitingFor.getLocalizedName()
                    + EnumChatFormatting.RESET,
            "DAF Tier: " + EnumChatFormatting.YELLOW + tierName + EnumChatFormatting.RESET,
            "Glass tier: " + EnumChatFormatting.AQUA
                + mGlassTier
                + EnumChatFormatting.RESET
                + " / Pipe tier: "
                + EnumChatFormatting.AQUA
                + mPipeCasingTier
                + EnumChatFormatting.RESET };
    }

    // ── Sound / flags ────────────────────────────────────────────────────────────

    @Override
    @SideOnly(Side.CLIENT)
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_EBF_LOOP;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    public boolean supportsInputSeparation() {
        return true;
    }

    @Override
    public boolean supportsSingleRecipeLocking() {
        return true;
    }

    @Override
    public boolean supportsVoidProtection() {
        return true;
    }

    @Override
    public int getMaxParallelRecipes() {
        return (PARALLELS * GTUtility.getTier(this.getMaxInputVoltage()));
    }

    public double getSpeedBonus() {
        return 1.0D / (1.0D + SPEED_INCREASE_TIER * mPipeCasingTier);
    }
}
