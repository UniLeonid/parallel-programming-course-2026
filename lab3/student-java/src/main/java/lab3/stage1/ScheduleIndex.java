package lab3.stage1;

import lab3.Schedule;
import org.jspecify.annotations.NullMarked;

import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

@NullMarked
public class ScheduleIndex {

    private static final Flight[] EMPTY_FLIGHTS = new Flight[0];
    private static final int[] EMPTY_PRICES = new int[0];

    public final Schedule schedule;
    private final DepartureIndex[] departures;

    public ScheduleIndex(Schedule schedule) {
        this.schedule = schedule;
        departures = new DepartureIndex[schedule.nAirports];

        buildDepartures();
    }

    // Public

    public DepartureIndex from(int airport) {
        return departures[airport];
    }


    public static int firstIndexDepartureAtOrLater(Flight[] flights, int minute) {
        int left = 0, right = flights.length;
        while (left < right) {
            int cursor = (left + right) / 2;
            if (flights[cursor].departure() < minute) {
                left = cursor + 1;
            } else {
                right = cursor;
            }
        }
        return left;
    }

    // Internal

    private void buildDepartures() {
        Map<Integer, List<Flight>> flightsByOrigin = IntStream.range(0, schedule.nFlights)
                .mapToObj(i -> new Flight(i, schedule.from(i), schedule.to(i), schedule.dep(i), schedule.arr(i), schedule.price(i)))
                .collect(Collectors.groupingBy(Flight::origin));

        for (int airport = 0; airport < schedule.nAirports; airport++) {
            departures[airport] = buildDeparture(flightsByOrigin.getOrDefault(airport, List.of()));
        }
    }

    private DepartureIndex buildDeparture(List<Flight> flights) {
        Flight[] all = flights.stream()
                .sorted(Comparator.comparingInt(Flight::departure))
                .toArray(Flight[]::new);

        Map<Integer, List<Flight>> byDestination = Arrays.stream(all)
                .collect(Collectors.groupingBy(Flight::destination));

        Flight[][] toDestination = new Flight[schedule.nAirports][];
        Arrays.fill(toDestination, EMPTY_FLIGHTS);
        int[][] pricesToDestination = new int[schedule.nAirports][];
        Arrays.fill(pricesToDestination, EMPTY_PRICES);

        byDestination.forEach((destination, list) -> {
            toDestination[destination] = list.toArray(Flight[]::new);
            pricesToDestination[destination] = list.stream().mapToInt(Flight::price).toArray();
        });

        return new DepartureIndex(all, toDestination, pricesToDestination);
    }

    public record DepartureIndex(Flight[] all, Flight[][] destinationIndex, int[][] destinationPrices) {

        public Flight[] to(int destination) {
            return destinationIndex[destination];
        }

        public int[] pricesTo(int destination) {
            return destinationPrices[destination];
        }
    }

    public record Flight(int id, int origin, int destination, int departure, int arrival, int price) {

        public int duration() {
            return arrival - departure;
        }
    }
}
