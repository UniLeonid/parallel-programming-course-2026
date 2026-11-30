package lab3.stage1;

import lab3.Schedule;
import org.jspecify.annotations.NullMarked;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

@NullMarked
public class Main {

    private static final int WARMUP_RUNS = 3;
    private static final int MEASURED_RUNS = 5;

    // usage: <comma-separated queries> naive | static <threads> | forkjoin <threads> <threshold>
    public static void main(String[] args) throws Exception {
        Path data = Path.of("../data");

        Schedule schedule = Schedule.open(data.resolve("schedule.bin"));
        ScheduleIndex scheduleIndex = new ScheduleIndex(schedule);

        List<String> lines = Files.readAllLines(data.resolve("queries.txt"));
        List<Integer> queryNumbers = Arrays.stream(args[0].split(",")).map(Integer::parseInt).toList();

        try (QueryExecutor executor = switch (args[1]) {
            case "naive" -> new QueryExecutor.Naive();
            case "static" -> new QueryExecutor.Static(Integer.parseInt(args[2]));
            case "forkjoin" -> new QueryExecutor.ForkJoin(Integer.parseInt(args[2]), Integer.parseInt(args[3]));
            default -> throw new IllegalArgumentException("unknown executor: " + args[1]);
        }) {
            for (int number : queryNumbers) {
                String[] parts = lines.get(number - 1).trim().split("\\s+");
                Query query = new Query(scheduleIndex, parts[0], parts[1], Integer.parseInt(parts[2]));

                for (int run = 0; run < WARMUP_RUNS; run++) {
                    executor.execute(query);
                }

                QueryResult result = null;
                long[] times = new long[MEASURED_RUNS];
                for (int run = 0; run < MEASURED_RUNS; run++) {
                    long start = System.nanoTime();
                    result = executor.execute(query);
                    times[run] = (System.nanoTime() - start) / 1_000_000;
                }
                Arrays.sort(times);
                long ms = times[MEASURED_RUNS / 2];

                System.out.printf("Q%d %s %s %d count=%d ms=%d%n", number, query.fromRaw, query.toRaw, query.day, result.count(), ms);
                System.out.print(result.format());

                long[] counts = switch (executor) {
                    case QueryExecutor.Static executorStatic -> executorStatic.counts;
                    case QueryExecutor.ForkJoin executorForkJoin -> executorForkJoin.counts;
                    default -> new long[] {result.count()};
                };
                System.err.printf("Q%d counts=%s%n", number, Arrays.toString(counts));
            }
        }
    }
}
