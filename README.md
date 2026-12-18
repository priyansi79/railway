# Railway Timetable Conflict Detection & Resolution

A Java-based discrete event and interval-scheduling simulator that models railway timetables using real clock times (`HH:MM`), detects platform/track conflicts with configurable safety headways, and reschedules conflicting trains based on priority to minimize delays.

## Overview

Railway stations and track blocks are shared resources where overlapping schedules cause operational conflicts. This project applies a **greedy interval-scheduling (earliest departure time)** baseline pass per platform/track to identify conflict-free trains, flag exact overlap durations in minutes, and shift conflicting trains in priority order to produce a conflict-free timetable.

## Features

- **Real Clock Time (`HH:MM`, 24-hour format):** Converts arrival and departure times into minutes since midnight for accurate duration and overlap calculations.
- **Overnight / Midnight-Crossing Support:** Handles trains arriving late at night and departing the next day (e.g., `23:50` → `00:15` adds `+1440` minutes when confirmed).
- **Per-Platform / Per-Track Scheduling:** Groups trains independently by resource (e.g., `PF-1`, `PF-2`) so parallel platforms run without false conflicts.
- **Configurable Safety Headway:** Enforces a minimum clearance buffer in minutes between consecutive trains on the same platform or track.
- **Priority-Aware Rescheduling:** Resolves conflicts by serving higher-priority trains first (`1 = Highest/Express` to `5 = Lowest`) while reporting:
  - Baseline conflict-free train count
  - Exact overlap minutes for each conflict
  - Original vs. rescheduled timings (`HH:MM`)
  - Total delay, delayed train count, maximum single-train delay, and priority-weighted delay score
- **Interactive CLI & Built-in Sample Mode:** Run with the preloaded morning rush timetable across `PF-1` and `PF-2`, or enter custom trains interactively.

## Algorithm & Complexity

1. **Grouping:** Partition trains by `platformOrTrack` using a `Map<String, List<Train>>`.
2. **Sorting (Activity Selection Core):** Sort each platform's trains by scheduled departure time ascending.
3. **Conflict Detection:** Perform a linear sweep comparing each train's arrival time against `previousDeparture + headway`. Any overlap is flagged with its exact duration.
4. **Delay-Minimizing Rescheduling:** Sort conflicting trains by priority (then original arrival time) and shift them to the earliest available slot (`max(arrival, latestOccupiedDeparture + headway)`).

- **Time Complexity:** $O(m \log m)$ per platform/track (dominated by sorting $m$ trains on that resource).
- **Space Complexity:** $O(n)$ for storing $n$ total trains and conflict states.

## How to Run

### Prerequisites
- Java JDK 11 or higher

### Compile and Execute
Clone or navigate to the project directory, then run:
## Sample Output

![Sample CLI output showing conflict detection and rescheduling](sampleoutput.jpeg)

```bash
javac RailwayScheduler.java && java RailwayScheduler
