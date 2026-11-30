package lab3.stage1;

import org.jspecify.annotations.NullMarked;

import java.util.Arrays;
import java.util.Comparator;
import java.util.TreeSet;
import java.util.stream.Collectors;

@NullMarked
public class QueryResult {

    public static final int MAX_SIZE = 10;

    private final TreeSet<Route> top = new TreeSet<>(Route.COMPARATOR);
    private long count;
    private int worstPrice = Integer.MAX_VALUE;

    public void add(int price, int duration, int flight1) {
        count++;
        if (shouldAdd(price)) {
            addToTop(price, duration, flight1);
        }
    }

    public void add(int price, int duration, int flight1, int flight2) {
        count++;
        if (shouldAdd(price)) {
            addToTop(price, duration, flight1, flight2);
        }
    }

    public void add(int price, int duration, int flight1, int flight2, int flight3) {
        count++;
        if (shouldAdd(price)) {
            addToTop(price, duration, flight1, flight2, flight3);
        }
    }

    public void addCount(long routes) {
        count += routes;
    }

    public boolean shouldAdd(int price) {
        return price <= worstPrice;
    }

    public void addToTop(int price, int duration, int... flightIds) {
        addToTop(new Route(price, duration, flightIds));
    }

    private void addToTop(Route route) {
        top.add(route);
        if (top.size() > MAX_SIZE) {
            top.pollLast();
        }
        if (top.size() == MAX_SIZE) {
            worstPrice = top.last().price();
        }
    }

    public void merge(QueryResult result) {
        count += result.count;
        for (Route route : result.top) {
            if (shouldAdd(route.price())) {
                addToTop(route);
            }
        }
    }

    public long count() {
        return count;
    }

    public String format() {
        StringBuilder sb = new StringBuilder();
        for (Route route : top) {
            String ids = Arrays.stream(route.flightIds())
                    .mapToObj(String::valueOf)
                    .collect(Collectors.joining("-"));

            sb.append("  ").append(route.price()).append(' ').append(route.duration()).append(' ').append(ids).append('\n');
        }
        return sb.toString();
    }

    private record Route(int price, int duration, int[] flightIds) {
        private static final Comparator<Route> COMPARATOR = Comparator
                .comparingInt(Route::price)
                .thenComparingInt(Route::duration)
                .thenComparing(Route::flightIds, Arrays::compare);
    }
}
