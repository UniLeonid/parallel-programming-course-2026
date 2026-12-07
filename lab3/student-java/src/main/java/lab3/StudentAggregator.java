package lab3;

import org.jspecify.annotations.NullMarked;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.Semaphore;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

/** Your stage 2 solution. Run: ./run.sh --impl lab3.StudentAggregator --rate 100 */
@NullMarked
public class StudentAggregator implements Aggregator {

    private static final long NANOS_BORDER = TimeUnit.MILLISECONDS.toNanos(20);

    private final Map<String, Semaphore> limits = new HashMap<>();
    private final AirlineClient client;
    private final ExecutorService executor;

    public StudentAggregator(Kit kit) {
        this(kit, Executors.newFixedThreadPool(kit.intOption("pool", 200)));
    }

    protected StudentAggregator(Kit kit, ExecutorService executor) {
        this.executor = executor;
        client = kit.client();

        for (String airline : kit.limits().keySet()) {
            limits.put(airline, new Semaphore(kit.limit(airline)));
        }
    }

    @Override
    public CompletableFuture<Answer> search(Search search) {
        Map<PriceKey, PriceResult> results = new ConcurrentHashMap<>();

        Set<PriceKey> keys = search.routes().stream()
                .flatMap(route -> route.flights().stream())
                .map(Flight::priceKey)
                .collect(Collectors.toSet());

        CompletableFuture<Void> priced = new CompletableFuture<>();
        AtomicInteger keysLeft = new AtomicInteger(keys.size());
        List<Future<?>> tasks = keys.stream()
                .<Future<?>>map(key -> executor.submit(() -> {
                    try {
                        price(search, key, results);
                    } finally {
                        if (keysLeft.decrementAndGet() == 0) {
                            priced.complete(null);
                        }
                    }
                }))
                .toList();

        return priced.orTimeout(remainingNanos(search), TimeUnit.NANOSECONDS)
                .handle((ignored, timeout) -> {
                    tasks.forEach(task -> task.cancel(true));

                    List<Answer.RouteResult> routeResults = search.routes().stream()
                            .map(route -> routeResult(route, results))
                            .toList();
                    return Answer.of(search, routeResults);
                });
    }

    private void price(Search search, PriceKey key, Map<PriceKey, PriceResult> results) {
        Semaphore limit = limits.get(key.airline());
        try {
            PriceResult result;
            do {
                if (remainingNanos(search) <= 0 || !limit.tryAcquire(remainingNanos(search), TimeUnit.NANOSECONDS)) {
                    return;
                }

                try {
                    result = client.get(key, search.id(), search.remaining());
                } finally {
                    limit.release();
                }
            } while (result.kind() == PriceResult.Kind.ERR);

            if (result.ok()) {
                results.put(key, result);
            }
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }

    private static long remainingNanos(Search search) {
        return search.remainingNanos() - NANOS_BORDER;
    }

    private static Answer.RouteResult routeResult(Search.Route route, Map<PriceKey, PriceResult> results) {
        int price = 0;
        boolean priced = true;

        for (Flight flight : route.flights()) {
            PriceResult result = results.get(flight.priceKey());
            if (result == null) {
                priced = false;
                continue;
            }

            int flightPrice = result.priceOf(flight.id());
            if (flightPrice < 0) {
                return Answer.RouteResult.NO_SEATS;
            }

            price += flightPrice;
        }

        return priced ? Answer.RouteResult.priced(price) : Answer.RouteResult.UNPRICED;
    }

    @Override
    public void close() {
        executor.shutdownNow();
    }

}
