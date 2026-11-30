package lab3.stage1;

import org.jspecify.annotations.NullMarked;

@NullMarked
public class Query {

    private static final int MIN_TRANSFER_TIME = 60;
    private static final int MAX_TRANSFER_TIME = 360;
    public final ScheduleIndex scheduleIndex;

    public final String fromRaw;
    public final String toRaw;
    public final int from;
    public final int to;
    public final int day;

    public final ScheduleIndex.Flight[] startFlights;
    public final int startFrom;
    public final int startTo;

    public Query(ScheduleIndex scheduleIndex, String from, String to, int day) {
        this.scheduleIndex = scheduleIndex;

        fromRaw = from;
        toRaw = to;
        this.from = scheduleIndex.schedule.airportId(fromRaw);
        this.to = scheduleIndex.schedule.airportId(toRaw);

        this.day = day;

        startFlights = scheduleIndex.from(this.from).all();
        startFrom = ScheduleIndex.firstIndexDepartureAtOrLater(startFlights, day * 1440);
        startTo = ScheduleIndex.firstIndexDepartureAtOrLater(startFlights, (day + 1) * 1440);
    }

    public void searchRoutes(QueryResult result, int from1, int to1) {
        for (int i = from1; i < to1; i++) {
            ScheduleIndex.Flight flight1 = startFlights[i];

            int a = flight1.destination();
            if (a == to) {
                result.add(flight1.price(), flight1.duration(), flight1.id());
            } else {
                ScheduleIndex.Flight[] flights2 = scheduleIndex.from(a).all();
                int from2 = ScheduleIndex.firstIndexDepartureAtOrLater(flights2, flight1.arrival() + MIN_TRANSFER_TIME);
                int to2 = ScheduleIndex.firstIndexDepartureAtOrLater(flights2, flight1.arrival() + MAX_TRANSFER_TIME + 1);
                for (int j = from2; j < to2; j++) {
                    ScheduleIndex.Flight flight2 = flights2[j];
                    int b = flight2.destination();
                    if (b == from) {
                        // flights cycle
                        continue;
                    } else if (b == to) {
                        result.add(
                                flight1.price() + flight2.price(),
                                flight2.arrival() - flight1.departure(),
                                flight1.id(), flight2.id()
                        );
                    } else {
                        ScheduleIndex.DepartureIndex departuresB = scheduleIndex.from(b);
                        ScheduleIndex.Flight[] flights3 = departuresB.to(to);
                        int[] prices3 = departuresB.pricesTo(to);
                        int from3 = ScheduleIndex.firstIndexDepartureAtOrLater(flights3, flight2.arrival() + MIN_TRANSFER_TIME);
                        int to3 = ScheduleIndex.firstIndexDepartureAtOrLater(flights3, flight2.arrival() + MAX_TRANSFER_TIME + 1);

                        result.addCount(to3 - from3);
                        int price12 = flight1.price() + flight2.price();
                        for (int k = from3; k < to3; k++) {
                            int price = price12 + prices3[k];
                            if (result.shouldAdd(price)) {
                                ScheduleIndex.Flight flight3 = flights3[k];
                                result.addToTop(
                                        price,
                                        flight3.arrival() - flight1.departure(),
                                        flight1.id(), flight2.id(), flight3.id()
                                );
                            }
                        }
                    }
                }
            }
        }
    }
}
