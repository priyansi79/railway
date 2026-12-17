import java.util.*;

public class RailwayScheduler {

    static class Train {
        int id;
        String trainNumber;
        String name;
        String category;          // Express, Passenger, Local/MEMU, Freight
        String platformOrTrack;   // e.g., PF-1, PF-2, Up-Line
        int arrivalMin;           // Scheduled arrival in minutes from 00:00
        int departureMin;         // Scheduled departure in minutes from 00:00
        int priority;             // 1 (Highest) to 5 (Lowest)

        boolean acceptedInBase;
        int reschedArrivalMin;
        int reschedDepartureMin;
        int delayMin;

        Train(int id, String trainNumber, String name, String category, String platformOrTrack,
              int arrivalMin, int departureMin, int priority) {
            this.id = id;
            this.trainNumber = trainNumber;
            this.name = name;
            this.category = category;
            this.platformOrTrack = platformOrTrack;
            this.arrivalMin = arrivalMin;
            this.departureMin = departureMin;
            this.priority = priority;

            this.reschedArrivalMin = this.arrivalMin;
            this.reschedDepartureMin = this.departureMin;
            this.delayMin = 0;
        }
        int effectiveDepartureMin() {
            return (departureMin < arrivalMin) ? (departureMin + 1440) : departureMin;
        }
        int stayDurationMin() {
            return Math.max(0, effectiveDepartureMin() - arrivalMin);
        }
    }

    static int parseTimeToMinutes(String hhmm) {
        String[] parts = hhmm.trim().split(":");
        if (parts.length != 2) {
            throw new IllegalArgumentException("Use HH:MM format (e.g., 07:45)");
        }
        int hours = Integer.parseInt(parts[0].trim());
        int minutes = Integer.parseInt(parts[1].trim());
        if (hours < 0 || hours > 23 || minutes < 0 || minutes > 59) {
            throw new IllegalArgumentException("Hours must be 00-23 and minutes 00-59");
        }
        return hours * 60 + minutes;
    }

    static String formatMinutes(int totalMinutes) {
        int days = totalMinutes / 1440;
        int dayMinutes = ((totalMinutes % 1440) + 1440) % 1440;
        int hh = dayMinutes / 60;
        int mm = dayMinutes % 60;
        String base = String.format("%02d:%02d", hh, mm);
        return (days > 0) ? (base + " (+" + days + "d)") : base;
    }

    static int readValidTime(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            String input = sc.nextLine().trim();
            try {
                return parseTimeToMinutes(input);
            } catch (Exception e) {
                System.out.println("  Invalid time (" + e.getMessage() + "). Try again.");
            }
        }
    }

    static int readNonNegInt(Scanner sc, String prompt) {
        while (true) {
            System.out.print(prompt);
            try {
                int val = Integer.parseInt(sc.nextLine().trim());
                if (val >= 0) return val;
            } catch (NumberFormatException ignored) {}
            System.out.println("  Please enter a non-negative whole number.");
        }
    }

    static List<Train> sampleStationTimetable() {
        return Arrays.asList(
            new Train(1, "12004", "Lucknow Shatabdi", "Express", "PF-1",
                    parseTimeToMinutes("23:50"), parseTimeToMinutes("00:05"), 1),
            new Train(2, "54251", "Barabanki MEMU", "Local/MEMU", "PF-1",
                    parseTimeToMinutes("07:18"), parseTimeToMinutes("07:22"), 3),
            new Train(3, "15008", "Krishak Exp", "Express", "PF-2",
                    parseTimeToMinutes("07:17"), parseTimeToMinutes("07:23"), 1),
            new Train(4, "64203", "Gomti Passenger", "Passenger", "PF-1",
                    parseTimeToMinutes("07:24"), parseTimeToMinutes("07:29"), 2),
            new Train(5, "99102", "Container Goods", "Freight", "PF-2",
                    parseTimeToMinutes("07:25"), parseTimeToMinutes("07:33"), 4)
        );
    }

    // Runs your end-time greedy interval algorithm + priority-aware delay minimization on ONE platform/track
    static void schedulePlatform(String resourceName, List<Train> platformTrains, int headwayMin) {
        System.out.println("\n=======================================================");
        System.out.println("PLATFORM / TRACK: " + resourceName + " (" + platformTrains.size() + " train(s))");
        System.out.println("=======================================================");

        // Step 1: Sort intervals by scheduled departure time ascending
        platformTrains.sort(Comparator.comparingInt((Train t) -> t.departureMin)
                .thenComparingInt(t -> t.arrivalMin));

        System.out.println("[Sorted by Scheduled Departure]");
        for (Train t : platformTrains) {
            System.out.printf("  #%s %-18s | Arr: %s | Dep: %s (%2d min) | P%d%n",
                    t.trainNumber, t.name,
                    formatMinutes(t.arrivalMin), formatMinutes(t.departureMin),
                    t.stayDurationMin(), t.priority);
        }

        // Step 2: Greedy non-overlapping baseline pass & conflict detection
        int baselineCount = 1;
        int prevDepartureMin = platformTrains.get(0).departureMin;
        platformTrains.get(0).acceptedInBase = true;

        System.out.println("\n[Conflict Scan — Headway: " + headwayMin + " min]");
        Train first = platformTrains.get(0);
        System.out.printf("  [BASELINE] #%s %s (Arr %s - Dep %s); next clear at %s%n",
                first.trainNumber, first.name,
                formatMinutes(first.arrivalMin), formatMinutes(first.departureMin),
                formatMinutes(prevDepartureMin + headwayMin));

        for (int i = 1; i < platformTrains.size(); i++) {
            Train curr = platformTrains.get(i);
            int earliestClearMin = prevDepartureMin + headwayMin;

            if (curr.arrivalMin >= earliestClearMin) {
                baselineCount++;
                curr.acceptedInBase = true;
                prevDepartureMin = curr.departureMin;
                System.out.printf("  [CLEAR]    #%s %s arrives %s (>= %s)%n",
                        curr.trainNumber, curr.name,
                        formatMinutes(curr.arrivalMin), formatMinutes(earliestClearMin));
            } else {
                int overlapMin = earliestClearMin - curr.arrivalMin;
                curr.acceptedInBase = false;
                System.out.printf("  [CONFLICT] #%s %s wants Arr %s, but %s clears at %s (%d min overlap)%n",
                        curr.trainNumber, curr.name,
                        formatMinutes(curr.arrivalMin), resourceName,
                        formatMinutes(earliestClearMin), overlapMin);
            }
        }

        System.out.println("  -> Conflict-free baseline on " + resourceName + ": "
                + baselineCount + " of " + platformTrains.size());

        // Step 3: Reschedule conflicting trains in priority order to minimize delay
        List<Train> conflicting = new ArrayList<>();
        int latestOccupiedDeparture = first.departureMin;

        for (Train t : platformTrains) {
            if (t.acceptedInBase) {
                latestOccupiedDeparture = Math.max(latestOccupiedDeparture, t.departureMin);
            } else {
                conflicting.add(t);
            }
        }

        conflicting.sort(Comparator.comparingInt((Train t) -> t.priority)
                .thenComparingInt(t -> t.arrivalMin));

        for (Train t : conflicting) {
            int span = t.stayDurationMin();
            int newArrival = Math.max(t.arrivalMin, latestOccupiedDeparture + headwayMin);
            t.reschedArrivalMin = newArrival;
            t.reschedDepartureMin = newArrival + span;
            t.delayMin = Math.max(0, newArrival - t.arrivalMin);
            latestOccupiedDeparture = Math.max(latestOccupiedDeparture, t.reschedDepartureMin);
        }

        // Step 4: Print platform schedule sorted by rescheduled arrival time
        platformTrains.sort(Comparator.comparingInt((Train t) -> t.reschedArrivalMin)
                .thenComparingInt(t -> t.reschedDepartureMin));

        System.out.println("\n[Rescheduled Timetable for " + resourceName + "]");
        for (Train t : platformTrains) {
            String status = (t.delayMin == 0)
                    ? "On time"
                    : ("+" + t.delayMin + " min delay");
            System.out.printf("  #%s %-18s | P%d | Orig: %s->%s | New: %s->%s | %s%n",
                    t.trainNumber, t.name, t.priority,
                    formatMinutes(t.arrivalMin), formatMinutes(t.departureMin),
                    formatMinutes(t.reschedArrivalMin), formatMinutes(t.reschedDepartureMin), status);
        }
    }

    public static void main(String[] args) {
        Scanner sc = new Scanner(System.in);

        System.out.println("=== Multi-Platform Railway Timetable Scheduler (Arrival & Departure HH:MM) ===");
        System.out.print("Load sample station timetable across PF-1 and PF-2? (y/n): ");
        String useSample = sc.nextLine().trim().toLowerCase();

        int headwayMin;
        List<Train> allTrains = new ArrayList<>();

        if (useSample.equals("y") || useSample.equals("yes")) {
            headwayMin = 3;
            allTrains.addAll(sampleStationTimetable());
            System.out.println("Loaded 5 sample trains across PF-1 and PF-2 (" + headwayMin + "-min headway).");
        } else {
            int n = readNonNegInt(sc, "Enter number of trains: ");
            headwayMin = readNonNegInt(sc, "Enter minimum safety headway/buffer in minutes (e.g., 3): ");

            for (int i = 0; i < n; i++) {
                System.out.println("\n--- Train " + (i + 1) + " of " + n + " ---");
                System.out.print("Train Number: ");
                String num = sc.nextLine().trim();
                if (num.isEmpty()) num = String.valueOf(2000 + i + 1);

                System.out.print("Train Name: ");
                String name = sc.nextLine().trim();
                if (name.isEmpty()) name = "Train-" + (i + 1);

                System.out.print("Category (Express / Passenger / Local / Freight): ");
                String category = sc.nextLine().trim();
                if (category.isEmpty()) category = "General";

                System.out.print("Platform / Track (e.g., PF-1, PF-2, Loop-1): ");
                String pf = sc.nextLine().trim().toUpperCase();
                if (pf.isEmpty()) pf = "PF-1";

                int arrMin = readValidTime(sc, "Scheduled Arrival Time (HH:MM, 24h): ");
                int depMin = readValidTime(sc, "Scheduled Departure Time (HH:MM, 24h): ");
                if (depMin <= arrMin) {
                    System.out.print("Departure is earlier/same clock time as arrival. Does it depart the NEXT day? (y/n): ");
                    String nextDay = sc.nextLine().trim().toLowerCase();
                    if (nextDay.equals("y") || nextDay.equals("yes")) {
                        depMin += 1440;
                    }else
                        {
                        System.out.println("  Keeping same-day departure (" + formatMinutes(depMin) + ").");
                    }
                }

                int priority = 2;
                while (true) {
                    System.out.print("Priority (1 = Highest/Express, 2 = Medium, 3 = Low, 4 = Freight): ");
                    try {
                        priority = Integer.parseInt(sc.nextLine().trim());
                        if (priority >= 1 && priority <= 5) break;
                    } catch (NumberFormatException ignored) {}
                    System.out.println("  Enter a priority between 1 and 5.");
                }

                allTrains.add(new Train(i + 1, num, name, category, pf, arrMin, depMin, priority));
            }
        }

        if (allTrains.isEmpty()) {
            System.out.println("No trains to schedule.");
            sc.close();
            return;
        }

        Map<String, List<Train>> byPlatform = new LinkedHashMap<>();
        for (Train t : allTrains) {
            byPlatform.computeIfAbsent(t.platformOrTrack, k -> new ArrayList<>()).add(t);
        }

        for (Map.Entry<String, List<Train>> entry : byPlatform.entrySet()) {
            schedulePlatform(entry.getKey(), entry.getValue(), headwayMin);
        }

        int totalDelay = 0;
        int weightedDelay = 0;
        int delayedCount = 0;
        int maxDelay = 0;

        for (Train t : allTrains) {
            totalDelay += t.delayMin;
            if (t.delayMin > 0) {
                delayedCount++;
                maxDelay = Math.max(maxDelay, t.delayMin);
            }
            int weight = Math.max(1, 6 - t.priority);
            weightedDelay += weight * t.delayMin;
        }

        System.out.println("\n=======================================================");
        System.out.println("STATION-WIDE DELAY SUMMARY");
        System.out.println("=======================================================");
        System.out.println("Platforms/Tracks Monitored : " + byPlatform.size());
        System.out.println("Total Trains               : " + allTrains.size());
        System.out.println("Delayed Trains             : " + delayedCount);
        System.out.println("Total Delay Across Station : " + totalDelay + " min");
        System.out.println("Maximum Single-Train Delay : " + maxDelay + " min");
        System.out.println("Priority-Weighted Delay    : " + weightedDelay);

        sc.close();
    }
}
