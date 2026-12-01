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

## Resources and SQLite

All data is saved in `clinic.db` (SQLite) in the folder where the application is started, and is loaded again the next time. Run `mvn compile exec:java -Dexec.mainClass=app.Main -Dexec.args=--memory` to run without saving anything. Delete `clinic.db` to start again with an empty database.

Choose **16. Define service type and resource requirements** to create a service type and the rooms, equipment or staff roles it needs. When an appointment is booked with a service type, those resources are reserved for the appointment time. A resource cannot be booked for two appointments at overlapping times (periods that only touch, such as 9:00-9:30 and 9:30-10:00, are allowed), and a cancelled appointment releases its resources. Choose **17. View resources and their bookings** to see who holds each resource. The same rule is also enforced by the database (trigger `no_resource_double_booking`).
