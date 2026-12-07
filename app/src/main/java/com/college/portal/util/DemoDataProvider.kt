 
package com.college.portal.util

import com.college.portal.model.*

object DemoDataProvider {

    fun getDemoStudent(roll: String): Student {
        val isBmt = roll.startsWith("20262")

        return Student(
            studentId = roll.ifBlank { "2026101" },
            fullName = if (isBmt) "Nusrat Jahan" else "Tanvir Ahmed",
            groupStream = if (isBmt) "BMT" else "Science",
            sessionYear = "2025-2026",
            classYear = if (isBmt) "HSC BMT 2nd Year" else "HSC 2nd Year",
            phone = "+8801711000001",
            bloodGroup = "O+",
            photoUrl = "https://res.cloudinary.com/demo/image/upload/v1312461204/sample.jpg"
        )
    }

    fun getDemoRoutines(group: String): List<RoutineItem> {
        return when {

            group.equals("BMT", ignoreCase = true) -> listOf(
                RoutineItem(
                    "1", "BMT", "Sunday", 1,
                    "09:30 AM - 10:15 AM",
                    "Computer Office Application",
                    "Kamrul Hasan",
                    "Computer Lab 1"
                ),
                RoutineItem(
                    "2", "BMT", "Sunday", 2,
                    "10:15 AM - 11:00 AM",
                    "Business Organization & Management",
                    "Nasrin Sultana",
                    "Room 201"
                ),
                RoutineItem(
                    "3", "BMT", "Monday", 1,
                    "09:30 AM - 10:15 AM",
                    "Accounting Principles",
                    "Tareq Aziz",
                    "Room 202"
                ),
                RoutineItem(
                    "4", "BMT", "Tuesday", 1,
                    "10:15 AM - 11:00 AM",
                    "E-Business & Digital Marketing",
                    "Sadia Afrin",
                    "ICT Lab 2"
                )
            )

            group.equals("Humanities", ignoreCase = true) -> listOf(
                RoutineItem(
                    "1", "Humanities", "Sunday", 1,
                    "09:30 AM - 10:15 AM",
                    "Civics & Good Governance",
                    "Prof. Zakir Hossain",
                    "Room 105"
                ),
                RoutineItem(
                    "2", "Humanities", "Sunday", 2,
                    "10:15 AM - 11:00 AM",
                    "Economics 2nd Paper",
                    "Rokeya Begum",
                    "Room 106"
                ),
                RoutineItem(
                    "3", "Humanities", "Monday", 1,
                    "09:30 AM - 10:15 AM",
                    "Logic / Sociology",
                    "Anwarul Kabir",
                    "Room 108"
                )
            )

            group.equals("Business Studies", ignoreCase = true) -> listOf(
                RoutineItem(
                    "1", "Business Studies", "Sunday", 1,
                    "09:30 AM - 10:15 AM",
                    "Accounting 2nd Paper",
                    "Prof. Tariqul Islam",
                    "Room 204"
                ),
                RoutineItem(
                    "2", "Business Studies", "Sunday", 2,
                    "10:15 AM - 11:00 AM",
                    "Finance, Banking & Insurance",
                    "Farida Parvin",
                    "Room 205"
                ),
                RoutineItem(
                    "3", "Business Studies", "Monday", 1,
                    "09:30 AM - 10:15 AM",
                    "Business Organization & Management",
                    "Nasrin Sultana",
                    "Room 201"
                )
            )

            else -> listOf(
                RoutineItem(
                    "1", "Science", "Sunday", 1,
                    "09:30 AM - 10:15 AM",
                    "Physics 2nd Paper",
                    "Prof. Mahmudul Hasan",
                    "Room 302"
                ),
                RoutineItem(
                    "2", "Science", "Sunday", 2,
                    "10:15 AM - 11:00 AM",
                    "Chemistry 2nd Paper",
                    "Dr. Farhana Yasmin",
                    "Lab 104"
                ),
                RoutineItem(
                    "3", "Science", "Sunday", 3,
                    "11:00 AM - 11:45 AM",
                    "Higher Mathematics (4th)",
                    "Md. Rafiqul Islam",
                    "Room 305"
                ),
                RoutineItem(
                    "4", "Science", "Monday", 1,
                    "09:30 AM - 10:15 AM",
                    "ICT",
                    "Sadia Afrin",
                    "ICT Lab 2"
                ),
                RoutineItem(
                    "5", "Science", "Tuesday", 2,
                    "10:15 AM - 11:00 AM",
                    "Biology 2nd Paper",
                    "Dr. Shireen Akter",
                    "Bio Lab 2"
                )
            )
        }
    }

    fun getDemoNotices(): List<NoticeItem> = listOf(
        NoticeItem(
            id = "1",
            title = "HSC Pre-Test Examination 2026 Routine Published",
            category = "Exam",
            body = "All HSC General (Science, Humanities, Business Studies) and HSC BMT students are notified that Pre-Test 2026 starts next week. Download the attached routine.",
            attachmentUrl = "https://res.cloudinary.com/demo/image/upload/sample.jpg",
            attachmentType = "IMAGE",
            publishedAt = "2026-12-07"
        ),
        NoticeItem(
            id = "2",
            title = "BNCC & Rover Scout Annual Winter Camp Registration",
            category = "BNCC",
            body = "Interested cadets and rovers must submit their signed consent forms to the Platoon Commander before Thursday 2:00 PM.",
            attachmentUrl = null,
            attachmentType = "NONE",
            publishedAt = "2026-12-05"
        )
    )

    fun getDemoActivity(slug: String): CollegeActivity = when (slug) {

        "bncc" -> CollegeActivity(
            slug = "bncc",
            title = "Bangladesh National Cadet Corps (BNCC)",
            subtitle = "Knowledge • Discipline • Unity",
            description = "The College BNCC Army Wing Platoon trains students in leadership, drill, civil defense, disaster management, and national service.",
            history = "Established in 1984 under Ramna Regiment, our platoon regularly participates in National Victory Day Parades and Winter Collective Training Camps.",
            achievements = listOf(
                "• Best Platoon Award in Battalion Camp 2025",
                "• 12 Cadets commissioned into Armed Forces",
                "• Annual Blood Donation & Tree Plantation Drives"
            ).joinToString("\n"),
            imageUrls = listOf(
                "https://res.cloudinary.com/demo/image/upload/sample.jpg",
                "https://res.cloudinary.com/demo/image/upload/couple.jpg"
            )
        )

        "rover_scout" -> CollegeActivity(
            slug = "rover_scout",
            title = "Rover Scout Unit",
            subtitle = "Service & Self-Reliance",
            description = "Our Rover Scout Group empowers young adults through community service, outdoor survival skills, first aid, and social awareness campaigns.",
            history = "Active since 1988, the unit has produced multiple President Rover Scouts (PRS) and actively assists during public exams.",
            achievements = listOf(
                "• 5 President Rover Scout (PRS) Awardees",
                "• First-Aid & Flood Relief Volunteer Excellence"
            ).joinToString("\n"),
            imageUrls = listOf(
                "https://res.cloudinary.com/demo/image/upload/couple.jpg",
                "https://res.cloudinary.com/demo/image/upload/sample.jpg"
            )
        )

        "campus_gallery" -> CollegeActivity(
            slug = "campus_gallery",
            title = "Campus Gallery",
            subtitle = "Explore Our Green Campus, Labs & Events",
            description = "Take a visual tour of our Academic Bhaban, Central Library, ICT & Science Laboratories, Auditorium, and Annual Sports Fest.",
            history = "Spanning 8 acres of lush greenery, the campus provides an inspiring environment for study and co-curricular growth.",
            achievements = listOf(
                "• 4 Modern ICT & BMT Computer Labs",
                "• Central Auditorium (800 Capacity)"
            ).joinToString("\n"),
            imageUrls = listOf(
                "https://res.cloudinary.com/demo/image/upload/sample.jpg",
                "https://res.cloudinary.com/demo/image/upload/couple.jpg"
            )
        )

        else -> CollegeActivity(
            slug = "about_college",
            title = "About Our College",
            subtitle = "Excellence in General & BMT Education Since 1972",
            description = "Our institution is dedicated to nurturing academic excellence, moral integrity, and technological skill across HSC Science, Humanities, Business Studies, and BMT streams.",
            history = "Founded in 1972, the college has grown into a premier center for higher secondary and technical education.",
            achievements = listOf(
                "• 98.6% Pass Rate in HSC Board Exams",
                "• National Digital Campus Award Winner"
            ).joinToString("\n"),
            imageUrls = listOf(
                "https://res.cloudinary.com/demo/image/upload/sample.jpg",
                "https://res.cloudinary.com/demo/image/upload/couple.jpg"
            )
        )
    }

    fun getDemoResult(
        roll: String,
        group: String,
        exam: String
    ): StudentResultData {

        val isBmt = group.equals("BMT", ignoreCase = true)

        val subjects = if (isBmt) {
            listOf(
                SubjectMark("Bangla-II", "84", "A+", false),
                SubjectMark("English-II", "78", "A", false),
                SubjectMark("Computer Office Application", "92", "A+", false),
                SubjectMark("Business Organization & Management", "81", "A+", false),
                SubjectMark("Accounting Principles", "76", "A", false),
                SubjectMark("E-Business (4th)", "88", "A+", true)
            )
        } else {
            listOf(
                SubjectMark("Bangla", "82", "A+", false),
                SubjectMark("English", "79", "A", false),
                SubjectMark("ICT", "90", "A+", false),
                SubjectMark("Physics", "85", "A+", false),
                SubjectMark("Chemistry", "81", "A+", false),
                SubjectMark("Higher Mathematics", "88", "A+", true)
            )
        }

        return StudentResultData(
            examSheet = "${group}_${exam}",
            roll = roll.ifBlank { "2026101" },
            name = if (isBmt) "Nusrat Jahan" else "Tanvir Ahmed",
            group = group,
            session = "2025-2026",
            total = "505",
            gpaWithout4th = "4.80",
            gpa = "5.00",
            status = "PASSED",
            subjects = subjects
        )
    }
}
