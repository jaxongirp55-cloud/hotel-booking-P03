
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

public class HotelBooking {
    static final Room R7 = new Room("R7", "Standard");
    static final Room R8 = new Room("R8", "Deluxe");
    static final Guest MAYA = new Guest("Maya", "maya@example.com");
    static final Guest OMAR = new Guest("Omar", "omar@example.com");
    static final Guest NORA = new Guest("Nora", "nora@example.com");

    public static void main(String[] args) throws InterruptedException {
        if (List.of(args).contains("--race")) runRace(); else runDemo();
    }

    static void runDemo() {
        ReservationStore store = new ReservationStore();
        EmailSender email = new EmailSender();
        BookingService service = new BookingService(List.of(R7, R8), store, email);

        System.out.println("Free rooms 12-14 Nov: " + names(service.findFreeRooms(nov(12, 14))));
        System.out.println("Maya books R7 12-14 Nov: " + service.reserve(MAYA, R7, nov(12, 14)));
        System.out.println("Omar books R7 13-15 Nov: " + service.reserve(OMAR, R7, nov(13, 15)));
        System.out.println("Nora books R7 14-16 Nov: " + service.reserve(NORA, R7, nov(14, 16)));
        System.out.println("Omar books R8 15-15 Nov: " + service.reserve(OMAR, R8, nov(15, 15)));
        System.out.println("Free rooms 12-14 Nov: " + names(service.findFreeRooms(nov(12, 14))));
        System.out.println("Maya cancels R101: " + boolText(service.cancel("R101")));
        System.out.println("Free rooms 12-14 Nov: " + names(service.findFreeRooms(nov(12, 14))));
        System.out.println("Confirmation emails sent: " + email.sent());
    }

    static void runRace() throws InterruptedException {
        ReservationStore store = new ReservationStore();
        // Each request now spends half a second between checking and saving.
        BookingService service = new BookingService(List.of(R7, R8), store, new EmailSender(), 500);
        DateRange stay = nov(12, 14);
        BookingResult[] results = new BookingResult[2];

        System.out.println("Maya and Omar both book R7 for 12-14 Nov at the same moment...");
        Thread mayaRequest = new Thread(() -> results[0] = service.reserve(MAYA, R7, stay));
        Thread omarRequest = new Thread(() -> results[1] = service.reserve(OMAR, R7, stay));
        mayaRequest.start();
        Thread.sleep(100); // Omar clicks a moment after Maya
        omarRequest.start();
        mayaRequest.join();
        omarRequest.join();

        System.out.println("Maya: " + results[0]);
        System.out.println("Omar: " + results[1]);
        int confirmed = store.countConfirmed(R7, stay);
        System.out.println("Confirmed reservations for R7 on 12-14 Nov: " + confirmed);
        System.out.println(confirmed > 1
            ? "Double booking! Both requests checked before either one saved."
            : "Only one guest has R7.");
    }

    static DateRange nov(int checkIn, int checkOut) {
        return new DateRange(LocalDate.of(2026, 11, checkIn), LocalDate.of(2026, 11, checkOut));
    }

    static String names(List<Room> rooms) {
        return rooms.stream().map(Room::number).collect(Collectors.joining(", "));
    }

    // Java prints booleans as true/false; the course output says True, so the demo spells it out.
    static String boolText(boolean value) {
        return value ? "True" : "False";
    }
}

// The stay: check-in day included, check-out day excluded (half-open).
record DateRange(LocalDate checkIn, LocalDate checkOut) {
    boolean isValid() {
        return checkOut.isAfter(checkIn);
    }

    // Two stays overlap when they share at least one night.
    boolean overlaps(DateRange other) {
        return checkIn.isBefore(other.checkOut) && other.checkIn.isBefore(checkOut);
    }
}

record Guest(String name, String email) {}

record Room(String number, String type) {}

enum ReservationStatus { CONFIRMED, CANCELLED }

class Reservation {
    private final String id;
    private final Guest guest;
    private final Room room;
    private final DateRange stay;
    private ReservationStatus status = ReservationStatus.CONFIRMED;

    Reservation(String id, Guest guest, Room room, DateRange stay) {
        this.id = id;
        this.guest = guest;
        this.room = room;
        this.stay = stay;
    }

    String id() {
        return id;
    }

    // A reservation blocks a request when it is still Confirmed for the same room and shares a night.
    boolean blocks(Room room, DateRange stay) {
        return status == ReservationStatus.CONFIRMED && this.room.equals(room) && this.stay.overlaps(stay);
    }

    boolean cancel() {
        if (status == ReservationStatus.CANCELLED) return false;
        status = ReservationStatus.CANCELLED;
        return true;
    }

    // R5 · View: what reception sees when it looks a reservation up by id.
    @Override
    public String toString() {
        return id + ": " + guest.name() + ", " + room.number() + ", "
            + stay.checkIn() + " to " + stay.checkOut() + ", " + status;
    }
}

// Keeps reservations in a list. A later practice replaces it with a database.
class ReservationStore {
    private final List<Reservation> rows = new ArrayList<>();

    int count() {
        return rows.size();
    }

    boolean hasOverlap(Room room, DateRange stay) {
        return rows.stream().anyMatch(row -> row.blocks(room, stay));
    }

    void save(Reservation reservation) {
        rows.add(reservation);
    }

    // Returns null when no reservation has that id.
    Reservation find(String id) {
        return rows.stream().filter(row -> row.id().equals(id)).findFirst().orElse(null);
    }

    int countConfirmed(Room room, DateRange stay) {
        return (int) rows.stream().filter(row -> row.blocks(room, stay)).count();
    }
}

// Simulated: sends nothing and needs no network. P04 moves this dependency behind an interface.
class EmailSender {
    private int sent;

    int sent() {
        return sent;
    }

    void sendConfirmation(Reservation reservation) {
        sent++;
    }
}

record BookingResult(String outcome, String reservationId) {
    BookingResult(String outcome) {
        this(outcome, null);
    }

    @Override
    public String toString() {
        return reservationId == null ? outcome : outcome + " " + reservationId;
    }
}

class BookingService {
    private final List<Room> rooms;
    private final ReservationStore store;
    private final EmailSender email;
    private final int slowStepMs;

    BookingService(List<Room> rooms, ReservationStore store, EmailSender email) {
        this(rooms, store, email, 0);
    }

    BookingService(List<Room> rooms, ReservationStore store, EmailSender email, int slowStepMs) {
        this.rooms = rooms;
        this.store = store;
        this.email = email;
        this.slowStepMs = slowStepMs;
    }

    List<Room> findFreeRooms(DateRange stay) {
        return rooms.stream().filter(room -> !store.hasOverlap(room, stay)).toList();
    }

    BookingResult reserve(Guest guest, Room room, DateRange stay) {
        if (!stay.isValid()) return new BookingResult("InvalidDates");
        if (store.hasOverlap(room, stay)) return new BookingResult("Unavailable");

        pause(); // does nothing normally; the race demo makes this step slow

        Reservation reservation = new Reservation("R" + (101 + store.count()), guest, room, stay);
        store.save(reservation);
        email.sendConfirmation(reservation);
        return new BookingResult("Accepted", reservation.id());
    }

    // R5 · View: return the reservation details for a known id, or null if not found.
    Reservation viewBooking(String reservationId) {
        return store.find(reservationId);
    }

    boolean cancel(String reservationId) {
        Reservation reservation = store.find(reservationId);
        return reservation != null && reservation.cancel();
    }

    private void pause() {
        try {
            Thread.sleep(slowStepMs);
        } catch (InterruptedException interrupted) {
            Thread.currentThread().interrupt();
        }
    }
}
