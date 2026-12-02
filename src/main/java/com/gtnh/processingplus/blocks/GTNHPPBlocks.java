package com.gtnh.processingplus.blocks;

import com.gtnh.processingplus.machines.MTE_AAR;
import com.gtnh.processingplus.machines.MTE_BOF;
import com.gtnh.processingplus.machines.MTE_CAC;
import com.gtnh.processingplus.machines.MTE_CIDC;
import com.gtnh.processingplus.machines.MTE_CRV;
import com.gtnh.processingplus.machines.MTE_CSC;
import com.gtnh.processingplus.machines.MTE_CSTR;
import com.gtnh.processingplus.machines.MTE_DAF;
import com.gtnh.processingplus.machines.MTE_HPR;
import com.gtnh.processingplus.machines.MTE_HPSF;
import com.gtnh.processingplus.machines.MTE_HTRF;
import com.gtnh.processingplus.machines.MTE_PCV;
import com.gtnh.processingplus.machines.MTE_RTG;
import com.gtnh.processingplus.machines.MTE_SCD;
import com.gtnh.processingplus.machines.MTE_SPC;
import com.gtnh.processingplus.machines.MTE_SPCBioModule;
import com.gtnh.processingplus.machines.MTE_SPCCryoModule;
import com.gtnh.processingplus.machines.MTE_SPCQuantumModule;
import com.gtnh.processingplus.machines.MTE_SPU;
import com.gtnh.processingplus.materials.PrPMaterials;
import com.gtnh.processingplus.materials.WerkstoffCableLoader;

import cpw.mods.fml.common.registry.GameRegistry;
import gregtech.api.enums.TierEU;

public class GTNHPPBlocks {

    public static BlockGTNHPPCasings CASINGS;

    /** Controller instances: kept so its crafting recipe can reference the item stack. */
    public static MTE_BOF BOF;
    public static MTE_CSC CSC;
    public static MTE_SPC SPC;
    public static MTE_HPSF HPSF;
    public static MTE_HTRF HTRF;
    public static MTE_CRV CRV;
    public static MTE_PCV PCV;
    public static MTE_CAC CAC;
    public static MTE_RTG RTG;
    public static MTE_CIDC CIDC;
    public static MTE_HPR HPR;
    public static MTE_SCD SCD;
    public static MTE_SPU SPU;
    public static MTE_DAF DAF;
    public static MTE_CSTR CSTR;
    public static MTE_AAR AAR;
    public static MTE_SPCBioModule SPC_BIO_MODULE;
    public static MTE_SPCCryoModule SPC_CRYO_MODULE;
    public static MTE_SPCQuantumModule SPC_QUANTUM_MODULE;

    // Reserved MTE IDs for the four not-yet-built multiblocks. The design doc's values
    // (CIDC 31511, HPR 31512, SPU 31513, CRC 31514) are ALREADY taken by HPSF and the three SPC
    // modules: use these instead. They sit in the unused 31500-31504 gap, below every live machine
    // and clear of the cable loader (id() starts at 31529). Do NOT use 31511-31514.
    public static final int CIDC_ID = 31500;
    public static final int HPR_ID = 31501;
    public static final int SPU_ID = 31502;
    public static final int CRC_ID = 31503;

    // SCD sits in the gap between CAC (31516) and the first cable-loader ID (31529).
    // WerkstoffCableLoader.register() uses startId+0..startId+11, and id() returns 31529 on its
    // first call: so 31517 is free.
    public static final int SCD_ID = 31517;

    // DAF sits right after SCD, still within the 31518-31528 gap before cable loaders.
    public static final int DAF_ID = 31518;

    // CSTR sits right after DAF, still within the 31519-31528 gap before cable loaders.
    public static final int CSTR_ID = 31519;

    private static final int OFFSET = 31_517;
    private static int nextId = OFFSET;

    /** Call from CommonProxy.preInit: registers block before item/machine init. */
    public static void registerBlocks() {
        CASINGS = new BlockGTNHPPCasings();
        GameRegistry.registerBlock(CASINGS, ItemBlockGTNHPPCasings.class, "gtnhpp_casings");
    }

    /**
     * Call from CommonProxy.init: GT5U machine registration MUST happen in the FML init phase, not preInit.
     * IDs 31500 to 31507 are chosen to avoid conflicts with the merged GT5U MetaTileEntityIDs enum.
     */
    public static void registerMachines() {
        AAR = new MTE_AAR(31505, "gtnhpp.aar", "Ammonia Atmosphere Reactor");
        AAR.getStackForm(1);
        CRV = new MTE_CRV(31507, "gtnhpp.crv", "Ceramic Reaction Vessel");
        CRV.getStackForm(1);
        PCV = new MTE_PCV(31506, "gtnhpp.pcv", "Polycondensation Vessel");
        PCV.getStackForm(1);
        SPC = new MTE_SPC(31508, "gtnhpp.spc", "Spectral Photolithography Chamber");
        SPC.getStackForm(1);
        CSC = new MTE_CSC(31509, "gtnhpp.csc", "Cryogenic Separation Column");
        CSC.getStackForm(1);
        BOF = new MTE_BOF(31510, "gtnhpp.bof", "Basic Oxygen Furnace");
        BOF.getStackForm(1);
        HPSF = new MTE_HPSF(31511, "gtnhpp.hpsf", "High Pressure Sintering Furnace");
        HPSF.getStackForm(1);
        SPC_BIO_MODULE = new MTE_SPCBioModule(31512, "gtnhpp.spc_bio_module", "Bio-Lithography Module");
        SPC_BIO_MODULE.getStackForm(1);
        SPC_CRYO_MODULE = new MTE_SPCCryoModule(31513, "gtnhpp.spc_cryo_module", "Cryo-Stabilization Module");
        SPC_CRYO_MODULE.getStackForm(1);
        SPC_QUANTUM_MODULE = new MTE_SPCQuantumModule(31514, "gtnhpp.spc_quantum_module", "Quantum Alignment Module");
        SPC_QUANTUM_MODULE.getStackForm(1);
        HTRF = new MTE_HTRF(31515, "gtnhpp.htrf", "High Temperature Reaction Furnace");
        HTRF.getStackForm(1);
        CAC = new MTE_CAC(31516, "gtnhpp.cac", "Cryogenic Annealing Cryostat");
        CAC.getStackForm(1);
        SCD = new MTE_SCD(SCD_ID, "gtnhpp.scd", "Supercritical Dryer");
        SCD.getStackForm(1);
        RTG = new MTE_RTG(31504, "gtnhpp.rtg", "Radioisotope Thermoelectric Generator");
        RTG.getStackForm(1);
        CIDC = new MTE_CIDC(CIDC_ID, "gtnhpp.cidc", "Controlled Isotopic Doping Chamber");
        CIDC.getStackForm(1);
        HPR = new MTE_HPR(HPR_ID, "gtnhpp.hpr", "Hybrid Phase Reactor");
        HPR.getStackForm(1);
        SPU = new MTE_SPU(SPU_ID, "gtnhpp.spu", "Subatomic Patterning Unit");
        SPU.getStackForm(1);
        DAF = new MTE_DAF(DAF_ID, "gtnhpp.daf", "Dual Atmosphere Furnace");
        DAF.getStackForm(1);
        CSTR = new MTE_CSTR(CSTR_ID, "gtnhpp.cstr", "Continuous Stirred Tank Reactor");
        CSTR.getStackForm(1);

        // Unobtanium superconductor: placeable wires + cables with auto generated recipes
        // Uses MTE IDs 31517-31528 (6 wires + 6 cables).
        // Unobtanium: superconductor wires + cables insulated with Polyphenylene Sulfide
        WerkstoffCableLoader
            .register(PrPMaterials.Unobtanium, id(), 0L, 0L, 4L, TierEU.ZPM, TierEU.RECIPE_LuV, 200, true);
        // RHEA: cables insulated with Polyphenylene Sulfide foil, like Tungsten.
        WerkstoffCableLoader.register(
            PrPMaterials.RefractoryHighEntropyAlloy,
            id(),
            8,
            4,
            6,
            TierEU.ZPM,
            TierEU.RECIPE_LV,
            5 * 20,
            true);
    }

    public static int id() {
        return nextId += 12;
    }
}
