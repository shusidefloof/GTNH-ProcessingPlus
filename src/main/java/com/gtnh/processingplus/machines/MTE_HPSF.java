package com.gtnh.processingplus.machines;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_ACTIVE;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_ACTIVE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_GLOW;
import static gregtech.api.enums.Textures.BlockIcons.getCasingTextureForId;
import static gregtech.api.util.GTStructureUtility.*;

import java.util.List;

import javax.annotation.Nonnull;

import net.minecraft.item.ItemStack;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnh.processingplus.blocks.BlockGTNHPPCasings;
import com.gtnh.processingplus.blocks.GTNHPPBlocks;
import com.gtnh.processingplus.recipes.GTNHPPRecipeMaps;
import com.gtnh.processingplus.recipes.PPRecipeHelper;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.enums.HeatingCoilLevel;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.Materials;
import gregtech.api.enums.SoundResource;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.recipe.check.CheckRecipeResultRegistry;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.structure.error.StructureErrors;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.GTUtility;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.OverclockCalculator;
import gregtech.api.util.tooltip.TooltipHelper;
import gregtech.common.misc.GTStructureChannels;

public class MTE_HPSF extends MTEExtendedPowerMultiBlockBase<MTE_HPSF> implements ISurvivalConstructable {

    private static final int CASING_INDEX = BlockGTNHPPCasings.textureIndex(BlockGTNHPPCasings.HPSF_CASING);
    private static final String STRUCTURE_PIECE_MAIN = "main";
    private static final int OFFSET_X = 15;
    private static final int OFFSET_Y = 5;
    private static final int OFFSET_Z = 4;
    private int mGlassTier = 0;

    private static IStructureDefinition<MTE_HPSF> STRUCTURE_DEFINITION = null;

    private HeatingCoilLevel mCoilLevel = HeatingCoilLevel.None;
    private int mHeatingCapacity = 0;
    private int mPipeCasingTier = -1;

    public MTE_HPSF(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    protected MTE_HPSF(MTE_HPSF prototype) {
        super(prototype.mName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTE_HPSF(this);
    }

    @Override
    public IStructureDefinition<MTE_HPSF> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTE_HPSF>builder()
                .addShape(
                    STRUCTURE_PIECE_MAIN,
                    new String[][] {
                        { "                   ", "    CCC            ", "   CAAAC           ", "   CAAAC           ",
                            "   CAAAC           ", "    CCC            ", "                   ",
                            " BBBBBBBBB         " },
                        { "    III            ", "   I   I           ", "  I     I          ", " GI     IG         ",
                            " GI     IG         ", " GGI   IGG         ", " G  III  G         ",
                            "BBBBBBBBBBB        " },
                        { "    JIJ            ", "   H   H           ", "  J     J          ", "  I     I          ",
                            "  J     J          ", "   H   H           ", "    JIJ            ",
                            "BBBBBBBBBBB        " },
                        { "    JIJ            ", "   HE EH           ", "  JE   EJ          ", "  I     I          ",
                            "  JE   EJ          ", "   HE EH           ", "    JIJ            ",
                            "BBBBBBBBBBB   BBB  " },
                        { "     I             ", "   IEEEI           ", "   E   E           ", "  IE   EI     FFF  ",
                            "  GE   EG     CCC  ", "  GIEEEIG     C~C  ", "  G  I  G     CCC  ",
                            "BBBBBBBBBBB  BBBBB " },
                        { "     I             ", "    EGE            ", "   E   E      FFF  ", "  IG   GI    F   F ",
                            "   E   E     A   A ", "    EGE      A   A ", "     I       C   C ",
                            "BBBBBBBBBBB BBBBBBB" },
                        { "        DDDDDDD    ", "    IIIDDD   DDD   ", "   I   ID     FDF  ", "   I   I     F D F ",
                            "   I   I     C D C ", "    III      C D C ", "             C D C ",
                            "BBBBBBBBBBB BBBBBBB" },
                        { "     I             ", "    EGE            ", "   E   E      FFF  ", "  IG   GI    F   F ",
                            "   E   E     A   A ", "    EGE      A   A ", "     I       C   C ",
                            "BBBBBBBBBBB BBBBBBB" },
                        { "     I             ", "   IEEEI           ", "   E   E           ", "  IE   EI     FFF  ",
                            "  GE   EG     CCC  ", "  GIEEEIG     CCC  ", "  G  IH G     CCC  ",
                            "BBBBBBBBBBB  BBBBB " },
                        { "    JIJ            ", "   HE EH           ", "  JE   EJ          ", "  I     I          ",
                            "  JE   EJ          ", "   HE EH           ", "    JIJ            ",
                            "BBBBBBBBBBB   BBB  " },
                        { "    JIJ            ", "   H   H           ", "  J     J          ", "  I     I          ",
                            "  J     J          ", "   H   H           ", "    JIJ            ",
                            "BBBBBBBBBBB        " },
                        { "    III            ", "   I   I           ", "  I     I          ", " GI     IG         ",
                            " GI     IG         ", " GGI   IGG         ", " G  III  G         ",
                            "BBBBBBBBBBB        " },
                        { "                   ", "    CCC            ", "   CAAAC           ", "   CAAAC           ",
                            "   CAAAC           ", "    CCC            ", "                   ",
                            " BBBBBBBBB         " }, })
                .addElement('A', chainAllGlasses(-1, (t, tier) -> t.mGlassTier = tier, t -> t.mGlassTier))
                // GT Reinforced Concrete: GTNH 2.9.2 turns IC2 Reinforced Stone into this block, so the IC2 one never
                // matches.
                .addElement(
                    'B',
                    ofBlock(
                        ItemList.Block_ReinforcedConcrete.getBlock(),
                        ItemList.Block_ReinforcedConcrete.get(1)
                            .getItemDamage()))
                .addElement(
                    'C',
                    buildHatchAdder(MTE_HPSF.class)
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
                        .buildAndChain(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.HPSF_CASING))
                .addElement(
                    'D',
                    chainItemPipeCasings(
                        -1,
                        (machine, tier) -> machine.mPipeCasingTier = tier,
                        machine -> machine.mPipeCasingTier))
                .addElement(
                    'E',
                    GTStructureChannels.HEATING_COIL
                        .use(activeCoils(ofCoil(MTE_HPSF::setCoilLevel, MTE_HPSF::getCoilLevel))))
                .addElement(
                    'F',
                    buildHatchAdder(MTE_HPSF.class)
                        .atLeast(Energy, InputBus, InputHatch, OutputBus, OutputHatch, Maintenance, Muffler)
                        .casingIndex(CASING_INDEX)
                        .hint(1)
                        .buildAndChain(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.HPSF_CASING))
                .addElement('G', ofBlock(GameRegistry.findBlock("gregtech", "gt.blockframes"), 334))
                .addElement('H', ofBlock(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.HPSF_CASING))
                .addElement(
                    'I',
                    buildHatchAdder(MTE_HPSF.class)
                        .atLeast(Energy, InputBus, InputHatch, OutputBus, OutputHatch, Maintenance, Muffler)
                        .casingIndex(CASING_INDEX)
                        .hint(1)
                        .buildAndChain(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.PRESSURE_VESSEL_RING_CASING))
                .addElement('J', ofBlock(GameRegistry.findBlock("gregtech", "gt.blockcasings3"), 10))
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
        mHeatingCapacity = 0;
        mPipeCasingTier = -1;
        mGlassTier = -1;
        setCoilLevel(HeatingCoilLevel.None);

        if (!checkPiece(STRUCTURE_PIECE_MAIN, OFFSET_X, OFFSET_Y, OFFSET_Z, errors)) return;

        if (mGlassTier <= 0) {
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.hpsf_missing_glass"));
        }

        if (getCoilLevel() == HeatingCoilLevel.None)
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.hpsf_missing_coil"));

        if (mPipeCasingTier == -1)
            errors.add(StructureErrors.of("GT5U.gui.text.structure_error.hpsf_missing_pipe_casing"));

        checkOneMaintenanceHatch(errors);
        checkHasEnergyHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
        if (PPRecipeHelper.recipeMapHasFluidInputs(getRecipeMap())) checkHasInputHatch(errors);
        if (PPRecipeHelper.recipeMapHasFluidOutputs(getRecipeMap())) checkHasOutputHatch(errors);

        if (!errors.isEmpty()) return;

        mHeatingCapacity = (int) getCoilLevel().getHeat() + 100 * (GTUtility.getTier(getMaxInputVoltage()) - 2);
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return GTNHPPRecipeMaps.sHPSFRecipes;
    }

    @Override
    public int getMaxParallelRecipes() {
        return mPipeCasingTier > 0 ? (int) Math.pow(2, mPipeCasingTier - 1) : 1;
    }

    @Override
    public boolean supportsBatchMode() {
        return true;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new ProcessingLogic() {

            @Nonnull
            @Override
            protected OverclockCalculator createOverclockCalculator(@Nonnull GTRecipe recipe) {
                return super.createOverclockCalculator(recipe).setRecipeHeat(recipe.mSpecialValue)
                    .setMachineHeat(mHeatingCapacity)
                    .setHeatOC(true)
                    .setHeatDiscount(true);
            }

            @Override
            protected @Nonnull CheckRecipeResult validateRecipe(@Nonnull GTRecipe recipe) {
                return recipe.mSpecialValue <= mHeatingCapacity ? CheckRecipeResultRegistry.SUCCESSFUL
                    : CheckRecipeResultRegistry.insufficientHeat(recipe.mSpecialValue);
            }
        }.setMaxParallelSupplier(this::getMaxParallelRecipes);
    }

    /** Inert gas (N₂ or Argon) drained from an input hatch each tick while sintering. */
    private static final int INERT_UPKEEP = 2;

    @Override
    public boolean onRunningTick(ItemStack aStack) {
        if (!super.onRunningTick(aStack)) return false;
        return depleteInput(Materials.Nitrogen.getGas(INERT_UPKEEP))
            || depleteInput(Materials.Argon.getGas(INERT_UPKEEP));
    }

    public HeatingCoilLevel getCoilLevel() {
        return mCoilLevel;
    }

    public void setCoilLevel(HeatingCoilLevel level) {
        mCoilLevel = level;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        if (side == aFacing) {
            if (aActive) return new ITexture[] { getCasingTextureForId(CASING_INDEX), TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_ACTIVE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_ACTIVE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] { getCasingTextureForId(CASING_INDEX), TextureFactory.builder()
                .addIcon(OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(OVERLAY_FRONT_ELECTRIC_BLAST_FURNACE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { getCasingTextureForId(CASING_INDEX) };
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType("Sintering Furnace, HPSF")
            .addInfo(TooltipHelper.parallelText("2^(Pipe Casing Tier - 1)") + " Parallels")
            .addInfo("The pipe casing tier is set by the Item Pipe Casing in the control chamber")
            .pipe(PPTooltips::addHeatInfo)
            .addInfo(
                EnumChatFormatting.RED + "Some recipes consume Nitrogen every cycle"
                    + EnumChatFormatting.GRAY
                    + ", keep a continuous supply connected")
            .addSupportAny()
            .beginStructureBlock(19, 8, 13, true)
            .addController("Center of the 3x3 face on the control chamber")
            .addCasing("88", "Hardened Pressure Vessel Casing", false)
            .addCasing("84", "Pressure Vessel Ring Casing", false)
            .addCasing("56", "Heating Coil", true)
            .addCasing("32", "Grate Machine Casing", false)
            .addOtherStructurePart("Item Pipe Casing (any tier)", "Inner column connectors, 19")
            .addOtherStructurePart("Black Steel Frame Box", "Structural ring support, 40")
            .addOtherStructurePart("BartWorks Glass (any tier)", "Viewport end caps, 26")
            .addOtherStructurePart("Reinforced Concrete", "Base layer, 176")
            .addEnergyHatch("1+", "Hardened pressure vessel or pressure vessel ring casing", 1)
            .addMaintenanceHatch("1", "Hardened pressure vessel or pressure vessel ring casing", 1)
            .addMufflerHatch("1", "Hardened pressure vessel or pressure vessel ring casing", 1)
            .addInputAny("1+", "Hardened pressure vessel or pressure vessel ring casing", 1)
            .addOutputAny("1+", "Hardened pressure vessel or pressure vessel ring casing", 1)
            .toolTipFinisher("_Shusi_");
        return tt;
    }

    @Override
    public String[] getInfoData() {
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
            "Heat Capacity: " + EnumChatFormatting.RED + mHeatingCapacity + EnumChatFormatting.RESET + " K",
            "Coil Tier: " + EnumChatFormatting.YELLOW
                + (mCoilLevel != null ? mCoilLevel.name() : "None")
                + EnumChatFormatting.RESET,
            "Pipe Casing Tier: " + EnumChatFormatting.AQUA
                + (mPipeCasingTier > 0 ? mPipeCasingTier : "None")
                + EnumChatFormatting.RESET,
            "Max Parallels: " + EnumChatFormatting.AQUA + getMaxParallelRecipes() + EnumChatFormatting.RESET };
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_EBF_LOOP;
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
}
