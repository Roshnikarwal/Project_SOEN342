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

The application starts with an empty in-memory store. To search the sample availability, choose **4. Import availability from CSV** and enter `csv/availability.csv`, then choose **2. Search availability**. Choose **3. Make availability** to create slots during the current run. Use **5. Export availability to CSV** to save availability before exiting.

For a basic consultation flow, book an appointment, choose **11. Register patient arrival**, then **12. Record consultation**. Choose **13. View patient clinical record** to see its entries. Referrals can be created and assigned to an appointment with option **10**.
