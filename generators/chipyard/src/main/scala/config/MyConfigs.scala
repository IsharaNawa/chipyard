package chipyard

import org.chipsalliance.cde.config.{Config}
import freechips.rocketchip.rocket.{RocketCoreConfig}
import freechips.rocketchip.subsystem.{TilesLocated, InSubsystem, RocketTileAttachParams}

/* Override the L1 data-cache set count on every Rocket tile.
 * L1D size = nSets * nWays * blockBytes (default nWays=4, blockBytes=64).
 * VIPT requires nSets*blockBytes <= 4 KB page, so with 64 B blocks
 * nSets <= 64:  nSets=32 -> 8 KB, nSets=64 -> 16 KB (rocket default).
 * For 64 KB, keep nSets=64 and raise nWays instead (do not use nSets=256). */
class WithL1DCacheSets(sets: Int) extends Config((site, here, up) => {
  case TilesLocated(InSubsystem) => up(TilesLocated(InSubsystem), site) map {
    case tp: RocketTileAttachParams => tp.copy(tileParams = tp.tileParams.copy(
      dcache = tp.tileParams.dcache.map(_.copy(nSets = sets))))
    case other => other
  }
})

// Local fragment: strip the integer multiplier/divider (M extension).
// Resulting ISA on every Rocket tile present in the config becomes RV64I (+A if you keep atomics).
// WARNING: Linux, OpenSBI, U-Boot, and glibc all require the M extension.
// Use only for area-measurement experiments or for handwritten -march=rv64i bare-metal binaries.
class WithoutMulDiv extends RocketCoreConfig(_.copy(mulDiv = None))

// ------------------------------
// Start : Configs with Sequential ISB accelerators
// ------------------------------

class BasicSequentialRocketConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000) ++          // Use SequentialISB Chisel, connect Tilelink
  new freechips.rocketchip.rocket.WithNBigCores(1) ++
  new chipyard.config.AbstractConfig)

class DualCoreSequentialRocketConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000) ++          // Use SequentialISB Chisel, connect Tilelink
  new freechips.rocketchip.rocket.WithNBigCores(2) ++
  new chipyard.config.AbstractConfig)

class TriCoreTwoSequential64RocketConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000,depth=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x5000,depth=64) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(3) ++
  new chipyard.config.AbstractConfig)

class QuadRocketCoreWithThreeISB64FanOffConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000,depth=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x5000,depth=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x6000,depth=64) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(4) ++
  new chipyard.config.AbstractConfig)

class FiveRocketCoreWithFiveISB64FanOffConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000,depth=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x5000,depth=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x6000,depth=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x7000,depth=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x8000,depth=1) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)


class FiveRocketCoreWithFiveISB64FanOff128DepthConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000,depth=128) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x5000,depth=128) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x6000,depth=128) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x7000,depth=128) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x8000,depth=1) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

class FiveRocketCoreWithFiveISB256FanOffConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000,depth=256) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x5000,depth=256) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x6000,depth=256) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x7000,depth=256) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x8000,depth=1) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

class FiveRocketCoreWithFiveISBWith256Depth64WidthFanOffConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000,depth=256,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x5000,depth=256,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x6000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x7000,depth=256) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x8000,depth=1) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

class FiveRocketCoreWithFourISBWith256Depth64WidthOneISBWith1Depth32WidthFanOffConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000,depth=256,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x5000,depth=256,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x6000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x7000,depth=256,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x8000,depth=1) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

class FiveRocketCoreWithFourISBUsingBRAMWith256Depth64WidthOneISBUsingBRAMWith1Depth32WidthFanOffConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=256,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=256,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=256,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x8000,depth=2) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)



// Interrupt-aware MMIO FIFO variant of the above. Uses WithInterruptAwareMMIOFIFO
// (see InterruptAwareMMIOFIFO.scala) which routes two PLIC interrupt lines per
// ISB (producer_wake, consumer_wake) so cores can sleep in WFI / blocking UIO
// read instead of busy-polling the status register. Watermarks default to
// depth (producer high), depth*3/4 (producer low), depth/4 (consumer high), 0
// (consumer low) — overrideable from software via MMIO.
class FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth256Size64 extends Config(
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x4000,depth=256,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x5000,depth=256,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x6000,depth=256,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x7000,depth=256,width=64,isDebug=true) ++
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

class FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth512Size64 extends Config(
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x4000,depth=512,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x5000,depth=512,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x6000,depth=512,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x7000,depth=512,width=64,isDebug=true) ++
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

  class FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth1024Size64 extends Config(
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x4000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x5000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x6000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x7000,depth=1024,width=64,isDebug=true) ++
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

// Clock-gating study, FPGA Phase 1 (research_docs_and_logs/my_reports/clock_gating.md, Section 8.1).
// The DATE interrupt config above, plus Rocket core clock gating on the four
// pipeline cores only (harts 1-4; hart 0 runs Linux and stays ungated). The
// core flag creates the core, I-cache and FPU gates in each of those tiles.
// Gating stays disabled until firmware clears chicken CSR 0x7c1 (OpenSBI).
class FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth1024Size64PipelineCoreClockGating extends Config(
  new freechips.rocketchip.rocket.WithCoreClockGatingEnabled().atTileIds(1, 2, 3, 4) ++
  new FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth1024Size64)

// Simulation-only config for the clock-gating study (research_docs_and_logs/my_reports/clock_gating.md).
// Two Rocket cores (hart 0 / hart 1) share one interrupt-aware COSMIC channel.
// Core and L1D clock gating are built in, but stay disabled at reset by the
// chicken CSR 0x7c1; the bare-metal tests (tests/cg-*.c) clear it per hart.
// Uses the default EICG_wrapper gate (no BUFGCE in simulation).
class DualRocketCoreOneInterruptAwareMMIOFIFOClockGatingConfig extends Config(
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x4000,depth=64,width=64,isDebug=true) ++
  new freechips.rocketchip.rocket.WithCoreClockGatingEnabled ++  // must sit left of WithNBigCores
  new freechips.rocketchip.rocket.WithL1DCacheClockGating ++
  new freechips.rocketchip.rocket.WithNBigCores(2) ++
  new chipyard.config.AbstractConfig)

class FiveRocketCoreWithFourISBUsingBRAMWith512Depth64WidthOneISBUsingBRAMWith1Depth32WidthFanOffConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=512,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=512,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=512,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=512,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x8000,depth=2) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)


class SixRocketCoreWithFiveISBUsingBRAMWith512Depth64WidthOneISBUsingBRAMWith2Depth32WidthFanOffConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=512,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=512,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=512,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=512,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x8000,depth=512,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x9000,depth=2) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(6) ++
  new chipyard.config.AbstractConfig)

class SixRocketCoreWithFiveISBWith256Depth64WidthFanOffConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000,depth=256,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x5000,depth=256,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x6000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x7000,depth=256,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x8000,depth=1) ++ 
  new freechips.rocketchip.rocket.WithNBigCores(6) ++
  new chipyard.config.AbstractConfig)

class FiveRocketCoreWithFourISBWith128Depth64WidthConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000,depth=128,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x5000,depth=128,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x6000,depth=128,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x7000,depth=1) ++
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

// Optimized heterogeneous: 3 MedCores (tiles 0-2) + 2 BigCores (tiles 3-4)
// Tile 0 (Med): Linux OS — no FPU needed
// Tile 1 (Med): Huffman decode — bit-serial, branch-heavy, integer only
// Tile 2 (Med): Dequantize — integer multiply only (component[i] *= quant[i])
// Tile 3 (Big): Inverse DCT — float IDCT intermediates, needs FPU
// Tile 4 (Big): Color conversion — float YCbCr→RGB (1.402f*cr, etc.), needs FPU
// 4 ISBs matching app: 0x4000-0x6000 data (64-bit, depth 256), 0x7000 timing (32-bit, depth 1)
class HeteroFiveCoreWithFourISBWith256Depth64WidthConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x4000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x5000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x6000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=true,address=0x7000,depth=1) ++
  new freechips.rocketchip.rocket.WithNBigCores(2) ++                                        // tiles 3,4 (FPU for IDCT + ColorConv)
  new freechips.rocketchip.rocket.WithNMedCores(3) ++                                        // tiles 0,1,2 (no FPU: OS, Huffman, Dequant)
  new chipyard.config.AbstractConfig)

// ------------------------------
// End : Configs with Sequential ISB accelerators
// ------------------------------

// ------------------------------
// Start : Configs with RoCC ISB accelerators
// ------------------------------

// 2-core pipeline: Core 0 → ISB → Core 1
class DualCoreRoCCISBRocketConfig extends Config(
  new chipyard.example.WithRoCCISB(writerTileId=0, readerTileId=1, width=64, depth=256) ++
  new chipyard.config.WithMultiRoCC ++
  new freechips.rocketchip.rocket.WithNBigCores(2) ++
  new chipyard.config.AbstractConfig)

// 3-core pipeline: Core 0 → ISB → Core 1 → ISB → Core 2
class TriCoreRoCCISBRocketConfig extends Config(
  new chipyard.example.WithRoCCISB(writerTileId=0, readerTileId=1, width=64, depth=64) ++
  new chipyard.example.WithRoCCISB(writerTileId=1, readerTileId=2, width=64, depth=64) ++
  new chipyard.config.WithMultiRoCC ++
  new freechips.rocketchip.rocket.WithNBigCores(3) ++
  new chipyard.config.AbstractConfig)

// 5-core pipeline: Core 0 → ISB → Core 1 → ... → Core 4
class FiveCoreRoCCISBPipelineRocketConfig extends Config(
  new chipyard.example.WithRoCCISB(writerTileId=0, readerTileId=1, width=64, depth=64) ++
  new chipyard.example.WithRoCCISB(writerTileId=1, readerTileId=2, width=64, depth=64) ++
  new chipyard.example.WithRoCCISB(writerTileId=2, readerTileId=3, width=64, depth=64) ++
  new chipyard.example.WithRoCCISB(writerTileId=3, readerTileId=4, width=64, depth=64) ++
  new chipyard.config.WithMultiRoCC ++
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

// ------------------------------
// End : Configs with RoCC ISB accelerators
// ------------------------------

// ------------------------------
// Start : Configs with AccumulatorExample RoCC
// ------------------------------

// Single core with AccumulatorExample on custom0 opcode
class RocketAccumulatorConfig extends Config(
  new chipyard.config.WithAccumulatorRoCC(freechips.rocketchip.tile.OpcodeSet.custom0) ++
  new freechips.rocketchip.rocket.WithNBigCores(1) ++
  new chipyard.config.AbstractConfig)

// ------------------------------
// End : Configs with AccumulatorExample RoCC
// ------------------------------

// ------------------------------
// Start : A/B configs to measure FPU area cost on Genesys2
// Two single-core BigRocket configs, identical except for the FPU.
// Generate both bitstreams and compare Vivado utilization reports.
// ------------------------------

// Baseline: 1 BigRocket core with the default FPU (RV64GC).
class SingleBigRocketWithFPUConfig extends Config(
  new freechips.rocketchip.rocket.WithNBigCores(1) ++
  new chipyard.config.AbstractConfig)

// Stripped: 1 BigRocket core with FPU removed (RV64IMA only).
// `WithoutFPU` is a RocketCoreConfig that applies to all Rocket tiles
// already present in the config, so it must appear AFTER WithNBigCores
// in evaluation order, which in Chipyard's ++ chains means BEFORE it in source.
class SingleBigRocketWithoutFPUConfig extends Config(
  new freechips.rocketchip.rocket.WithoutFPU ++
  new freechips.rocketchip.rocket.WithNBigCores(1) ++
  new chipyard.config.AbstractConfig)

// ------------------------------
// End : A/B configs to measure FPU area cost on Genesys2
// ------------------------------

// ------------------------------
// Start : A/B configs to measure MulDiv (M extension) area cost on Genesys2
// Two single-core BigRocket configs, identical except for the integer mul/div unit.
// Both have FPU REMOVED so that any utilization delta is attributable purely to MulDiv.
// (Keeping FPU in would not work without MulDiv since the FPU's int<->FP paths reference the int pipeline,
//  and conceptually we want to isolate just the M-extension hardware.)
// ------------------------------

// Baseline: 1 BigRocket core, no FPU, default fast MulDiv (mulUnroll=8, early-out divider).
class SingleBigRocketNoFPUWithMulDivConfig extends Config(
  new freechips.rocketchip.rocket.WithoutFPU ++
  new freechips.rocketchip.rocket.WithNBigCores(1) ++
  new chipyard.config.AbstractConfig)

// Stripped: 1 BigRocket core, no FPU, MulDiv removed (ISA = RV64IA, M extension gone).
class SingleBigRocketNoFPUWithoutMulDivConfig extends Config(
  new chipyard.WithoutMulDiv ++
  new freechips.rocketchip.rocket.WithoutFPU ++
  new freechips.rocketchip.rocket.WithNBigCores(1) ++
  new chipyard.config.AbstractConfig)

// ------------------------------
// End : A/B configs to measure MulDiv area cost on Genesys2
// ------------------------------

// Polling ISB Configs

// Size 4096
class FiveRocketCoreFourPollingISBUsingBRAM4096Depth64WidthConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=4096,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=4096,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=4096,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=4096,width=64) ++  
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

// Size 256
class FiveRocketCoreFourPollingISBUsingBRAM256Depth64WidthConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=256,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=256,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=256,width=64) ++  
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

class FiveRocketCoreWithFourISBUsingBRAMWith256Depth64WidthOneISBUsingBRAMWith1Depth32WidthFanOffCachePCEnabledConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=256,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=256,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=256,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x8000,depth=2) ++ 
  new chipyard.config.WithNPerfCounters(4) ++
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

class FiveRocketCoreFourISBUsingBRAMWith256Depth64WidthFanOffCachePCEnabled16KBConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=256,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x8000,depth=2) ++
  new chipyard.config.WithNPerfCounters(4) ++
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

// 8 KB L1D variant (32 sets x 4 ways x 64 B) for the cache-size sweep.
class FiveRocketCoreFourISBUsingBRAMWith256Depth64WidthFanOffCachePCEnabled8KBConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=256,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x8000,depth=2) ++
  new chipyard.config.WithNPerfCounters(4) ++
  new WithL1DCacheSets(32) ++                                                                          // 8 KB L1D (halve sets from the 16 KB default)
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)

// 4 KB L1D variant (16 sets x 4 ways x 64 B) for the cache-size sweep.
// Keeps 4-way associativity like the 8/16 KB configs, so capacity is the only variable.
class FiveRocketCoreFourISBUsingBRAMWith256Depth64WidthFanOffCachePCEnabled4KBConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=256,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=256,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x8000,depth=2) ++
  new chipyard.config.WithNPerfCounters(4) ++
  new WithL1DCacheSets(16) ++                                                                          // 4 KB L1D (16 sets)
  new freechips.rocketchip.rocket.WithNBigCores(5) ++
  new chipyard.config.AbstractConfig)



class DualRocketCoreConfig extends Config(
  new freechips.rocketchip.rocket.WithNBigCores(2) ++
  new chipyard.config.AbstractConfig)


// Area Configs - Polling COSMIC
// For JPEG enc, JPEG dec, MPEG2 dec
class FourRocketCoreThreePollingISBUsingBRAM1024Depth64WidthConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=1024,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=1024,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=2,width=64) ++
  new freechips.rocketchip.rocket.WithNBigCores(4) ++
  new chipyard.config.AbstractConfig)

// For MP3 encoder and decoder
class FourRocketCoreFourPollingISBUsingBRAM1024Depth64WidthConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=1024,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=1024,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x8000,depth=2,width=64) ++
  new freechips.rocketchip.rocket.WithNBigCores(4) ++
  new chipyard.config.AbstractConfig)

// For FM radio 
class ThreeRocketCoreFourPollingISBUsingBRAM1024Depth64WidthConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=1024,width=64) ++          // Use SequentialISB Chisel, connect Tilelink
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=1024,width=64) ++ 
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=2,width=64) ++
  new freechips.rocketchip.rocket.WithNBigCores(3) ++
  new chipyard.config.AbstractConfig)


// Area Configs - Interrupt COSMIC
// For JPEG enc, JPEG dec, MPEG2 dec
class FourRocketCoreThreeInterruptAwareMMIOFIFOUsingBRAMW1024Depth64WidthConfig extends Config(
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x4000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x5000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x6000,depth=1024,width=64,isDebug=true) ++
  new freechips.rocketchip.rocket.WithNBigCores(4) ++
  new chipyard.config.AbstractConfig)

// For MP3 encoder and decoder
class FourRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMW1024Depth64WidthConfig extends Config(
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x4000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x5000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x6000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x7000,depth=1024,width=64,isDebug=true) ++
  new freechips.rocketchip.rocket.WithNBigCores(4) ++
  new chipyard.config.AbstractConfig)

// For FM radio
class ThreeRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMW1024Depth64WidthConfig extends Config(
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x4000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x5000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x6000,depth=1024,width=64,isDebug=true) ++
  new freechips.rocketchip.rocket.WithNBigCores(3) ++
  new chipyard.config.AbstractConfig)


// Scaling Configs - N cores with N-1 buffers in a chain (BRAM, depth 1024, width 64)
// Each buffer uses a 4 KB MMIO window, starting at 0x4000 (7 buffers end at 0xAFFF).
// Polling COSMIC
class TwoRocketCoreOnePollingISBUsingBRAM1024Depth64WidthScalingConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=1024,width=64) ++
  new freechips.rocketchip.rocket.WithNBigCores(2) ++
  new chipyard.config.AbstractConfig)

class FourRocketCoreThreePollingISBUsingBRAM1024Depth64WidthScalingConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=1024,width=64) ++
  new freechips.rocketchip.rocket.WithNBigCores(4) ++
  new chipyard.config.AbstractConfig)

class EightRocketCoreSevenPollingISBUsingBRAM1024Depth64WidthScalingConfig extends Config(
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x4000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x5000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x6000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x7000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x8000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0x9000,depth=1024,width=64) ++
  new chipyard.example.WithSequentialISB(isRegFile=false,address=0xA000,depth=1024,width=64) ++
  new freechips.rocketchip.rocket.WithNBigCores(8) ++
  new chipyard.config.AbstractConfig)

// Interrupt COSMIC
class TwoRocketCoreOneInterruptAwareMMIOFIFOUsingBRAMW1024Depth64WidthScalingConfig extends Config(
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x4000,depth=1024,width=64,isDebug=true) ++
  new freechips.rocketchip.rocket.WithNBigCores(2) ++
  new chipyard.config.AbstractConfig)

class FourRocketCoreThreeInterruptAwareMMIOFIFOUsingBRAMW1024Depth64WidthScalingConfig extends Config(
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x4000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x5000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x6000,depth=1024,width=64,isDebug=true) ++
  new freechips.rocketchip.rocket.WithNBigCores(4) ++
  new chipyard.config.AbstractConfig)

class EightRocketCoreSevenInterruptAwareMMIOFIFOUsingBRAMW1024Depth64WidthScalingConfig extends Config(
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x4000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x5000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x6000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x7000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x8000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0x9000,depth=1024,width=64,isDebug=true) ++
  new chipyard.example.WithInterruptAwareMMIOFIFO(isRegFile=false,address=0xA000,depth=1024,width=64,isDebug=true) ++
  new freechips.rocketchip.rocket.WithNBigCores(8) ++
  new chipyard.config.AbstractConfig)
