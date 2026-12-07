-- ============================================================================
-- SUPABASE POSTGRESQL SCHEMA FOR COLLEGE MANAGEMENT & STUDENT PORTAL (V2)
-- Supports Student, Admin, and Guest modes + Full CRUD from Admin Panel
-- ============================================================================

-- 1. Students Table
CREATE TABLE IF NOT EXISTS public.students (
    id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
    student_id TEXT UNIQUE NOT NULL,
    password_hash TEXT NOT NULL,
    full_name TEXT NOT NULL,
    group_stream TEXT NOT NULL,               -- 'Science', 'Humanities', 'Business Studies', 'BMT'
    session_year TEXT NOT NULL,
    class_year TEXT DEFAULT 'HSC 2nd Year',
    phone TEXT,
    blood_group TEXT,
    photo_url TEXT,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 2. Admins Table
CREATE TABLE IF NOT EXISTS public.admins (
    id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
    admin_username TEXT UNIQUE NOT NULL,
    password_hash TEXT NOT NULL,
    full_name TEXT NOT NULL,
    role TEXT DEFAULT 'Super Admin',
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 3. Class Routines / Schedule Table
CREATE TABLE IF NOT EXISTS public.routines (
    id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
    group_stream TEXT NOT NULL,
    day_of_week TEXT NOT NULL,
    period_number INT NOT NULL,
    time_slot TEXT NOT NULL,
    subject_name TEXT NOT NULL,
    teacher_name TEXT NOT NULL,
    room_number TEXT NOT NULL,
    created_at TIMESTAMPTZ DEFAULT NOW()
);

-- 4. Official Notices Table
CREATE TABLE IF NOT EXISTS public.notices (
    id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
    title TEXT NOT NULL,
    category TEXT DEFAULT 'Academic',
    body TEXT NOT NULL,
    target_group TEXT DEFAULT 'ALL',
    attachment_url TEXT,
    attachment_type TEXT DEFAULT 'NONE',
    published_at TIMESTAMPTZ DEFAULT NOW()
);

-- 5. College Activities (About College, BNCC, Rover Scout, Campus Gallery)
CREATE TABLE IF NOT EXISTS public.college_activities (
    id UUID DEFAULT gen_random_uuid() PRIMARY KEY,
    slug TEXT UNIQUE NOT NULL,
    title TEXT NOT NULL,
    subtitle TEXT NOT NULL,
    description TEXT NOT NULL,
    history TEXT,
    achievements TEXT,
    image_urls TEXT[] DEFAULT '{}',
    updated_at TIMESTAMPTZ DEFAULT NOW()
);

-- Enable Row Level Security (RLS)
ALTER TABLE public.students ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.admins ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.routines ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.notices ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.college_activities ENABLE ROW LEVEL SECURITY;

-- Public Read Policies (Supports Student, Admin & Guest Browsing)
CREATE POLICY "Allow public read students" ON public.students FOR SELECT USING (true);
CREATE POLICY "Allow public read admins" ON public.admins FOR SELECT USING (true);
CREATE POLICY "Allow public read routines" ON public.routines FOR SELECT USING (true);
CREATE POLICY "Allow public read notices" ON public.notices FOR SELECT USING (true);
CREATE POLICY "Allow public read activities" ON public.college_activities FOR SELECT USING (true);

-- Write / Update / Delete Policies for Admin Control Panel
CREATE POLICY "Allow insert students" ON public.students FOR INSERT WITH CHECK (true);
CREATE POLICY "Allow delete students" ON public.students FOR DELETE USING (true);

CREATE POLICY "Allow insert routines" ON public.routines FOR INSERT WITH CHECK (true);
CREATE POLICY "Allow delete routines" ON public.routines FOR DELETE USING (true);

CREATE POLICY "Allow insert notices" ON public.notices FOR INSERT WITH CHECK (true);
CREATE POLICY "Allow delete notices" ON public.notices FOR DELETE USING (true);

CREATE POLICY "Allow update activities" ON public.college_activities FOR UPDATE USING (true);

-- ============================================================================
-- SEED DEMO DATA
-- ============================================================================
INSERT INTO public.admins (admin_username, password_hash, full_name, role)
VALUES ('admin', 'admin123', 'Principal / IT Admin', 'Super Admin')
ON CONFLICT (admin_username) DO NOTHING;

INSERT INTO public.students (student_id, password_hash, full_name, group_stream, session_year, class_year, phone, blood_group, photo_url)
VALUES
('2026101', '123456', 'Tanvir Ahmed', 'Science', '2025-2026', 'HSC 2nd Year', '+8801711000001', 'O+', 'https://res.cloudinary.com/demo/image/upload/v1312461204/sample.jpg'),
('2026201', '123456', 'Nusrat Jahan', 'BMT', '2025-2026', 'HSC BMT 2nd Year', '+8801711000002', 'A+', 'https://res.cloudinary.com/demo/image/upload/v1312461204/sample.jpg')
ON CONFLICT (student_id) DO NOTHING;

INSERT INTO public.routines (group_stream, day_of_week, period_number, time_slot, subject_name, teacher_name, room_number)
VALUES
('Science', 'Sunday', 1, '09:30 AM - 10:15 AM', 'Physics 2nd Paper', 'Prof. Mahmudul Hasan', 'Room 302'),
('Science', 'Sunday', 2, '10:15 AM - 11:00 AM', 'Chemistry 2nd Paper', 'Dr. Farhana Yasmin', 'Lab 104'),
('Science', 'Sunday', 3, '11:00 AM - 11:45 AM', 'Higher Mathematics (4th)', 'Md. Rafiqul Islam', 'Room 305'),
('Science', 'Monday', 1, '09:30 AM - 10:15 AM', 'ICT', 'Sadia Afrin', 'ICT Lab 2'),
('BMT', 'Sunday', 1, '09:30 AM - 10:15 AM', 'Computer Office Application', 'Kamrul Hasan', 'Computer Lab 1'),
('BMT', 'Sunday', 2, '10:15 AM - 11:00 AM', 'Business Organization & Management', 'Nasrin Sultana', 'Room 201');

INSERT INTO public.notices (title, category, body, target_group, attachment_url, attachment_type)
VALUES
('HSC Pre-Test Examination 2026 Routine Published', 'Exam', 'All HSC General (Science, Humanities, Business Studies) and HSC BMT students are notified that Pre-Test 2026 starts from 15th next month. Collect admit cards from the academic office.', 'ALL', 'https://res.cloudinary.com/demo/image/upload/sample.jpg', 'IMAGE'),
('BNCC & Rover Scout Annual Camp Registration', 'BNCC', 'Interested cadets and rovers must submit their consent forms to the BNCC Platoon Commander before Thursday 2:00 PM.', 'ALL', NULL, 'NONE');

INSERT INTO public.college_activities (slug, title, subtitle, description, history, achievements, image_urls)
VALUES
('about_college', 'About Our College', 'Excellence in General & BMT Education Since 1972',
 'Our institution is dedicated to nurturing academic excellence, moral integrity, and technological skill across HSC Science, Humanities, Business Studies, and BMT streams.',
 'Founded in 1972, the college has grown from a modest academic building into a premier center for higher secondary and technical education with modern science and computer laboratories.',
 '• 98.6% Pass Rate in HSC Board Exams
• National Digital Campus Award Winner
• Modern Smart Classrooms & E-Library',
 ARRAY['https://res.cloudinary.com/demo/image/upload/sample.jpg', 'https://res.cloudinary.com/demo/image/upload/couple.jpg']),
('bncc', 'Bangladesh National Cadet Corps (BNCC)', 'Knowledge, Discipline, Unity',
 'The College BNCC Army Wing Platoon trains students in leadership, drill, civil defense, disaster management, and national service.',
 'Established in 1984 under Ramna Regiment, our platoon regularly participates in National Victory Day Parades and Winter Collective Training Camps.',
 '• Best Platoon Award in Battalion Camp 2025
• 12 Cadets commissioned into Armed Forces
• Annual Blood Donation & Tree Plantation Drives',
 ARRAY['https://res.cloudinary.com/demo/image/upload/sample.jpg']),
('rover_scout', 'Rover Scout Unit', 'Service & Self-Reliance',
 'Our Rover Scout Group empowers young adults through community service, outdoor survival skills, first aid, and social awareness campaigns.',
 'Active since 1988, the unit has produced multiple President Rover Scouts (PRS) and actively assists during public exams and national emergencies.',
 '• 5 President Rover Scout (PRS) Awardees
• First-Aid & Flood Relief Volunteer Excellence',
 ARRAY['https://res.cloudinary.com/demo/image/upload/couple.jpg']),
('campus_gallery', 'Campus Gallery', 'Explore Our Green Campus, Labs & Events',
 'Take a visual tour of our Academic Bhaban, Central Library, ICT & Science Laboratories, Auditorium, and Annual Sports & Cultural Fest.',
 'Spanning 8 acres of lush greenery, the campus provides an inspiring environment for study and co-curricular growth.',
 '• 4 Modern ICT & BMT Computer Labs
• Central Auditorium (800 Capacity)
• Standard Playground & Indoor Gymnasium',
 ARRAY['https://res.cloudinary.com/demo/image/upload/sample.jpg', 'https://res.cloudinary.com/demo/image/upload/couple.jpg'])
ON CONFLICT (slug) DO NOTHING;
