// T2: COSMIC wake of a clock-gated core (two harts, one COSMIC channel).
// T3 is this same test built twice: CG_ENABLE=1 (cg-cosmic) and
// CG_ENABLE=0 (cg-cosmic-nocg).
//
// Part A (consumer sleeps on an empty channel):
//   hart 1 arms CONS_WAIT_REQ and sleeps in WFI. After a delay, hart 0
//   enqueues N_A items, reaching CONS_HIGH_WM, which wakes hart 1. Hart 1
//   claims the PLIC interrupt and checks the data.
// Part B (producer sleeps on a full channel):
//   hart 1 fills the channel until ready drops (PROD_HIGH_WM = depth), arms
//   PROD_WAIT_REQ and sleeps. After a delay, hart 0 drains until occupancy
//   reaches PROD_LOW_WM, which wakes hart 1. Hart 1 then enqueues N_EXTRA
//   more items and hart 0 drains and checks the whole sequence.
//
// Hart 0 never sleeps, so its mcycle is a valid timeout and delay source.
// Waveform check: tile 1's rocket_clock_gate.out is flat during each sleep.
#include <stdio.h>
#include "clock_gating.h"

#define N_A                 16            // items that wake the consumer (= CONS_HIGH_WM)
#define N_EXTRA             8             // items the woken producer sends in part B
#define PROD_LOW_DEFAULT    (COSMIC_DEPTH * 3 / 4)
#define SLEEP_DELAY_CYCLES  20000         // hart 0 waits this long before acting
#define TIMEOUT_CYCLES      3000000
#define PATTERN_A(i)        (0xA5A5000000000000ULL | (uint64_t)(i))
#define PATTERN_B(i)        (0xB4B4000000000000ULL | (uint64_t)(i))

// State shared between the two harts (hart 0 prints everything at the end).
static volatile struct {
  int h1_ready, go_a, cons_sleeping, a_done, go_b, prod_sleeping, b_done;
  unsigned long h0_chicken_before, h0_chicken_after;
  unsigned long h1_chicken_before, h1_chicken_after;
  // part A (hart 1 = consumer)
  uint64_t a_t_sleep, a_t_wake, a_mcycle_sleep;
  uint32_t a_irq_status, a_claim_id, a_count_at_wake;
  int a_wfi_returns, a_not_empty_at_arm, a_data_errors;
  // part B (hart 1 = producer)
  uint64_t b_t_sleep, b_t_wake, b_mcycle_sleep;
  uint32_t b_irq_status, b_claim_id, b_prod_id, b_count_at_arm;
  int b_wfi_returns, b_filled;
} s;

static inline void publish(volatile int *flag) {
  __sync_synchronize();
  *flag = 1;
}

// Hart 0 only (it never sleeps, so mcycle keeps counting).
static int wait_flag(volatile int *flag) {
  uint64_t start = read_csr(mcycle);
  while (!*flag) {
    if (read_csr(mcycle) - start > TIMEOUT_CYCLES) return 0;
  }
  __sync_synchronize();
  return 1;
}

// ------------------------------------------------------------------ hart 1
void __main(void) {
  if (read_csr(mhartid) != 1) { for (;;) asm volatile ("wfi"); }

  s.h1_chicken_before = cg_read_chicken();
  cg_setup_this_hart();
  s.h1_chicken_after = cg_read_chicken();

  clear_csr(mstatus, MSTATUS_MIE);   // wake from WFI without taking a trap
  plic_enable_for_hart(1);
  write_csr(mie, MIP_MEIP);
  publish(&s.h1_ready);

  // ---- Part A: consumer sleeps on an empty channel ----
  while (!s.go_a) ;
  s.a_not_empty_at_arm = (cosmic_status() & COSMIC_ST_DEQ_VALID) ? 1 : 0;
  reg_write64(COSMIC_CONS_WAIT_REQ, 1);
  asm volatile ("fence iorw, iorw");   // arm is visible before sleeping
  s.a_t_sleep = mtime_now();
  uint64_t c0 = read_csr(mcycle);
  publish(&s.cons_sleeping);

  uint32_t irq;
  do {
    asm volatile ("wfi");
    s.a_wfi_returns++;
    irq = reg_read32(COSMIC_IRQ_STATUS);
  } while (!(irq & COSMIC_IRQ_CONS_WAKE));
  s.a_mcycle_sleep = read_csr(mcycle) - c0;
  s.a_t_wake = mtime_now();
  s.a_irq_status = irq;

  uint32_t id = reg_read32(PLIC_CLAIM(PLIC_M_CTX(1)));
  s.a_claim_id = id;
  s.a_count_at_wake = COSMIC_ST_COUNT(cosmic_status());
  for (int i = 0; i < N_A; i++) {
    if (cosmic_deq_poll() != PATTERN_A(i)) s.a_data_errors++;
  }
  reg_write32(PLIC_CLAIM(PLIC_M_CTX(1)), id);   // complete

  // The consumer-wake line stays high until the next CONS_WAIT_REQ, so for
  // part B route only the producer line to this hart. Its source ID is
  // assumed to be one below the consumer's (declaration order in
  // InterruptAwareMMIOFIFO.scala); check against the generated DTS.
  s.b_prod_id = id - 1;
  reg_write32(PLIC_ENABLE(PLIC_M_CTX(1)), 1u << s.b_prod_id);
  publish(&s.a_done);

  // ---- Part B: producer sleeps on a full channel ----
  while (!s.go_b) ;
  int n = 0;
  while (cosmic_status() & COSMIC_ST_ENQ_READY) {
    reg_write64(COSMIC_ENQ, PATTERN_B(n));
    n++;
  }
  s.b_count_at_arm = COSMIC_ST_COUNT(cosmic_status());
  reg_write64(COSMIC_PROD_WAIT_REQ, 1);
  asm volatile ("fence iorw, iorw");
  s.b_t_sleep = mtime_now();
  c0 = read_csr(mcycle);
  publish(&s.prod_sleeping);

  do {
    asm volatile ("wfi");
    s.b_wfi_returns++;
    irq = reg_read32(COSMIC_IRQ_STATUS);
  } while (!(irq & COSMIC_IRQ_PROD_WAKE));
  s.b_mcycle_sleep = read_csr(mcycle) - c0;
  s.b_t_wake = mtime_now();
  s.b_irq_status = irq;

  id = reg_read32(PLIC_CLAIM(PLIC_M_CTX(1)));
  s.b_claim_id = id;
  for (int i = 0; i < N_EXTRA; i++) {
    cosmic_enq_poll(PATTERN_B(n));
    n++;
  }
  reg_write32(PLIC_CLAIM(PLIC_M_CTX(1)), id);
  s.b_filled = n;

  plic_disable_for_hart(1);
  write_csr(mie, 0);
  publish(&s.b_done);
  for (;;) asm volatile ("wfi");   // park (gated, nothing enabled to wake it)
}

// ------------------------------------------------------------------ hart 0
int main(void) {
  int fail = 0;

  s.h0_chicken_before = cg_read_chicken();
  cg_setup_this_hart();
  s.h0_chicken_after = cg_read_chicken();

  plic_set_priorities();
  reg_write64(COSMIC_CONS_HIGH_WM, N_A);   // others keep their defaults

  if (!wait_flag(&s.h1_ready)) { printf("cg-cosmic: TIMEOUT waiting for hart 1 setup\n"); return 1; }

  // ---- Part A ----
  publish(&s.go_a);
  if (!wait_flag(&s.cons_sleeping)) { printf("cg-cosmic: TIMEOUT part A arm\n"); return 1; }
  delay_cycles(SLEEP_DELAY_CYCLES);
  uint64_t a_t_enq_start = mtime_now();
  for (int i = 0; i < N_A; i++) cosmic_enq_poll(PATTERN_A(i));
  uint64_t a_t_enq_done = mtime_now();
  if (!wait_flag(&s.a_done)) { printf("cg-cosmic: TIMEOUT part A wake (consumer never woke)\n"); return 1; }

  // ---- Part B ----
  publish(&s.go_b);
  if (!wait_flag(&s.prod_sleeping)) { printf("cg-cosmic: TIMEOUT part B arm\n"); return 1; }
  delay_cycles(SLEEP_DELAY_CYCLES);
  int b_errors = 0, got = 0;
  int n_drain = (int)s.b_count_at_arm - PROD_LOW_DEFAULT;
  uint64_t b_t_drain_start = mtime_now();
  for (; got < n_drain; got++) {
    if (cosmic_deq_poll() != PATTERN_B(got)) b_errors++;
  }
  uint64_t b_t_drain_done = mtime_now();
  if (!wait_flag(&s.b_done)) { printf("cg-cosmic: TIMEOUT part B wake (producer never woke)\n"); return 1; }
  for (; got < s.b_filled; got++) {
    if (cosmic_deq_poll() != PATTERN_B(got)) b_errors++;
  }
  uint32_t final_count = COSMIC_ST_COUNT(cosmic_status());

  uint32_t dbg[10];
  for (int i = 0; i < 10; i++) dbg[i] = (uint32_t)reg_read64(COSMIC_DBG(i));

  // ---- Report ----
  printf("cg-cosmic: CG_ENABLE=%d\n", CG_ENABLE);
  printf("  chicken 0x7c1  hart0 0x%lx -> 0x%lx   hart1 0x%lx -> 0x%lx\n",
         s.h0_chicken_before, s.h0_chicken_after, s.h1_chicken_before, s.h1_chicken_after);
  printf("  Part A (consumer sleep): slept %lu ticks, wake %lu ticks after enqueue started (enqueue took %lu)\n",
         (unsigned long)(s.a_t_wake - s.a_t_sleep), (unsigned long)(s.a_t_wake - a_t_enq_start),
         (unsigned long)(a_t_enq_done - a_t_enq_start));
  printf("    wfi returns=%d  mcycle during sleep=%lu  irq_status=0x%x  plic claim id=%u  count at wake=%u  data errors=%d\n",
         s.a_wfi_returns, (unsigned long)s.a_mcycle_sleep, s.a_irq_status, s.a_claim_id,
         s.a_count_at_wake, s.a_data_errors);
  printf("  Part B (producer sleep): filled %u before arm, slept %lu ticks, wake %lu ticks after drain started (drain took %lu)\n",
         s.b_count_at_arm, (unsigned long)(s.b_t_wake - s.b_t_sleep), (unsigned long)(s.b_t_wake - b_t_drain_start),
         (unsigned long)(b_t_drain_done - b_t_drain_start));
  printf("    wfi returns=%d  mcycle during sleep=%lu  irq_status=0x%x  plic claim id=%u (expected %u)  total items=%d  data errors=%d  final count=%u\n",
         s.b_wfi_returns, (unsigned long)s.b_mcycle_sleep, s.b_irq_status, s.b_claim_id, s.b_prod_id,
         s.b_filled, b_errors, final_count);
  printf("  HW debug: p_wait_req=%u p_immediate=%u p_normal_wake=%u p_pending=%u p_clearing=%u\n",
         dbg[0], dbg[1], dbg[2], dbg[3], dbg[4]);
  printf("            c_wait_req=%u c_immediate=%u c_normal_wake=%u c_pending=%u c_clearing=%u\n",
         dbg[5], dbg[6], dbg[7], dbg[8], dbg[9]);

  if (s.a_not_empty_at_arm || s.a_data_errors || !(s.a_irq_status & COSMIC_IRQ_CONS_WAKE)) fail = 1;
  if (s.a_count_at_wake < N_A) fail = 1;
  if (b_errors || s.b_claim_id != s.b_prod_id || !(s.b_irq_status & COSMIC_IRQ_PROD_WAKE)) fail = 1;
  if (s.b_count_at_arm != (uint32_t)COSMIC_DEPTH || final_count != 0) fail = 1;
  if (dbg[7] < 1 || dbg[2] < 1) fail = 1;   // both wakes came from a real watermark crossing
#if CG_ENABLE
  if ((s.h0_chicken_after | s.h1_chicken_after) & CG_DISABLE_ALL) fail = 1;
#endif
  printf("cg-cosmic: %s\n", fail ? "FAIL" : "PASS");
  return fail;
}
