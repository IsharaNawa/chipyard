package chipyard.fpga.genesys2

import chisel3._
import chisel3.util.HasBlackBoxInline

import org.chipsalliance.cde.config.Config

import freechips.rocketchip.util.{ClockGate, ClockGateImpl}

// FPGA clock gate for Rocket's clock-gating hooks (research_docs_and_logs/my_reports/clock_gating.md).
// Rocket's default gate (EICG_wrapper) is an ASIC latch + AND model; on the
// FPGA it would be built from a LUT and a latch, which puts the clock on
// general routing. This version uses the Xilinx BUFGCE primitive instead: a
// glitch-free global clock buffer with a clock enable, so the gated clock
// stays on the dedicated clock network.
class BUFGCEClockGate extends ClockGate with HasBlackBoxInline {
  setInline("BUFGCEClockGate.v",
    """module BUFGCEClockGate(
      |  input  in,
      |  input  test_en,
      |  input  en,
      |  output out
      |);
      |  BUFGCE bufgce (
      |    .I  (in),
      |    .CE (en | test_en),
      |    .O  (out)
      |  );
      |endmodule
      |""".stripMargin)
}

// FPGA-only: every Rocket clock gate in the design becomes a BUFGCE. Each one
// uses a global clock buffer (32 on the XC7K325T), so enable gating only on
// the tiles that need it (see the clock-region analysis in the report).
class WithFPGAClockGate extends Config((site, here, up) => {
  case ClockGateImpl => () => new BUFGCEClockGate
})
