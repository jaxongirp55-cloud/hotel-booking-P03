# P03 · Hotel booking, first version (Java)

Everything is in one file, `HotelBooking.java`. Reservations are kept in memory, so restarting clears them. There is no Spring Boot, database, REST API or external library.

## Run on Windows (VS Code or any terminal)

1. Install a JDK, version 17 or newer, and check it:

   ```text
   java --version
   ```

2. Extract `hotel-booking-P03.zip`, then in VS Code use **File → Open Folder** and choose the `hotel-booking` folder. Open a terminal (**Terminal → New Terminal**); it opens inside the folder.

3. Run the programs. Java runs the source file directly, so no build step is needed:

   ```text
   java HotelBooking.java
   java HotelBooking.java --race
   ```

### Normal demo output

```text
Free rooms 12-14 Nov: R7, R8
Maya books R7 12-14 Nov: Accepted R101
Omar books R7 13-15 Nov: Unavailable
Nora books R7 14-16 Nov: Accepted R102
Omar books R8 15-15 Nov: InvalidDates
Free rooms 12-14 Nov: R8
Maya cancels R101: True
Free rooms 12-14 Nov: R7, R8
Confirmation emails sent: 2
```

### Race demo output (`--race`)

```text
Maya and Omar both book R7 for 12-14 Nov at the same moment...
Maya: Accepted R101
Omar: Accepted R102
Confirmed reservations for R7 on 12-14 Nov: 2
Double booking! Both requests checked before either one saved.
```

The double booking is **intentional**. P03 demonstrates the race condition; the proper database-level fix belongs to P09.

## Opening the diagrams

Open `docs/diagrams.drawio` at <https://app.diagrams.net> (File → Open from → Device), or with the draw.io extension in VS Code. It has five editable pages: Use cases, Classes, Sequence - book, Sequence - cancel, Activity - book. The diagrams use the activity sheet's language-neutral method names (`HasOverlap`); the Java code uses the same names in camelCase (`hasOverlap`).

## Files

```text
hotel-booking/
├── docs/
│   ├── requirements.md     R1–R5: description, Check, Proof; R3 has five examples
│   ├── design-notes.md     Why design before code, Where the methods live,
│   │                       Activity traces, Prediction, The race
│   └── diagrams.drawio     5 pages: Use cases, Classes,
│                           Sequence - book, Sequence - cancel, Activity - book
├── HotelBooking.java       the program (DateRange, Guest, Room, Reservation,
│                           ReservationStatus, ReservationStore, BookingService,
│                           EmailSender, BookingResult)
└── README.md               this file
```

## Difference from the Java reference

The reference implementation did not expose R5 through `BookingService`. This version includes `viewBooking(String id)`, which returns the matching reservation (or `null` when the id is unknown). `Reservation.toString()` displays its id, guest, room, dates and status. The normal demo output remains unchanged.

## Verification report

Run on JDK 21 (Linux), from the extracted ZIP:

- `java HotelBooking.java` printed exactly the nine expected lines (compared line by line).
- `java HotelBooking.java --race` printed the five expected lines: two Confirmed reservations for R7, 12–14 Nov.
- R5 is exposed as `BookingService.viewBooking(String id)`; it returns the matching reservation or `null` for an unknown id. `Reservation.toString()` displays all requested booking details.
- A separate throwaway test confirmed the R5 lookup and the two R8 examples in requirements.md (R8 booked 20–22: 22–24 Accepted, 21–23 Unavailable).
- `diagrams.drawio`: well-formed XML, exactly five pages with the required names. Use cases: 2 actors outside and 4 use cases fully inside the boundary, 8 association lines; actor and use-case shapes do not overlap. Classes: 8 boxes, 7 relationships. Each sequence page: 4 lifelines, 6 numbered messages in top-to-bottom order. Activity: 1 start, 2 decisions each with Yes/No, 1 end. A script found no overlapping shapes and no crossing connectors.
- **Not verified:** I could not open the file in diagrams.net itself in my environment, so the visual appearance (label placement, routing) was checked by geometry only. Open it once and use Arrange → Layout if you want to nudge anything.
