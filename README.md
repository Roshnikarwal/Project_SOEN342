# Project_SOEN342
## Team Members

| Name | Student ID |
|------|------------|
| Roshni Karwal | 40290739 |
| Anastasia Bondarenko | 40317398 |
| Chahd Hamada | 40274678 |

## Run the application

Requirements: Java 17 or later and Maven.

Open PowerShell in the project root (`Project_SOEN342`) and run the application with Maven:

```powershell
mvn compile exec:java -Dexec.mainClass=app.Main
```

The first run starts with an empty database. To search the sample availability, choose **4. Import availability from CSV** and enter `csv/availability.csv`, then choose **2. Search availability**. Choose **3. Make availability** to create slots during the current run. Use **5. Export availability to CSV** to share availability with others.

For a basic consultation flow, book an appointment, choose **11. Register patient arrival**, then **12. Record consultation**. Choose **13. View patient clinical record** to see its entries. Referrals can be created and assigned to an appointment with option **10**.

To try the waiting list, use **18** to add a request with a professional or specialty and date range. Book an appointment in that slot, then cancel it with **7**. The app offers the released slot to the highest-priority matching request. Use **19** to view requests, **20** to accept an offer, **21** to decline it, **22** to remove a request, or **23** to change its priority.

## Resources and SQLite

All data is saved in `clinic.db` (SQLite) in the folder where the application is started, and is loaded again the next time. Run `mvn compile exec:java -Dexec.mainClass=app.Main -Dexec.args=--memory` to run without saving anything. Delete `clinic.db` to start again with an empty database.

Choose **16. Define service type and resource requirements** to create a service type and the rooms, equipment or staff roles it needs. When an appointment is booked with a service type, those resources are reserved for the appointment time. A resource cannot be booked for two appointments at overlapping times (periods that only touch, such as 9:00-9:30 and 9:30-10:00, are allowed), and a cancelled appointment releases its resources. Choose **17. View resources and their bookings** to see who holds each resource. The same rule is also enforced by the database (trigger `no_resource_double_booking`). 
## Application Menu

| Option | Action |
|--------|--------|
| 1 | Book appointment |
| 2 | Search availability |
| 3 | Make availability |
| 4 | Import availability from CSV |
| 5 | Export availability to CSV |
| 6 | View appointments |
| 7 | Cancel appointment |
| 8 | Finalize appointment |
| 9 | Export appointments to iCalendar (.ics) |
| 10 | Create and assign referral |
| 11 | Register patient arrival |
| 12 | Record consultation |
| 13 | View patient clinical record |
| 14 | View referrals |
| 15 | Update referral status |
| 16 | Define service type and resource requirements |
| 17 | View resources and their bookings |
| 18 | Join waiting list |
| 19 | View waiting list |
| 20 | Accept offered slot |
| 21 | Decline offered slot |
| 22 | Remove from waiting list |
| 23 | Change waiting-list priority |
| 0 | Exit |

## Double-Booking Prevention

Resource double-booking prevention is enforced at three levels:

- In-memory validation: `ClinicDataStore.isResourceFree`
- Booking validation: `AppointmentController`
- Database trigger: `no_resource_double_booking`

A healthcare professional cannot be double booked, and an availability slot can have at most one active appointment. This is enforced through booking validation and the database unique index `one_active_booking_per_slot`.

A refused booking is not stored, and the application displays the unavailable resources.

## Persistence (SQLite)

The persistence layer is implemented in the `data` package using the design patterns covered in the course.

### Data Source Patterns

- **Data Mapper:** `PatientMapper`, `HealthcareProfessionalMapper`, `AvailabilitySlotMapper`, `ReferralMapper`, `ResourceMapper`, `ServiceTypeMapper`, `AppointmentMapper`, `WaitingListEntryMapper`, and `ClinicalRecordMapper`.
- **Identity Map:** Implemented in `AbstractMapper`.

### Object-Relational Structural Patterns

- **Identity Field**
- **Foreign Key Mapping**
- **Association Table Mapping:** `professional_specialty` and `professional_location`.
- **Dependent Mapping:** Schedules, resource requirements, allocations, consultations and clinical entries.
- **Class Table Inheritance:** Referring professionals and healthcare professionals.

`DatabaseConnection` opens the database file, creates the tables through `Schema`, and executes each save in a single transaction.

After every menu action, `Main` calls `ClinicDataStore.persistAll()`.

Dates and times are stored as ISO-8601 text.

## iCalendar Export (Gateway Pattern)

Choose **9. Export appointments to iCalendar** to export booked appointments to an `.ics` file for:

- A healthcare professional
- A patient
- A referral type

Appointments are exported starting from the current date unless a different start date is provided.

- Cancelled appointments are excluded.
- RAMQ numbers, insurance details and diagnoses are never exported.
- Patient names are excluded from healthcare professionals' calendars.

`CalendarExportController` depends only on the `CalendarExportGateway` interface. `ICalendarGateway` is the only class that directly uses the iCal4j library.

## External Libraries

The following libraries are automatically downloaded by Maven:

- **iCal4j:** Used for iCalendar export.
- **sqlite-jdbc:** Used for SQLite database persistence.

## Excluded from This Implementation

As decided by the Board of Directors, the following features are not implemented:

- Payments
- Invoices
- Fees for uninsured services
- Prescription tracking
- Electronic data transfer to RAMQ or pharmacies

The additional notes field can be used when finalizing an appointment.

## Tests

The tests are Java programs with a `main` method located in the `test` folder.

### Compile and Generate Classpath

```powershell
mvn compile
mvn dependency:build-classpath "-Dmdep.outputFile=cp.txt"
```

### Run an Individual Test

```powershell
java -cp "target/classes;$(Get-Content cp.txt)" test.ResourceBookingTest
```

### Run All Tests

```powershell
$cp = "target/classes;" + (Get-Content cp.txt)

foreach ($t in "AppointmentBookingTest","AppointmentManagementTest","AppointmentValidationTest","BookingCSVIntegrationTest","CSVAvailabilityTest","CalendarExportTest","ResourceBookingTest","SQLitePersistenceTest") {
    Write-Host "===== $t ====="
    java -cp $cp "test.$t"
}
```

### Available Tests

| Test | Description |
|------|-------------|
| AppointmentBookingTest | Appointment booking |
| AppointmentManagementTest | Appointment management |
| AppointmentValidationTest | Appointment validation |
| BookingCSVIntegrationTest | CSV and booking integration |
| CSVAvailabilityTest | CSV availability import and export |
| CalendarExportTest | iCalendar export |
| ResourceBookingTest | Resource reservation and double-booking prevention |
| SQLitePersistenceTest | Database persistence and constraints |

`ResourceBookingTest` covers resource reservation, overlap refusal, consecutive appointment periods and resource release after cancellation.

`SQLitePersistenceTest` covers saving and reloading data, database trigger validation and unique index validation.

Both tests end with `ALL PASSED` when successful.

## Project Structure

| Folder | Content |
|--------|---------|
| `app` | Main application and console menu |
| `AppointmentAndAvailability` | Domain classes and use-case controllers |
| `CalendarExport` | Export controller, gateway interface and iCal4j gateway |
| `data` | ClinicDataStore, data mappers, SQLite connection and schema |
| `csv` | Sample availability data |
| `test` | Test programs |
| `diagrams` | UML diagrams and project documentation |

## UML Diagrams and Documentation

All UML diagrams and supporting design documentation are available in the repository.

These include:

- Use Case Diagrams
- Domain Model
- Class Diagrams
- Sequence Diagrams
- Interaction Diagrams
- OCL Constraints

## Iteration IV – Final Demo Video

The video demonstrates the functionalities of the
Clinic Appointment Tracking System.

**Duration:** 6 minutes and 34 seconds

[Watch the final demo video](https://drive.google.com/file/d/1rZLy9Qy70L7paSHodaYZbHPe7CGuT3BM/view?usp=sharing)
