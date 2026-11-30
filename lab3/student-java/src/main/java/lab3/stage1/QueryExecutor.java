package lab3.stage1;

import org.jspecify.annotations.NullMarked;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ForkJoinPool;
import java.util.concurrent.Future;
import java.util.concurrent.RecursiveAction;

@NullMarked
public interface QueryExecutor extends AutoCloseable {

    QueryResult execute(Query query);

    default void close() {

    }

    class Naive implements QueryExecutor {
        @Override
        public QueryResult execute(Query query) {
            QueryResult result = new QueryResult();
            query.searchRoutes(result, query.startFrom, query.startTo);
            return result;
        }
    }

    class Static implements QueryExecutor {

        private final int threads;
        private final ExecutorService executor;
        public final long[] counts;

        public Static(int threads) {
            if (threads < 1) {
                throw new IllegalArgumentException("threads must be >= 1");
            }

            this.threads = threads;
            executor = Executors.newFixedThreadPool(threads);
            counts = new long[threads];
        }

        @Override
        public QueryResult execute(Query query) {
            int from = query.startFrom;
            int to = query.startTo;
            int delta = to - from;

            Future<QueryResult>[] futures = new Future[threads];

            for (int i = 0; i < threads; i++) {
                int start = from + delta * i / threads;
                int end = from + delta * (i + 1) / threads;

                futures[i] = executor.submit(() -> {
                    QueryResult queryResult = new QueryResult();

                    query.searchRoutes(queryResult, start, end);

                    return queryResult;
                });
            }

            QueryResult result = null;
            for (int i = 0; i < threads; i++) {
                Future<QueryResult> future = futures[i];
                try {
                    QueryResult partialResult = future.get();
                    if (result == null) {
                        result = partialResult;
                    } else {
                        result.merge(partialResult);
                    }

                    counts[i] = partialResult.count();
                } catch (InterruptedException | ExecutionException e) {
                    throw new IllegalStateException(e);
                }
            }

            Objects.requireNonNull(result, "threads = 0");
            return result;
        }

        @Override
        public void close() {
            executor.close();
        }
    }

    class ForkJoin implements QueryExecutor {

        private final int threshold;
        private final ForkJoinPool pool;
        public long[] counts = new long[0];

        public ForkJoin(int threads, int threshold) {
            if (threshold < 1) {
                throw new IllegalArgumentException("threshold must be >= 1");
            }

            this.threshold = threshold;
            pool = new ForkJoinPool(threads);
        }

        @Override
        public QueryResult execute(Query query) {
            Map<Thread, QueryResult> results = new ConcurrentHashMap<>();
            pool.invoke(new Task(query, results, query.startFrom, query.startTo));

            QueryResult result = new QueryResult();
            for (QueryResult partialResult : results.values()) {
                result.merge(partialResult);
            }
            counts = results.values().stream()
                    .mapToLong(QueryResult::count)
                    .toArray();

            return result;
        }

        @Override
        public void close() {
            pool.close();
        }

        private class Task extends RecursiveAction {

            private final Query query;
            private final Map<Thread, QueryResult> results;
            private final int from;
            private final int to;

            private Task(Query query, Map<Thread, QueryResult> results, int from, int to) {
                this.query = query;
                this.results = results;
                this.from = from;
                this.to = to;
            }

            @Override
            protected void compute() {
                if (to - from <= threshold) {
                    QueryResult result = results.computeIfAbsent(Thread.currentThread(), thread -> new QueryResult());
                    query.searchRoutes(result, from, to);
                } else {
                    int middle = (from + to) / 2;
                    invokeAll(
                            new Task(query, results, from, middle),
                            new Task(query, results, middle, to)
                    );
                }
            }
        }
    }
}
