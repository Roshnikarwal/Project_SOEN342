package CalendarExport;

import net.fortuna.ical4j.data.CalendarOutputter;
import net.fortuna.ical4j.model.Calendar;
import net.fortuna.ical4j.model.component.VEvent;
import net.fortuna.ical4j.model.property.ProdId;
import net.fortuna.ical4j.model.property.Uid;
import net.fortuna.ical4j.model.property.immutable.ImmutableVersion;
import net.fortuna.ical4j.model.property.immutable.ImmutableCalScale;

import java.io.IOException;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.ZoneId;
import java.util.List;

public class ICalendarGateway implements CalendarExportGateway {

    private static final ZoneId CLINIC_ZONE =
            ZoneId.of("America/Toronto");

    @Override
    public void export(
            List<CalendarEvent> events,
            String filePath) throws IOException {

        // Validate the output file
        if (filePath == null
                || !filePath.toLowerCase().endsWith(".ics")) {

            throw new IllegalArgumentException(
                    "The output file must have an .ics extension.");
        }

        // Create the iCalendar object
        Calendar calendar = new Calendar();

        calendar.add(new ProdId(
                "-//Clinic//Appointment System//EN"));

        calendar.add(ImmutableVersion.VERSION_2_0);
        calendar.add(ImmutableCalScale.GREGORIAN);

        // Convert each appointment into an iCalendar event
        for (CalendarEvent event : events) {

            Instant start = event.getStartTime()
                    .atZone(CLINIC_ZONE)
                    .toInstant();

            Instant end = event.getEndTime()
                    .atZone(CLINIC_ZONE)
                    .toInstant();

            VEvent calendarEvent = new VEvent(
                    start,
                    end,
                    event.getSummary());

            calendarEvent.add(new Uid(event.getUid()));

            calendar.add(calendarEvent);
        }

        // Write the calendar to an .ics file
        try (OutputStream output =
                     Files.newOutputStream(Path.of(filePath))) {

            CalendarOutputter outputter =
                    new CalendarOutputter();

            outputter.output(calendar, output);
        }
    }
}
