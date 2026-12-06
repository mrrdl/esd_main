-- =====================================================================
-- insert_data.sql : seed data
-- !!! REPLACE the e-mail addresses with REAL Google accounts you can log
-- !!! in with. Use a DIFFERENT account for the admin and for each student.
-- =====================================================================
USE room_swap_db;

INSERT INTO admins (name, email) VALUES
    ('Hostel Admin', 'mmradul38@gmail.com');

INSERT INTO students (roll_number, first_name, last_name, email) VALUES
    ('MT2024001', 'Asha',   'Rao',    'student.one@gmail.com'),
    ('MT2024002', 'Vikram', 'Shetty', 'student.two@gmail.com'),
    ('MT2024003', 'Meera',  'Nair',   'student.three@gmail.com'),
    ('MT2024004', 'Rohan',  'Gowda',  'student.four@gmail.com');

INSERT INTO hostel (name, floor, room_number, student_id) VALUES
    ('Block A', 1, 'A-101', (SELECT student_id FROM students WHERE roll_number = 'MT2024001')),
    ('Block A', 2, 'A-204', (SELECT student_id FROM students WHERE roll_number = 'MT2024002')),
    ('Block B', 1, 'B-110', (SELECT student_id FROM students WHERE roll_number = 'MT2024003')),
    ('Block B', 3, 'B-315', (SELECT student_id FROM students WHERE roll_number = 'MT2024004')),
    ('Block C', 2, 'C-202', NULL);
