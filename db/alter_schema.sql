-- =====================================================================
-- alter_schema.sql : unique keys, foreign keys, check constraints, indexes
-- Run AFTER create_schema.sql
-- =====================================================================
USE room_swap_db;

-- ---- admins ----
ALTER TABLE admins
    ADD CONSTRAINT uq_admins_email UNIQUE (email);

-- ---- students ----
ALTER TABLE students
    ADD CONSTRAINT uq_students_roll_number UNIQUE (roll_number),
    ADD CONSTRAINT uq_students_email       UNIQUE (email);

-- ---- hostel ----
ALTER TABLE hostel
    ADD CONSTRAINT uq_hostel_room    UNIQUE (name, room_number),
    ADD CONSTRAINT uq_hostel_student UNIQUE (student_id),
    ADD CONSTRAINT fk_hostel_student FOREIGN KEY (student_id)
        REFERENCES students (student_id);

-- ---- swap_application ----
ALTER TABLE swap_application
    ADD CONSTRAINT fk_swap_applicant      FOREIGN KEY (applicant_id)      REFERENCES students (student_id),
    ADD CONSTRAINT fk_swap_recipient      FOREIGN KEY (recipient_id)      REFERENCES students (student_id),
    ADD CONSTRAINT fk_swap_applicant_room FOREIGN KEY (applicant_room_id) REFERENCES hostel (id),
    ADD CONSTRAINT fk_swap_recipient_room FOREIGN KEY (recipient_room_id) REFERENCES hostel (id),
    ADD CONSTRAINT ck_swap_not_self       CHECK (applicant_id <> recipient_id),
    ADD CONSTRAINT ck_swap_status         CHECK (status IN ('PENDING','ACCEPTED','REJECTED','CANCELLED'));

CREATE INDEX idx_swap_applicant_status ON swap_application (applicant_id, status);
CREATE INDEX idx_swap_recipient_status ON swap_application (recipient_id, status);
