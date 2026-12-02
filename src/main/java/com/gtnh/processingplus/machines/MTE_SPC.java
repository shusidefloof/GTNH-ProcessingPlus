package com.gtnh.processingplus.machines;

import static com.gtnewhorizon.structurelib.structure.StructureUtility.ofBlock;
import static gregtech.api.enums.HatchElement.*;
import static gregtech.api.enums.Textures.BlockIcons.getCasingTextureForId;
import static gregtech.api.util.GTStructureUtility.buildHatchAdder;
import static gregtech.api.util.GTStructureUtility.chainAllGlasses;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.EnumSet;
import java.util.List;
import java.util.Map;

import net.minecraft.block.Block;
import net.minecraft.entity.player.EntityPlayer;
import net.minecraft.entity.player.EntityPlayerMP;
import net.minecraft.item.ItemStack;
import net.minecraft.nbt.NBTTagCompound;
import net.minecraft.tileentity.TileEntity;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.StatCollector;
import net.minecraft.world.World;
import net.minecraftforge.common.util.ForgeDirection;

import com.gtnewhorizon.structurelib.alignment.constructable.ISurvivalConstructable;
import com.gtnewhorizon.structurelib.structure.IStructureDefinition;
import com.gtnewhorizon.structurelib.structure.IStructureElement;
import com.gtnewhorizon.structurelib.structure.ISurvivalBuildEnvironment;
import com.gtnewhorizon.structurelib.structure.StructureDefinition;
import com.gtnh.processingplus.blocks.BlockGTNHPPCasings;
import com.gtnh.processingplus.blocks.GTNHPPBlocks;
import com.gtnh.processingplus.items.GTNHPPItems;
import com.gtnh.processingplus.machines.spc.MachineType;
import com.gtnh.processingplus.machines.spc.SPCModuleType;
import com.gtnh.processingplus.machines.spc.SPCRecipeData;
import com.gtnh.processingplus.machines.spc.StationEntry;
import com.gtnh.processingplus.recipes.GTNHPPRecipeMaps;
import com.gtnh.processingplus.recipes.PPRecipeHelper;

import cpw.mods.fml.common.registry.GameRegistry;
import cpw.mods.fml.relauncher.Side;
import cpw.mods.fml.relauncher.SideOnly;
import gregtech.api.GregTechAPI;
import gregtech.api.enums.GTValues;
import gregtech.api.enums.ItemList;
import gregtech.api.enums.SoundResource;
import gregtech.api.interfaces.ITexture;
import gregtech.api.interfaces.metatileentity.IMetaTileEntity;
import gregtech.api.interfaces.tileentity.IGregTechTileEntity;
import gregtech.api.logic.ProcessingLogic;
import gregtech.api.metatileentity.implementations.MTEBasicMachine;
import gregtech.api.metatileentity.implementations.MTEExtendedPowerMultiBlockBase;
import gregtech.api.recipe.RecipeMap;
import gregtech.api.recipe.check.CheckRecipeResult;
import gregtech.api.render.TextureFactory;
import gregtech.api.structure.error.StructureError;
import gregtech.api.util.GTRecipe;
import gregtech.api.util.MultiblockTooltipBuilder;
import gregtech.api.util.tooltip.TooltipHelper;

/**
 * Spectral Photolithography Chamber.
 *
 * Fixed 5×5×8 sealed process line: front cap (controller) + 6 station sections + back cap.
 * Each station section has a machine bay on both side walls (x=0 and x=4, process level).
 *
 * On structure check the SPC reads what GT single-block machine occupies each
 * station bay (type + voltage tier) and builds an ordered station list.
 * Recipes declare a required station sequence; mismatches produce waste output.
 *
 * Shape is intentionally isolated in getStructureDefinition() so it can be
 * redesigned without touching detection or recipe-matching logic.
 */
public class MTE_SPC extends MTEExtendedPowerMultiBlockBase<MTE_SPC> implements ISurvivalConstructable {

    // The Spectral Frame Casing's own texture (GT texture page 100), so hatches and the controller match it.
    private static final int CASING_INDEX = BlockGTNHPPCasings.textureIndex(BlockGTNHPPCasings.SPC_FRAME_CASING);
    public static final int MIN_STATIONS = 2;
    public static final int MAX_STATIONS = 6;

    private static final String PIECE_MAIN = "main";

    private static final int OFFSET_X = 2;
    private static final int OFFSET_Y = 2;

    private static ItemStack getScorchedBoard() {
        return GTNHPPItems.scorchedBoard(1);
    }

    private static class SPCProcessingLogic extends ProcessingLogic {

        GTRecipe getLastRecipe() {
            return lastRecipe;
        }
    }

    private static IStructureDefinition<MTE_SPC> STRUCTURE_DEFINITION = null;

    private int mStationCount = MIN_STATIONS;

    private int mGlassTier = 0;

    final List<StationEntry> mDetectedStations = new ArrayList<>();

    final EnumSet<SPCModuleType> mInstalledAdapters = EnumSet.noneOf(SPCModuleType.class);

    private final Map<SPCModuleType, MTE_SPCModuleBase<?>> mLinkedModules = new EnumMap<>(SPCModuleType.class);

    public MTE_SPC(int aID, String aName, String aNameRegional) {
        super(aID, aName, aNameRegional);
    }

    protected MTE_SPC(MTE_SPC prototype) {
        super(prototype.mName);
    }

    @Override
    public IMetaTileEntity newMetaEntity(IGregTechTileEntity aTileEntity) {
        return new MTE_SPC(this);
    }

    @Override
    public IStructureDefinition<MTE_SPC> getStructureDefinition() {
        if (STRUCTURE_DEFINITION == null) {
            STRUCTURE_DEFINITION = StructureDefinition.<MTE_SPC>builder()
                .addShape(
                    PIECE_MAIN,
                    // spotless:off
                    new String[][] {
                        { "KGDHK", "CAAAC", "CF~FC", "CAAAC", "KHDGK" },
                        { "KGDHK", "BAAAB", "MIJIN", "EAAAE", "KHDGK" },
                        { "KGDHK", "BAAAB", "MIJII", "EAAAE", "KHDGK" },
                        { "KGDHK", "BAAAB", "MIJII", "EAAAE", "KHDGK" },
                        { "KGDHK", "BAAAB", "MIJII", "EAAAE", "KHDGK" },
                        { "KGDHK", "BAAAB", "MIJII", "EAAAE", "KHDGK" },
                        { "KGDHK", "BAAAB", "MIJIN", "EAAAE", "KHDGK" },
                        { "KGDHK", "CAAAC", "CFKFC", "CAAAC", "KHDGK" }, })
                    // spotless:on
                .addElement(
                    'K',
                    buildHatchAdder(MTE_SPC.class)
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
                        .buildAndChain(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.SPC_FRAME_CASING))
                .addElement('A', chainAllGlasses(-1, (t, tier) -> t.mGlassTier = tier, t -> t.mGlassTier))
                .addElement('B', ofBlock(GameRegistry.findBlock("gregtech", "gt.blockcasings"), 3))
                .addElement('C', ofBlock(GameRegistry.findBlock("gregtech", "gt.blockcasings2"), 13))
                .addElement('D', ofBlock(GameRegistry.findBlock("gregtech", "gt.blockcasings3"), 10))
                .addElement('E', ofBlock(GameRegistry.findBlock("gregtech", "gt.blockframes"), 306))
                .addElement('F', ofBlock(GameRegistry.findBlock("gregtech", "gt.blockframes"), 334))
                .addElement('G', ofBlock(GregTechAPI.sBlockMetal1, 14)) // Block of Blue Steel
                .addElement('H', ofBlock(GregTechAPI.sBlockMetal6, 2)) // Block of Red Steel
                .addElement('I', ofBlock(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.SPC_CASING))
                .addElement('J', ofBlock(GTNHPPBlocks.CASINGS, BlockGTNHPPCasings.SPC_BEAM_CASING))
                .addElement('M', stationBayElement())
                .addElement('N', adapterBayElement())
                .build();
        }
        return STRUCTURE_DEFINITION;
    }

    @Override
    public void checkMachine(IGregTechTileEntity aBaseMetaTileEntity, ItemStack aStack, List<StructureError> errors) {
        mDetectedStations.clear();
        mInstalledAdapters.clear();
        mGlassTier = -1;
        if (!checkPiece(PIECE_MAIN, OFFSET_X, OFFSET_Y, 0, errors)) return;
        mStationCount = mDetectedStations.size();
        checkOneMaintenanceHatch(errors);
        checkHasEnergyHatch(errors);
        checkHasMufflerHatch(errors);
        checkHasInputBus(errors);
        checkHasOutputBus(errors);
        if (PPRecipeHelper.recipeMapHasFluidInputs(getRecipeMap())) checkHasInputHatch(errors);
        if (PPRecipeHelper.recipeMapHasFluidOutputs(getRecipeMap())) checkHasOutputHatch(errors);
    }

    @Override
    public long getMaxInputVoltage() {
        long fromHatches = super.getMaxInputVoltage();
        if (mGlassTier > 0 && mGlassTier < GTValues.V.length) {
            return Math.min(fromHatches, GTValues.V[mGlassTier]);
        }
        return fromHatches;
    }

    @Override
    public void construct(ItemStack stackSize, boolean hintsOnly) {
        buildPiece(PIECE_MAIN, stackSize, hintsOnly, OFFSET_X, OFFSET_Y, 0);
    }

    @Override
    public int survivalConstruct(ItemStack stackSize, int elementBudget, ISurvivalBuildEnvironment env) {
        if (mMachine) return -1;
        return survivalBuildPiece(PIECE_MAIN, stackSize, OFFSET_X, OFFSET_Y, 0, elementBudget, env, false, true);
    }

    private static IStructureElement<MTE_SPC> stationBayElement() {
        return new IStructureElement<MTE_SPC>() {

            @Override
            public boolean check(MTE_SPC t, World world, int x, int y, int z) {
                StationEntry entry = detectMachine(world, x, y, z);
                if (entry == null) return false;
                t.mDetectedStations.add(entry);
                return true;
            }

            @Override
            public boolean spawnHint(MTE_SPC t, World world, int x, int y, int z, ItemStack trigger) {
                return true;
            }

            @Override
            public boolean placeBlock(MTE_SPC t, World world, int x, int y, int z, ItemStack trigger) {
                return false; // player places their own machine
            }
        };
    }

    private static IStructureElement<MTE_SPC> adapterBayElement() {
        return new IStructureElement<MTE_SPC>() {

            @Override
            public boolean check(MTE_SPC t, World world, int x, int y, int z) {
                Block block = world.getBlock(x, y, z);
                if (block == GTNHPPBlocks.CASINGS) {
                    int meta = world.getBlockMetadata(x, y, z);
                    if (meta == BlockGTNHPPCasings.BIO_ADAPTER) {
                        t.mInstalledAdapters.add(SPCModuleType.BIO);
                    } else if (meta == BlockGTNHPPCasings.CRYO_ADAPTER) {
                        t.mInstalledAdapters.add(SPCModuleType.CRYO);
                    } else if (meta == BlockGTNHPPCasings.QUANTUM_ADAPTER) {
                        t.mInstalledAdapters.add(SPCModuleType.QUANTUM);
                    }
                    return true;
                }
                return world.isAirBlock(x, y, z);
            }

            @Override
            public boolean spawnHint(MTE_SPC t, World world, int x, int y, int z, ItemStack trigger) {
                return true;
            }

            @Override
            public boolean placeBlock(MTE_SPC t, World world, int x, int y, int z, ItemStack trigger) {
                return false;
            }
        };
    }

    private static StationEntry detectMachine(World world, int x, int y, int z) {
        TileEntity te = world.getTileEntity(x, y, z);
        if (te instanceof IGregTechTileEntity) {
            IGregTechTileEntity igte = (IGregTechTileEntity) te;
            IMetaTileEntity mte = igte.getMetaTileEntity();
            if (mte instanceof MTEBasicMachine) {
                MachineType type = MachineType.detect(mte);
                int tier = (int) ((MTEBasicMachine) mte).getInputTier();
                return new StationEntry(type, tier);
            }
        }
        Block block = world.getBlock(x, y, z);
        if (world.isAirBlock(x, y, z) || block == GTNHPPBlocks.CASINGS) {
            return StationEntry.EMPTY;
        }
        return null;
    }

    public boolean matchesSequence(MachineType[] requiredTypes, int[] requiredMinTiers) {
        if (requiredTypes.length != requiredMinTiers.length) return false;
        if (mDetectedStations.size() < requiredTypes.length) return false;
        for (int i = 0; i < requiredTypes.length; i++) {
            if (!mDetectedStations.get(i)
                .matches(requiredTypes[i], requiredMinTiers[i])) return false;
        }
        return true;
    }

    public boolean isModuleSatisfied(SPCModuleType type) {
        if (type == null) return true;
        return mInstalledAdapters.contains(type) && hasModule(type);
    }

    public void registerLinkedModule(MTE_SPCModuleBase<?> module) {
        mLinkedModules.put(module.getModuleType(), module);
    }

    public void unregisterLinkedModule(MTE_SPCModuleBase<?> module) {
        mLinkedModules.remove(module.getModuleType(), module);
    }

    public boolean hasModule(SPCModuleType type) {
        MTE_SPCModuleBase<?> module = mLinkedModules.get(type);
        return module != null && module.isModuleActive();
    }

    @Override
    public void onLeftclick(IGregTechTileEntity aBaseMetaTileEntity, EntityPlayer aPlayer) {
        if (aPlayer instanceof EntityPlayerMP) {
            ItemStack stick = aPlayer.inventory.getCurrentItem();
            if (ItemList.Tool_DataStick.isStackEqual(stick, false, true)) {
                NBTTagCompound tag = new NBTTagCompound();
                tag.setString("type", "SPCUpgrade");
                tag.setInteger("x", aBaseMetaTileEntity.getXCoord());
                tag.setInteger("y", aBaseMetaTileEntity.getYCoord());
                tag.setInteger("z", aBaseMetaTileEntity.getZCoord());
                stick.stackTagCompound = tag;
                stick.setStackDisplayName("SPC Link Data");
                return;
            }
        }
        super.onLeftclick(aBaseMetaTileEntity, aPlayer);
    }

    @Override
    public void saveNBTData(NBTTagCompound aNBT) {
        super.saveNBTData(aNBT);
        aNBT.setInteger("spcStationCount", mStationCount);
        aNBT.setInteger("spcGlassTier", mGlassTier);
    }

    @Override
    public void loadNBTData(NBTTagCompound aNBT) {
        super.loadNBTData(aNBT);
        mStationCount = aNBT.hasKey("spcStationCount")
            ? Math.max(MIN_STATIONS, Math.min(MAX_STATIONS, aNBT.getInteger("spcStationCount")))
            : MIN_STATIONS;
        mGlassTier = aNBT.hasKey("spcGlassTier") ? aNBT.getInteger("spcGlassTier") : 0;
    }

    @Override
    public RecipeMap<?> getRecipeMap() {
        return GTNHPPRecipeMaps.sSPCRecipes;
    }

    @Override
    protected ProcessingLogic createProcessingLogic() {
        return new SPCProcessingLogic();
    }

    /**
     * After the base logic finds a recipe and sets outputs, we validate the station sequence
     * and either replace outputs with a scorched board (wrong sequence / tier too low)
     * or scale outputs + reduce duration based on tier excess (correct sequence with better machines).
     *
     * parallels = 2 ^ minExcessTier, capped at 64
     * flat +1 added to every output stack when minExcess >= 1
     */

    @Override
    public CheckRecipeResult checkProcessing() {
        CheckRecipeResult result = super.checkProcessing();
        if (!result.wasSuccessful()) return result;

        GTRecipe recipe = ((SPCProcessingLogic) processingLogic).getLastRecipe();
        if (recipe == null) return result;

        SPCRecipeData data = SPCRecipeData.get(recipe);
        if (data == null) return result;

        // scorched board if the required module isn't routed in + linked + running.
        if (!isModuleSatisfied(data.requiredModule)) {
            mOutputItems = new ItemStack[] { getScorchedBoard() };
            mOutputFluids = new net.minecraftforge.fluids.FluidStack[0];
            return result;
        }

        int minExcess = data.validateAndGetMinExcess(mDetectedStations);

        if (minExcess < 0) {
            // Wrong machine type or tier too low -> scorched board
            mOutputItems = new ItemStack[] { getScorchedBoard() };
            mOutputFluids = new net.minecraftforge.fluids.FluidStack[0];
            return result;
        }

        // If any glass-capped tier falls below the recipe minimum, produce a scorched board
        // the glass is too low-tier for this recipe regardless of the machines installed.
        if (mGlassTier > 0) {
            int glassCappedExcess = Integer.MAX_VALUE;
            for (int i = 0; i < data.stationTypes.length; i++) {
                int effectiveTier = Math.min(mDetectedStations.get(i).tier, mGlassTier);
                int excess = effectiveTier - data.stationMinTiers[i];
                if (excess < 0) {
                    mOutputItems = new ItemStack[] { getScorchedBoard() };
                    mOutputFluids = new net.minecraftforge.fluids.FluidStack[0];
                    return result;
                }
                glassCappedExcess = Math.min(glassCappedExcess, excess);
            }
            if (glassCappedExcess != Integer.MAX_VALUE) {
                minExcess = glassCappedExcess;
            }
        }

        if (minExcess == 0) return result; // exactly at minimum, no bonus

        // Apply parallel scaling: 2^minExcess, capped at 64
        int parallels = Math.min(1 << minExcess, 64);

        if (mOutputItems != null) {
            for (ItemStack s : mOutputItems) {
                if (s == null) continue;
                // No cap at the max stack size: GT ejects and saves stacks over 64 fine, and capping here deleted
                // the extra boards (e.g. 2 outputs x 64 parallels = 129 got cut to 64).
                s.stackSize = s.stackSize * parallels + 1;
            }
        }
        if (mOutputFluids != null) {
            for (net.minecraftforge.fluids.FluidStack f : mOutputFluids) {
                if (f != null) f.amount *= parallels;
            }
        }
        mMaxProgresstime = Math.max(20, mMaxProgresstime / parallels);

        return result;
    }

    @Override
    public ITexture[] getTexture(IGregTechTileEntity aBaseMetaTileEntity, ForgeDirection side, ForgeDirection aFacing,
        int colorIndex, boolean aActive, boolean redstoneLevel) {
        if (side == aFacing) {
            if (aActive) return new ITexture[] { getCasingTextureForId(CASING_INDEX), TextureFactory.builder()
                .addIcon(PPTextures.SPC_FRONT_ACTIVE)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(PPTextures.SPC_FRONT_ACTIVE_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
            return new ITexture[] { getCasingTextureForId(CASING_INDEX), TextureFactory.builder()
                .addIcon(PPTextures.SPC_FRONT)
                .extFacing()
                .build(),
                TextureFactory.builder()
                    .addIcon(PPTextures.SPC_FRONT_GLOW)
                    .extFacing()
                    .glow()
                    .build() };
        }
        return new ITexture[] { getCasingTextureForId(CASING_INDEX) };
    }

    @Override
    protected MultiblockTooltipBuilder createTooltip() {
        MultiblockTooltipBuilder tt = new MultiblockTooltipBuilder();
        tt.addMachineType("Photolithography Chamber, SPC")
            .addInfo(
                TooltipHelper.coloredText("6", EnumChatFormatting.YELLOW) + " main station bays (left wall) and "
                    + TooltipHelper.coloredText("2", EnumChatFormatting.YELLOW)
                    + " support bays (right wall)")
            .addInfo(
                "Place GT singleblock machines in the main bays, their types and minimum tiers are matched to the recipe front to back")
            .addInfo(
                "Each machine " + TooltipHelper.coloredText("n", EnumChatFormatting.YELLOW)
                    + " tiers above the minimum grants "
                    + TooltipHelper.parallelText("2^n")
                    + " Parallels (max "
                    + TooltipHelper.parallelText(64)
                    + ")")
            .addInfo(
                "A wrong sequence produces "
                    + TooltipHelper.coloredText("Scorched Circuit Boards", EnumChatFormatting.DARK_RED)
                    + " instead of the recipe output")
            .addInfo(
                "High-tier boards need an upgrade module, linked with a data stick and routed in through its Adapter in a support bay")
            .addGlassEnergyLimitInfo()
            .addInfo("The parallel bonus is also capped by the glass tier")
            .addInfo(EnumChatFormatting.DARK_RED + "Machines above the glass tier produce Scorched Circuit Boards")
            .addSupportAny()
            .beginStructureBlock(5, 5, 8, true)
            .addController("Front center, 3rd layer")
            .addCasing("33", "Spectral Frame Casing (corner edges and back center, hatches go here)", false)
            .addCasing("16", "Spectral Isolation Casing", false)
            .addCasing("6", "Photonic Alignment Casing", false)
            .addOtherStructurePart("BartWorks Glass (any tier)", "Viewport bands, both levels")
            .addOtherStructurePart("Block of Blue Steel / Block of Red Steel", "Top and bottom faces, 16 each")
            .addOtherStructurePart("Grate Machine Casing", "Top and bottom center lines")
            .addOtherStructurePart("HV Machine Casing / Stainless Steel Frame Box", "Station section side bands")
            .addOtherStructurePart("Steel Pipe Casing / Black Steel Frame Box", "Front and back caps")
            .addOtherStructurePart("GT Singleblock Machines", "Left-wall bays x 6 (process sequence)")
            .addOtherStructurePart("Upgrade Adapters", "Right-wall bays x 2 (route in linked modules)")
            .addEnergyHatch("1+", "Any Spectral Frame Casing", 1)
            .addMaintenanceHatch("1", "Any Spectral Frame Casing", 1)
            .addMufflerHatch("1", "Any Spectral Frame Casing", 1)
            .addInputAny("1+", "Any Spectral Frame Casing", 1)
            .addOutputAny("1+", "Any Spectral Frame Casing", 1)
            .toolTipFinisher("_Shusi_");
        return tt;
    }

    @Override
    public String[] getInfoData() {
        String progress = StatCollector.translateToLocal("GT5U.multiblock.Progress") + ": "
            + EnumChatFormatting.GREEN
            + mProgresstime / 20
            + EnumChatFormatting.RESET
            + " s / "
            + EnumChatFormatting.YELLOW
            + mMaxProgresstime / 20
            + EnumChatFormatting.RESET
            + " s";

        String glassTierName = mGlassTier > 0 && mGlassTier < GTValues.VN.length ? GTValues.VN[mGlassTier] : "none";
        String[] lines = new String[3 + mDetectedStations.size() + 1];
        lines[0] = progress;
        lines[1] = EnumChatFormatting.AQUA + "Stations: " + EnumChatFormatting.WHITE + mStationCount;
        lines[2] = EnumChatFormatting.AQUA + "Glass tier: "
            + EnumChatFormatting.WHITE
            + glassTierName
            + EnumChatFormatting.GRAY
            + " (energy cap: "
            + (mGlassTier > 0 && mGlassTier < GTValues.V.length ? GTValues.V[mGlassTier] + " EU/t" : "none")
            + ")";
        for (int i = 0; i < mDetectedStations.size(); i++) {
            lines[3 + i] = EnumChatFormatting.GRAY + "  ["
                + (i + 1)
                + "] "
                + EnumChatFormatting.WHITE
                + mDetectedStations.get(i)
                    .toString();
        }
        StringBuilder adapters = new StringBuilder(EnumChatFormatting.GRAY + "  Adapters: " + EnumChatFormatting.WHITE);
        if (mInstalledAdapters.isEmpty()) {
            adapters.append("none");
        } else {
            boolean first = true;
            for (SPCModuleType type : mInstalledAdapters) {
                if (!first) adapters.append(EnumChatFormatting.GRAY + ", " + EnumChatFormatting.WHITE);
                adapters.append(type.name())
                    .append(
                        hasModule(type) ? EnumChatFormatting.GREEN + " (linked)"
                            : EnumChatFormatting.RED + " (no module)");
                first = false;
            }
        }
        lines[3 + mDetectedStations.size()] = adapters.toString();
        return lines;
    }

    @Override
    @SideOnly(Side.CLIENT)
    protected SoundResource getActivitySoundLoop() {
        return SoundResource.GT_MACHINES_MULTI_PRECISE_LOOP;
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
