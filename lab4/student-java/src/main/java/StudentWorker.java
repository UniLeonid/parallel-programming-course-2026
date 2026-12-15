import org.jspecify.annotations.NullMarked;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;

@NullMarked
final class StudentWorker {

    private static final int READ_LIMIT = 100;
    private static final int WAIT_MILLIS = 5;

    static int partition(String category, int partitions) {
        return Math.floorMod(category.hashCode(), partitions);
    }

    static void map(Broker.Chunk chunk, int partitions, int level, Broker broker) throws Exception {
        Map<String, Long> sums = new HashMap<>();

        for (String row : chunk.rows()) {
            Order order = Order.parse(row);
            if (order == null) {
                broker.dlq(row);
                continue;
            }

            if (order.status() != Status.PAID) {
                continue;
            }

            if (level == 1) {
                append(broker, chunk, partitions, order.id(), order.category(), order.amount());
            } else {
                sums.merge(order.category(), order.amount(), Long::sum);
            }
        }

        for (Map.Entry<String, Long> entry : sums.entrySet()) {
            String category = entry.getKey();
            append(broker, chunk, partitions, category, category, entry.getValue());
        }

        broker.ack(chunk.tag());
    }

    static void reduce(int partition, int level, Broker broker) throws Exception {
        Map<String, Long> sums = new HashMap<>();
        Set<String> seenKeys = new HashSet<>();

        int offset = broker.offset(partition);
        while (true) {
            Broker.Batch batch = broker.read(partition, offset, READ_LIMIT);
            if (batch.state() == Broker.State.EOF) {
                break;
            }

            if (batch.state() == Broker.State.WAIT) {
                Thread.sleep(WAIT_MILLIS);
                continue;
            }

            for (Broker.Record record : batch.records()) {
                if (seenKeys.add(record.key())) {
                    sums.merge(record.category(), record.value(), Long::sum);
                }
                offset = record.offset() + 1;
            }
            broker.commit(partition, offset);
        }

        for (Map.Entry<String, Long> entry : sums.entrySet()) {
            broker.result(partition, entry.getKey(), entry.getValue());
        }
    }

    private static void append(
            Broker broker,
            Broker.Chunk chunk,
            int partitions,
            String keySuffix,
            String category,
            long value
    ) throws Exception {
        broker.append(partition(category, partitions), chunk.id() + ":" + keySuffix, category, value);
    }

    private enum Status {
        PAID,
        PENDING,
        CANCELLED
    }

    private record Order(String id, String category, long amount, Status status) {

        private static final Pattern AMOUNT = Pattern.compile("[0-9]+");

        @Nullable
        private static Order parse(String row) {
            String[] fields = row.split(",", -1);
            if (fields.length != 4 || fields[0].isBlank() || fields[1].isBlank() || !AMOUNT.matcher(fields[2]).matches()) {
                return null;
            }

            try {
                return new Order(fields[0], fields[1], Long.parseLong(fields[2]), Status.valueOf(fields[3]));
            } catch (IllegalArgumentException e) {
                // amount is out of long range or status is unknown
                return null;
            }
        }
    }
}
