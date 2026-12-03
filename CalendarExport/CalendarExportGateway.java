package CalendarExport;

import java.io.IOException;
import java.util.List;

public interface CalendarExportGateway {

    void export(
            List<CalendarEvent> events,
            String filePath
    ) throws IOException;
}