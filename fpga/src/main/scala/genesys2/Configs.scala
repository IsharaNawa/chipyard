package chipyard.fpga.genesys2

import sys.process._

import org.chipsalliance.cde.config.{Config, Parameters}
import freechips.rocketchip.subsystem.{SystemBusKey, PeripheryBusKey, ControlBusKey, ExtMem}
import freechips.rocketchip.devices.debug.{DebugModuleKey, ExportDebug, JTAG}
import freechips.rocketchip.devices.tilelink.{DevNullParams, BootROMLocated}
import freechips.rocketchip.diplomacy.{RegionType, AddressSet}
import freechips.rocketchip.resources.{DTSModel, DTSTimebase}

import sifive.blocks.devices.spi.{PeripherySPIKey, SPIParams}
import sifive.blocks.devices.uart.{PeripheryUARTKey, UARTParams}
import sifive.blocks.devices.gpio.{PeripheryGPIOKey, GPIOParams}

import sifive.fpgashells.shell.{DesignKey}
import sifive.fpgashells.shell.xilinx.{GENESYS2ShellPMOD, GENESYS2DDRSize}

import testchipip.serdes.{SerialTLKey}

import chipyard._
import chipyard.harness._


// synthesizable config for GENESYS2

class WithDefaultPeripherals extends Config((site, here, up) => {
  case PeripheryUARTKey => List(UARTParams(address = BigInt(0x64000000L)))
  case PeripherySPIKey => List(SPIParams(rAddress = BigInt(0x64001000L)))
  //case PeripheryGPIOKey => List(GPIOParams(address = BigInt(0x64002000L)))
  case GENESYS2ShellPMOD => "SDIO"
})

class WithSystemModifications extends Config((site, here, up) => {
  //case PeripheryBusKey => up(PeripheryBusKey, site).copy(dtsFrequency = Some(site(FPGAFrequencyKey).toInt*1000000))
  case DTSTimebase => BigInt((1e6).toLong)
  case BootROMLocated(x) => up(BootROMLocated(x), site).map { p =>
    // invoke makefile for sdboot
    val freqMHz = (site(SystemBusKey).dtsFrequency.get / (1000 * 1000)).toLong
    val make = s"make -C fpga/src/main/resources/genesys2/sdboot PBUS_CLK=${freqMHz} bin"
    require (make.! == 0, "Failed to build bootrom")
    p.copy(hang = 0x10000, contentFileName = s"./fpga/src/main/resources/genesys2/sdboot/build/sdboot.bin")
  }
  case ExtMem => up(ExtMem, site).map(x => x.copy(master = x.master.copy(size = site(GENESYS2DDRSize)))) // set extmem to DDR size
  case SerialTLKey => Nil // remove serialized tl port
})

// DOC include start: AbstractGENESYS2 and Rocket
class WithGENESYS2Tweaks extends Config(
  // clocking
  new chipyard.harness.WithAllClocksFromHarnessClockInstantiator ++
  new chipyard.clocking.WithPassthroughClockGenerator ++
  new chipyard.config.WithUniformBusFrequencies(100) ++
  new WithFPGAFrequency(100) ++ // default 100MHz freq
  // harness binders
  new WithGENESYS2UARTHarnessBinder ++
  new WithGENESYS2SPISDCardHarnessBinder ++
  new WithGENESYS2DDRMemHarnessBinder ++
  new WithGENESYS2JTAGHarnessBinder ++
  // other configuration
  new WithDefaultPeripherals ++
  new chipyard.config.WithTLBackingMemory ++ // use TL backing memory
  new WithSystemModifications ++ // setup busses, use sdboot bootrom, setup ext. mem. size
  new chipyard.config.WithNoDebug ++ // remove debug module
  new freechips.rocketchip.subsystem.WithoutTLMonitors ++
  new freechips.rocketchip.subsystem.WithNMemoryChannels(1))


class LargeNVDLARocketGENESYS2Config extends Config(
  new nvidia.blocks.dla.WithNVDLA("large", true) ++  
  new WithGENESYS2Tweaks ++
  new chipyard.RocketConfig
)

class SmallNVDLARocketGENESYS2Config extends Config(
  new nvidia.blocks.dla.WithNVDLA("small") ++ 
  new WithGENESYS2Tweaks ++
  new chipyard.RocketConfig
)

class FFTRocketGENESYS2Config extends Config(
  new fftgenerator.WithFFTGenerator(numPoints=8, width=16, decPt=8) ++ // add FFT generator
  new WithGENESYS2Tweaks ++
  new chipyard.RocketConfig
)

class RocketGENESYS2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.RocketConfig
)

class RocketGENESYS2ConfigWith80Freq extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.RocketConfig
)

class TempRocketGENESYS2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.RocketConfig
)

class RocketGENESYS2ConfigMyISB extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.BasicSequentialRocketConfig
)

class OneRocketCoreWithOneISBFanOffConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.BasicSequentialRocketConfig
)

class TwoRocketCoreWithOneISBFanOffConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.DualCoreSequentialRocketConfig
)

class ThreeRocketCoreWithTwoISB64FanOffConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.TriCoreTwoSequential64RocketConfig
)

class QuadRocketCoreWithThreeISB64FanOffCSRHWEnabledConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.QuadRocketCoreWithThreeISB64FanOffConfig
)

class QuadRocketCoreWithThreeISB64FanOffConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.QuadRocketCoreWithThreeISB64FanOffConfig
)

class FiveRocketCoreWithFiveISB64FanOffCSRHWEnabled80FreqConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreWithFiveISB64FanOffConfig
)

class FiveRocketCoreWithFiveISB64FanOffCSRHWEnabled80Freq128DepthConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreWithFiveISB64FanOff128DepthConfig
)

class FiveRocketCoreWithFiveISB256FanOffCSRHWEnabled80FreqConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreWithFiveISB256FanOffConfig
)

class SixRocketCoreWithFiveISB256FanOffCSRHWEnabled80FreqConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.SixRocketCoreWithFiveISBWith256Depth64WidthFanOffConfig
)



class FiveRocketCoreWithFiveISBWith256Depth64WidthFanOffCSRHWEnabled80FreqConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreWithFiveISBWith256Depth64WidthFanOffConfig
)

class FiveRocketCoreWithFourISBWith256Depth64WidthOneISBWith1Depth32WidthFanOffConfigCSRHWEnabled80FreqGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreWithFourISBWith256Depth64WidthOneISBWith1Depth32WidthFanOffConfig
)

class FiveRocketCoreWithFourISBUsingBRAMWith256Depth64WidthOneISBUsingBRAMWith1Depth32WidthFanOffConfigCSRHWEnabled80FreqGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreWithFourISBUsingBRAMWith256Depth64WidthOneISBUsingBRAMWith1Depth32WidthFanOffConfig
)

class FiveRocketCoreWithFourISBUsingBRAMWith256Depth64WidthOneISBUsingBRAMWith1Depth32WidthFanOffCachePCEnabledConfigCSRHWEnabled80FreqGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreWithFourISBUsingBRAMWith256Depth64WidthOneISBUsingBRAMWith1Depth32WidthFanOffCachePCEnabledConfig
)

// Interrupt-aware MMIO FIFO variant of the polling-mode baseline. Each ISB
// exposes two PLIC interrupt lines (producer_wake, consumer_wake) plus
// software-tunable watermarks, letting isolated worker cores use UIO blocking
// reads + WFI instead of busy-polling. Debug counters are enabled so we can
// measure the wake/pending event mix at runtime.
class FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth256Size64Genesys2With80FreqConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth256Size64
)

class FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth512Size64Genesys2With80FreqConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth512Size64
)

class FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth1024Size64Genesys2With80FreqConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth1024Size64
)

// Clock-gating study, FPGA Phase 1: same as above, with core clock gating on
// harts 1-4 implemented as BUFGCE gates (12 BUFGCEs). Gating is switched on
// by OpenSBI (chipyard-genesys2-boot, COSMIC_CLOCK_GATING=1).
class FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth1024Size64PipelineCoreClockGatingGenesys2With80FreqConfig extends Config(
  new WithFPGAClockGate ++
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreFourInterruptAwareMMIOFIFOUsingBRAMWithDebugEnabledWithDepth1024Size64PipelineCoreClockGating
)


class FiveRocketCoreWithFourISBUsingBRAMWith512Depth64WidthOneISBUsingBRAMWith1Depth32WidthFanOffConfigCSRHWEnabled80FreqGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreWithFourISBUsingBRAMWith512Depth64WidthOneISBUsingBRAMWith1Depth32WidthFanOffConfig
)

class SixRocketCoreWithFiveISBUsingBRAMWith512Depth64WidthOneISBUsingBRAMWith2Depth32WidthFanOffConfigCSRHWEnabled80FreqGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.SixRocketCoreWithFiveISBUsingBRAMWith512Depth64WidthOneISBUsingBRAMWith2Depth32WidthFanOffConfig
)

class FiveRocketCoreWithFiveISBWith128Depth64WidthFanOffCSRHWEnabled80FreqConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreWithFourISBWith128Depth64WidthConfig
)

class HeteroFiveCoreWithFourISBWith256Depth64WidthGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.HeteroFiveCoreWithFourISBWith256Depth64WidthConfig
)

/////////////// Start ROCC ISB configs

class DualCoreRoCCISBRocketGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.DualCoreRoCCISBRocketConfig 
)

/////////////// End ROCC ISB configs

/////////////// Start AccumulatorExample RoCC configs

class AccumulatorRocketGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.RocketAccumulatorConfig
)

/////////////// End AccumulatorExample RoCC configs

// ------------------------------
// A/B configs to measure FPU area cost on Genesys2.
// Both run at the same FPGA frequency and use identical Genesys2 tweaks,
// so any utilization delta in the Vivado report comes from the FPU.
// ------------------------------

class SingleBigRocketWithFPUGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.SingleBigRocketWithFPUConfig
)

class SingleBigRocketWithoutFPUGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.SingleBigRocketWithoutFPUConfig
)

// ------------------------------
// A/B configs to measure MulDiv (M extension) area cost on Genesys2.
// Both have FPU removed so the only difference between the two bitstreams is the MulDiv unit.
// ------------------------------

class SingleBigRocketNoFPUWithMulDivGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.SingleBigRocketNoFPUWithMulDivConfig
)

class SingleBigRocketNoFPUWithoutMulDivGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.SingleBigRocketNoFPUWithoutMulDivConfig
)

class RocketISBGENESYS2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.BasicSequentialRocketConfig
)

class SmallRocketGENESYS2Config extends Config(
  new WithFPGAFrequency(50) ++
  new WithGENESYS2Tweaks ++
  new chipyard.SmallRocketConfig
)

class DualRocketGENESYS2Config extends Config(
  new WithFPGAFrequency(50) ++
  new WithGENESYS2Tweaks ++
  new chipyard.DualRocketConfig
)

class DualRocketISBGENESYS2Config extends Config(
  new WithFPGAFrequency(50) ++
  new WithGENESYS2Tweaks ++
  new chipyard.DualCoreSequentialRocketConfig
)

// DOC include end: AbstractGENESYS2 and Rocket

class BoomGENESYS2Config extends Config(
  new WithFPGAFrequency(50) ++
  new WithGENESYS2Tweaks ++
  new chipyard.MegaBoomV3Config)

class WithFPGAFrequency(fMHz: Double) extends Config(
  new chipyard.harness.WithHarnessBinderClockFreqMHz(fMHz) ++
  new chipyard.config.WithSystemBusFrequency(fMHz) ++
  new chipyard.config.WithPeripheryBusFrequency(fMHz) ++
  new chipyard.config.WithControlBusFrequency(fMHz) ++
  new chipyard.config.WithFrontBusFrequency(fMHz) ++
  new chipyard.config.WithMemoryBusFrequency(fMHz)
)

// test bugs config

class TESTSDGENESYS2Config extends Config(
  new WithFPGAFrequency(50) ++
  new WithGENESYS2Tweaks ++
  new chipyard.RocketConfig
)

// for spike or verilator simulation config

class SimRocketGENESYS2Config extends Config(
  new freechips.rocketchip.subsystem.WithExtMemSize((1<<30) * 1L) ++
  new freechips.rocketchip.rocket.WithNHugeCores(1) ++
  new chipyard.config.AbstractConfig
)


// Polling ISB

// ISB width 4096
class FiveRocketCoreFourPollingISBUsingBRAMW4096Depth64WidthFanOffCSRHWEnabled80FreqGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreFourPollingISBUsingBRAM4096Depth64WidthConfig
)

// ISB width 256
class FiveRocketCoreFourPollingISBUsingBRAMW256Depth64WidthFanOffCSRHWEnabled80FreqGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreFourPollingISBUsingBRAM256Depth64WidthConfig
)

class FiveRocketCoreFourISBUsingBRAMWith256Depth64WidthFanOffCachePCEnabled16KBGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreFourISBUsingBRAMWith256Depth64WidthFanOffCachePCEnabled16KBConfig
)

class FiveRocketCoreFourISBUsingBRAMWith256Depth64WidthFanOffCachePCEnabled8KBGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreFourISBUsingBRAMWith256Depth64WidthFanOffCachePCEnabled8KBConfig
)

class FiveRocketCoreFourISBUsingBRAMWith256Depth64WidthFanOffCachePCEnabled4KBGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.FiveRocketCoreFourISBUsingBRAMWith256Depth64WidthFanOffCachePCEnabled4KBConfig
)

class DualRocketCoreGenesys2Config extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.DualRocketCoreConfig
)

/*

 From this point onwards, the DNA configs will be placed...

*/

class DualRocketGenesys2DNAConfig extends Config(
  new WithFPGAFrequency(80) ++
  new WithGENESYS2Tweaks ++
  new chipyard.DualRocketDNAConfig)