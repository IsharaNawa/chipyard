// T1: timer wake from a clock-gated WFI (single hart, no COSMIC).
// Hart 0 clears its chicken bits (when CG_ENABLE=1), arms a CLINT timer
// interrupt, and sleeps in WFI with mstatus.MIE = 0 (WFI still wakes on a
// pending, enabled interrupt; no trap handler is needed).
// Waveform check: during the sleep, rocket_clock_gate.out of tile 0 is flat.
#include <stdio.h>
#include "clock_gating.h"

#define TIMER_TICKS 50  // mtime ticks to sleep

int main(void) {
  unsigned long before = cg_read_chicken();
  cg_setup_this_hart();
  unsigned long after = cg_read_chicken();

  clear_csr(mstatus, MSTATUS_MIE);
  write_csr(mie, MIP_MTIP);

  uint64_t t0 = mtime_now();
  uint64_t target = t0 + TIMER_TICKS;
  reg_write64(CLINT_MTIMECMP(0), target);

  uint64_t c0 = read_csr(mcycle);
  uint64_t i0 = read_csr(minstret);
  int wakes = 0;
  while (mtime_now() < target) {
    asm volatile ("wfi");
    wakes++;
  }
  uint64_t c1 = read_csr(mcycle);
  uint64_t i1 = read_csr(minstret);
  uint64_t t1 = mtime_now();

  reg_write64(CLINT_MTIMECMP(0), ~0ULL);
  write_csr(mie, 0);

  printf("cg-timer: CG_ENABLE=%d chicken 0x7c1 before=0x%lx after=0x%lx\n",
         CG_ENABLE, before, after);
  printf("cg-timer: slept %lu mtime ticks, wfi wakes=%d, mcycle delta=%lu, minstret delta=%lu\n",
         (unsigned long)(t1 - t0), wakes, (unsigned long)(c1 - c0), (unsigned long)(i1 - i0));

  int pass = (t1 >= target) && (wakes >= 1);
#if CG_ENABLE
  pass = pass && ((after & CG_DISABLE_ALL) == 0);
#endif
  printf("cg-timer: %s\n", pass ? "PASS" : "FAIL");
  return pass ? 0 : 1;
}
