# Lab-06 Task 1: processes and threads

## Hardware

| Item | Value |
|---|---|
| CPU | 13th Gen Intel Core i5-13420H |
| Cores / logical CPUs | 8 / 12 |
| RAM | 15.6 GB |
| OS | Windows 11 Home Single Language (10.0.26300) |
| JDK | 25 (25+37-LTS-3491) |

Data set: `data-big` (20,000 rows per branch per day, seed 42). Chain revenue: 20381127.20.

## Pool mode and virtual mode

| Measurement | pool | virtual |
|---|---:|---:|
| Java threads after a run / peak | 7 / 19 | 20 / 20 |
| `jcmd Thread.print` entries | 39 | 40 |
| OS threads | 41 | 44 |
| Memory (working set) | 1931 MB | 1981 MB |
| CPU % during a run | 83 | 87 |
| CPU time used (120 s run) | 1,204,250 ms | 1,231,687 ms |

CPU % for pool mode was read in Task Manager; for virtual mode it is a 5-second average from `Get-Process`.
The measurements come from several runs with the same settings.

## Threads in the dump, by kind

| Kind | pool | virtual |
|---|---:|---:|
| Executor threads | 12 (`pool-N-thread-N`) | 12 (`ForkJoinPool-N-worker-N`) |
| Garbage collector (`GC Thread#N`, `G1 ...`) | 14 | 14 |
| JIT compiler (`C1` / `C2 CompilerThread`) | 2 | 2 |
| `main` | 1 | 1 |
| Other JVM helpers | 10 | 11 |
| **Total** | **39** | **40** |

`thread-dump.txt` is the pool-mode dump.

## Questions

**(a) Why does the OS show more threads than "java threads"?**

The two counters don't count the same things. "Java threads" counts the threads that Java's management tool reports: main, your pool threads and a few Java helpers. The OS counts every thread in the process, including the JVM's internal ones:

- GC threads clean up unused memory.
- JIT compiler threads (C1/C2) turn frequently used code into fast machine code.

**(b) Which threads are yours?**

The threads our program creates to do the report work.

- Pool mode: the 12 `pool-N-thread-N` threads, plus `main`, which runs our code and waits for the results.
- Virtual mode: one virtual thread per file (90 files). They do not appear in this dump. The 12 `ForkJoinPool` threads are carriers that run them.

**(c) Why is "CPU time used" much larger than the wall time of the run?**

Wall time is what a clock shows. CPU time adds up the time of every CPU that was working. In the pool run, 1,204 s of CPU time in about 120 s means that about 10 of our 12 logical CPUs were busy on average. This includes our threads, the GC threads and the JIT compiler threads.
