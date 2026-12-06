// Shared definitions for the bare-metal clock-gating tests (cg-timer.c,
// cg-cosmic.c). Target: DualRocketCoreOneInterruptAwareMMIOFIFOClockGatingConfig.
// See research_docs_and_logs/my_reports/clock_gating.md, Section 10.
#ifndef CLOCK_GATING_H
#define CLOCK_GATING_H

#include <stdint.h>
#include <riscv-pk/encoding.h>
#include "mmio.h"

// Build-time switch: 1 = clear the chicken bits (gating on), 0 = leave them
// set (gating off). The A/B pair of binaries differs only in this value.
#ifndef CG_ENABLE
#define CG_ENABLE 1
#endif

// ---- Rocket chicken CSR (0x7c1). A set bit DISABLES that clock gate. ----
// Reset value has these bits set whenever clockGate is built in.
#define CG_DISABLE_DCACHE  (1UL << 0)
#define CG_DISABLE_ICACHE  (1UL << 1)
#define CG_DISABLE_CORE    (1UL << 2)
#define CG_DISABLE_ALL     (CG_DISABLE_DCACHE | CG_DISABLE_ICACHE | CG_DISABLE_CORE)

static inline unsigned long cg_read_chicken(void) {
  unsigned long v;
  asm volatile ("csrr %0, 0x7c1" : "=r"(v));
  return v;
}

// Must run on each hart, for that hart (the CSR is per hart, machine mode).
static inline void cg_setup_this_hart(void) {
#if CG_ENABLE
  asm volatile ("csrc 0x7c1, %0" :: "r"(CG_DISABLE_ALL));
#endif
}

// ---- CLINT ----
#define CLINT_BASE        0x2000000UL
#define CLINT_MTIMECMP(h) (CLINT_BASE + 0x4000UL + 8UL * (h))
#define CLINT_MTIME       (CLINT_BASE + 0xBFF8UL)

static inline uint64_t mtime_now(void) { return reg_read64(CLINT_MTIME); }

// ---- PLIC (SiFive layout). Rocket big cores have M and S modes, so each
// hart owns two contexts and the M-mode context of hart h is 2*h. ----
#define PLIC_BASE              0xC000000UL
#define PLIC_PRIORITY(id)      (PLIC_BASE + 4UL * (id))
#define PLIC_ENABLE(ctx)       (PLIC_BASE + 0x2000UL + 0x80UL * (ctx))
#define PLIC_THRESHOLD(ctx)    (PLIC_BASE + 0x200000UL + 0x1000UL * (ctx))
#define PLIC_CLAIM(ctx)        (PLIC_THRESHOLD(ctx) + 4UL)
#define PLIC_M_CTX(h)          (2UL * (h))
// Enable sources 1..31. Sources that do not exist are ignored (WARL), and
// other devices (UART) keep their own interrupt enables off, so only COSMIC
// can fire. The claimed ID is printed so it can be checked against the DTS.
#define PLIC_NSRC_ENABLED      31

static inline void plic_set_priorities(void) {
  for (int id = 1; id <= PLIC_NSRC_ENABLED; id++) reg_write32(PLIC_PRIORITY(id), 1);
}

static inline void plic_enable_for_hart(unsigned long h) {
  reg_write32(PLIC_THRESHOLD(PLIC_M_CTX(h)), 0);
  reg_write32(PLIC_ENABLE(PLIC_M_CTX(h)), 0xFFFFFFFEu); // bits 1..31
}

static inline void plic_disable_for_hart(unsigned long h) {
  reg_write32(PLIC_ENABLE(PLIC_M_CTX(h)), 0);
}

// ---- Interrupt-aware COSMIC channel (InterruptAwareMMIOFIFO.scala) ----
#define COSMIC_BASE            0x4000UL
#define COSMIC_DEPTH           64
#define COSMIC_STATUS          (COSMIC_BASE + 0x00)
#define COSMIC_ENQ             (COSMIC_BASE + 0x08)
#define COSMIC_DEQ             (COSMIC_BASE + 0x10)
#define COSMIC_PROD_WAIT_REQ   (COSMIC_BASE + 0x18)
#define COSMIC_CONS_WAIT_REQ   (COSMIC_BASE + 0x20)
#define COSMIC_IRQ_STATUS      (COSMIC_BASE + 0x28)
#define COSMIC_PROD_HIGH_WM    (COSMIC_BASE + 0x30)
#define COSMIC_PROD_LOW_WM     (COSMIC_BASE + 0x38)
#define COSMIC_CONS_HIGH_WM    (COSMIC_BASE + 0x40)
#define COSMIC_CONS_LOW_WM     (COSMIC_BASE + 0x48)
#define COSMIC_DBG(i)          (COSMIC_BASE + 0x50 + 8UL * (i))

#define COSMIC_ST_DEQ_VALID    (1u << 0)
#define COSMIC_ST_ENQ_READY    (1u << 1)
#define COSMIC_ST_COUNT(s)     ((s) >> 2)
#define COSMIC_IRQ_PROD_WAKE   (1u << 0)
#define COSMIC_IRQ_CONS_WAKE   (1u << 1)

static inline uint32_t cosmic_status(void) { return reg_read32(COSMIC_STATUS); }

// Always check STATUS first: an ENQ/DEQ access on a full/empty channel
// would stall the bus (see the ready/valid discussion).
static inline void cosmic_enq_poll(uint64_t v) {
  while (!(cosmic_status() & COSMIC_ST_ENQ_READY)) ;
  reg_write64(COSMIC_ENQ, v);
}

static inline uint64_t cosmic_deq_poll(void) {
  while (!(cosmic_status() & COSMIC_ST_DEQ_VALID)) ;
  return reg_read64(COSMIC_DEQ);
}

// ---- Shared cycle-based delay (only on a hart that stays awake) ----
static inline void delay_cycles(uint64_t n) {
  uint64_t start = read_csr(mcycle);
  while (read_csr(mcycle) - start < n) ;
}

#endif // CLOCK_GATING_H
