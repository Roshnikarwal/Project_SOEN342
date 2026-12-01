package data;

/**
 * SQL schema of the SQLite database (system data model).
 * Dates and times are stored as ISO-8601 TEXT, so they compare correctly as text.
 */
public final class Schema {

    private Schema() { }

    public static final String[] STATEMENTS = {

        "CREATE TABLE IF NOT EXISTS patient ("
        + " patient_id INTEGER PRIMARY KEY,"
        + " first_name TEXT NOT NULL,"
        + " last_name TEXT NOT NULL,"
        + " date_of_birth TEXT,"
        + " phone TEXT)",

        "CREATE TABLE IF NOT EXISTS insurance_policy ("
        + " policy_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " patient_id INTEGER NOT NULL REFERENCES patient(patient_id),"
        + " number TEXT NOT NULL UNIQUE,"
        + " type TEXT NOT NULL CHECK (type IN ('RAMQ','PRIVATE')),"
        + " expiry_date TEXT)",

        "CREATE TABLE IF NOT EXISTS specialty ("
        + " specialty_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " name TEXT NOT NULL UNIQUE)",

        "CREATE TABLE IF NOT EXISTS referring_professional ("
        + " referring_id INTEGER PRIMARY KEY,"
        + " first_name TEXT NOT NULL,"
        + " last_name TEXT NOT NULL,"
        + " license_number TEXT,"
        + " is_external INTEGER NOT NULL DEFAULT 0)",

        // Class Table Inheritance: a healthcare professional is a referring professional
        "CREATE TABLE IF NOT EXISTS healthcare_professional ("
        + " professional_id INTEGER PRIMARY KEY"
        + "   REFERENCES referring_professional(referring_id),"
        + " role TEXT NOT NULL)",

        // Association Table Mapping
        "CREATE TABLE IF NOT EXISTS professional_specialty ("
        + " professional_id INTEGER NOT NULL"
        + "   REFERENCES healthcare_professional(professional_id),"
        + " specialty_id INTEGER NOT NULL REFERENCES specialty(specialty_id),"
        + " PRIMARY KEY (professional_id, specialty_id))",

        "CREATE TABLE IF NOT EXISTS clinic_location ("
        + " location_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " name TEXT NOT NULL,"
        + " address TEXT)",

        "CREATE TABLE IF NOT EXISTS professional_location ("
        + " professional_id INTEGER NOT NULL"
        + "   REFERENCES healthcare_professional(professional_id),"
        + " location_id INTEGER NOT NULL REFERENCES clinic_location(location_id),"
        + " PRIMARY KEY (professional_id, location_id))",

        "CREATE TABLE IF NOT EXISTS schedule ("
        + " schedule_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " professional_id INTEGER NOT NULL"
        + "   REFERENCES healthcare_professional(professional_id),"
        + " location_id INTEGER REFERENCES clinic_location(location_id),"
        + " day_of_week TEXT NOT NULL,"
        + " start_time TEXT NOT NULL,"
        + " end_time TEXT NOT NULL)",

        "CREATE TABLE IF NOT EXISTS availability_slot ("
        + " slot_id INTEGER PRIMARY KEY,"
        + " professional_id INTEGER NOT NULL"
        + "   REFERENCES healthcare_professional(professional_id),"
        + " schedule_id INTEGER REFERENCES schedule(schedule_id),"
        + " start_time TEXT NOT NULL,"
        + " end_time TEXT NOT NULL,"
        + " status TEXT NOT NULL DEFAULT 'AVAILABLE'"
        + "   CHECK (status IN ('AVAILABLE','BOOKED')),"
        + " CHECK (end_time > start_time))",

        "CREATE TABLE IF NOT EXISTS service_type ("
        + " service_type_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " code TEXT NOT NULL UNIQUE COLLATE NOCASE,"
        + " name TEXT NOT NULL,"
        + " requires_referral INTEGER NOT NULL DEFAULT 0)",

        // A resource is a room, an equipment item or a staff role
        "CREATE TABLE IF NOT EXISTS resource ("
        + " resource_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " name TEXT NOT NULL COLLATE NOCASE,"
        + " kind TEXT NOT NULL CHECK (kind IN ('ROOM','EQUIPMENT','STAFF_ROLE')),"
        + " UNIQUE (name, kind))",

        "CREATE TABLE IF NOT EXISTS service_resource_requirement ("
        + " service_type_id INTEGER NOT NULL REFERENCES service_type(service_type_id),"
        + " resource_id INTEGER NOT NULL REFERENCES resource(resource_id),"
        + " quantity INTEGER NOT NULL DEFAULT 1 CHECK (quantity >= 1),"
        + " PRIMARY KEY (service_type_id, resource_id))",

        // OCL: every referral identifies a requested specialty or professional
        "CREATE TABLE IF NOT EXISTS referral ("
        + " referral_id INTEGER PRIMARY KEY,"
        + " patient_id INTEGER REFERENCES patient(patient_id),"
        + " referring_id INTEGER NOT NULL REFERENCES referring_professional(referring_id),"
        + " requested_specialty_id INTEGER REFERENCES specialty(specialty_id),"
        + " requested_professional_id INTEGER"
        + "   REFERENCES healthcare_professional(professional_id),"
        + " clinical_reason TEXT,"
        + " priority INTEGER NOT NULL CHECK (priority >= 1),"
        + " status TEXT NOT NULL"
        + "   CHECK (status IN ('ACTIVE','USED','CANCELLED','EXPIRED')),"
        + " issue_date TEXT NOT NULL,"
        + " CHECK (requested_specialty_id IS NOT NULL"
        + "        OR requested_professional_id IS NOT NULL))",

        "CREATE TABLE IF NOT EXISTS appointment ("
        + " appointment_id INTEGER PRIMARY KEY,"
        + " patient_id INTEGER NOT NULL REFERENCES patient(patient_id),"
        + " professional_id INTEGER NOT NULL"
        + "   REFERENCES healthcare_professional(professional_id),"
        + " location_id INTEGER REFERENCES clinic_location(location_id),"
        + " service_type_id INTEGER REFERENCES service_type(service_type_id),"
        + " slot_id INTEGER NOT NULL REFERENCES availability_slot(slot_id),"
        + " referral_id INTEGER REFERENCES referral(referral_id),"
        + " start_time TEXT NOT NULL,"
        + " duration_minutes INTEGER NOT NULL CHECK (duration_minutes > 0),"
        + " status TEXT NOT NULL CHECK (status IN"
        + "   ('CONFIRMED','ARRIVED','COMPLETED','CANCELLED')),"
        + " arrival_time TEXT,"
        + " cancellation_reason TEXT,"
        + " additional_notes TEXT)",

        // A slot has at most one active (not cancelled) appointment
        "CREATE UNIQUE INDEX IF NOT EXISTS one_active_booking_per_slot"
        + " ON appointment(slot_id) WHERE status <> 'CANCELLED'",

        // Dependent Mapping: allocations belong to their appointment
        "CREATE TABLE IF NOT EXISTS appointment_resource_allocation ("
        + " allocation_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " appointment_id INTEGER NOT NULL REFERENCES appointment(appointment_id),"
        + " resource_id INTEGER NOT NULL REFERENCES resource(resource_id),"
        + " start_time TEXT NOT NULL,"
        + " end_time TEXT NOT NULL,"
        + " CHECK (end_time > start_time))",

        // OCL: no resource may be double booked. Touching periods are allowed.
        // Allocations of one appointment never conflict with each other.
        "CREATE TRIGGER IF NOT EXISTS no_resource_double_booking"
        + " BEFORE INSERT ON appointment_resource_allocation"
        + " WHEN (SELECT status FROM appointment"
        + "       WHERE appointment_id = NEW.appointment_id) <> 'CANCELLED'"
        + "   AND EXISTS (SELECT 1 FROM appointment_resource_allocation other"
        + "       JOIN appointment a ON a.appointment_id = other.appointment_id"
        + "       WHERE other.resource_id = NEW.resource_id"
        + "         AND other.appointment_id <> NEW.appointment_id"
        + "         AND a.status <> 'CANCELLED'"
        + "         AND other.start_time < NEW.end_time"
        + "         AND NEW.start_time < other.end_time)"
        + " BEGIN SELECT RAISE(ABORT, 'Resource is double booked'); END",

        "CREATE TABLE IF NOT EXISTS waiting_list_entry ("
        + " entry_id INTEGER PRIMARY KEY,"
        + " patient_id INTEGER NOT NULL REFERENCES patient(patient_id),"
        + " professional_id INTEGER REFERENCES healthcare_professional(professional_id),"
        + " specialty_id INTEGER REFERENCES specialty(specialty_id),"
        + " offered_slot_id INTEGER REFERENCES availability_slot(slot_id),"
        + " requested_from TEXT,"
        + " requested_to TEXT,"
        + " priority INTEGER NOT NULL CHECK (priority >= 1),"
        + " status TEXT NOT NULL"
        + "   CHECK (status IN ('WAITING','OFFERED','BOOKED','REMOVED')),"
        + " created_at TEXT)",

        "CREATE TABLE IF NOT EXISTS clinical_record ("
        + " record_id INTEGER PRIMARY KEY,"
        + " patient_id INTEGER NOT NULL UNIQUE REFERENCES patient(patient_id))",

        "CREATE TABLE IF NOT EXISTS consultation ("
        + " consultation_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " appointment_id INTEGER NOT NULL UNIQUE REFERENCES appointment(appointment_id),"
        + " start_time TEXT NOT NULL,"
        + " end_time TEXT NOT NULL)",

        "CREATE TABLE IF NOT EXISTS clinical_entry ("
        + " entry_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " record_id INTEGER NOT NULL REFERENCES clinical_record(record_id),"
        + " consultation_id INTEGER REFERENCES consultation(consultation_id),"
        + " observations TEXT NOT NULL,"
        + " diagnosis TEXT NOT NULL,"
        + " treatment TEXT,"
        + " follow_up_required INTEGER NOT NULL DEFAULT 0,"
        + " entry_timestamp TEXT NOT NULL)",

        "CREATE TABLE IF NOT EXISTS app_user ("
        + " user_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " username TEXT NOT NULL UNIQUE,"
        + " role TEXT NOT NULL,"
        + " professional_id INTEGER REFERENCES healthcare_professional(professional_id))",

        "CREATE TABLE IF NOT EXISTS audit_log_entry ("
        + " log_id INTEGER PRIMARY KEY AUTOINCREMENT,"
        + " user_id INTEGER NOT NULL REFERENCES app_user(user_id),"
        + " action TEXT NOT NULL,"
        + " entity_ref TEXT,"
        + " log_timestamp TEXT NOT NULL)"
    };
}
