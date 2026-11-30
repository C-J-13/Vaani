package com.example.lib

import com.example.model.ActiveWarning
import com.example.model.Patient
import com.example.model.PatientCategory
import com.example.model.Readings
import com.example.model.SymptomEntry
import com.example.model.SymptomKey
import com.example.model.VisitRecord
import com.example.model.WarningType
import java.time.LocalDate
import java.time.LocalTime

data class DemoDataset(
    val patients: List<Patient>,
    val visits: List<VisitRecord>,
    val warnings: List<ActiveWarning>
)

object DemoData {
    fun create(today: LocalDate = LocalDate.now()): DemoDataset {
        val sunita = Patient(
            id = "p_sunita",
            name = "Sunita Pawar",
            age = 24,
            category = PatientCategory.PREGNANCY,
            pregnancyMonths = 7
        )
        val meena = Patient(
            id = "p_meena",
            name = "Meena Kumari",
            age = 28,
            category = PatientCategory.PREGNANCY,
            pregnancyMonths = 5
        )
        val aarav = Patient(
            id = "p_aarav",
            name = "Aarav Das",
            age = 0,
            ageDisplayOverride = "12 days",
            category = PatientCategory.NEWBORN
        )
        val riya = Patient(
            id = "p_riya",
            name = "Riya Nair",
            age = 2,
            category = PatientCategory.CHILD
        )
        val ramesh = Patient(
            id = "p_ramesh",
            name = "Ramesh Verma",
            age = 45,
            category = PatientCategory.TB
        )

        val visits = listOf(
            // Sunita Pawar (14-day history, warning 2 days ago, follow-up today)
            VisitRecord(
                id = "v_s1",
                patientId = sunita.id,
                visitDate = today.minusDays(12),
                visitTime = LocalTime.of(9, 30),
                category = PatientCategory.PREGNANCY,
                pregnancyMonths = 7,
                readings = Readings(bpSystolic = 118, bpDiastolic = 76, weightKg = 58.0),
                followupDate = today.minusDays(6),
                transcript = "Sunita Pawar, 7 months pregnant, BP 118 over 76, weight 58 kg."
            ),
            VisitRecord(
                id = "v_s2",
                patientId = sunita.id,
                visitDate = today.minusDays(6),
                visitTime = LocalTime.of(10, 15),
                category = PatientCategory.PREGNANCY,
                pregnancyMonths = 7,
                readings = Readings(bpSystolic = 124, bpDiastolic = 80, weightKg = 58.5),
                followupDate = today.minusDays(2),
                transcript = "Sunita Pawar checkup, BP 124 by 80."
            ),
            VisitRecord(
                id = "v_s3",
                patientId = sunita.id,
                visitDate = today.minusDays(2),
                visitTime = LocalTime.of(11, 0),
                category = PatientCategory.PREGNANCY,
                pregnancyMonths = 7,
                symptoms = listOf(SymptomEntry(SymptomKey.SWELLING_FEET)),
                readings = Readings(bpSystolic = 150, bpDiastolic = 90, weightKg = 59.2),
                followupDate = today,
                transcript = "Sunita Pawar, 7 months pregnant, swelling in feet, BP 150 over 90."
            ),

            // Meena Kumari (normal pregnancy readings, visited today, follow-up tomorrow)
            VisitRecord(
                id = "v_m1",
                patientId = meena.id,
                visitDate = today.minusDays(10),
                visitTime = LocalTime.of(9, 45),
                category = PatientCategory.PREGNANCY,
                pregnancyMonths = 5,
                readings = Readings(bpSystolic = 112, bpDiastolic = 72, weightKg = 55.0),
                followupDate = today,
                transcript = "Meena Kumari, 5 months pregnant, normal checkup."
            ),
            VisitRecord(
                id = "v_m2",
                patientId = meena.id,
                visitDate = today,
                visitTime = LocalTime.of(9, 15),
                category = PatientCategory.PREGNANCY,
                pregnancyMonths = 5,
                readings = Readings(bpSystolic = 116, bpDiastolic = 74, weightKg = 55.6),
                followupDate = today.plusDays(1),
                transcript = "Meena Kumari normal visit today, follow-up tomorrow."
            ),

            // Aarav Das (newborn, 12 days old, not_feeding flagged & resolved)
            VisitRecord(
                id = "v_a1",
                patientId = aarav.id,
                visitDate = today.minusDays(8),
                visitTime = LocalTime.of(10, 30),
                category = PatientCategory.NEWBORN,
                symptoms = listOf(SymptomEntry(SymptomKey.NOT_FEEDING)),
                readings = Readings(weightKg = 2.9, temperatureC = 36.8),
                followupDate = today.minusDays(4),
                transcript = "Aarav Das newborn not feeding well."
            ),
            VisitRecord(
                id = "v_a2",
                patientId = aarav.id,
                visitDate = today.minusDays(4),
                visitTime = LocalTime.of(10, 45),
                category = PatientCategory.NEWBORN,
                readings = Readings(weightKg = 3.1, temperatureC = 36.7),
                followupDate = today,
                transcript = "Aarav Das feeding better now."
            ),
            VisitRecord(
                id = "v_a3",
                patientId = aarav.id,
                visitDate = today,
                visitTime = LocalTime.of(10, 20),
                category = PatientCategory.NEWBORN,
                readings = Readings(weightKg = 3.3, temperatureC = 36.7),
                followupDate = today.plusDays(5),
                transcript = "Aarav Das newborn weight 3.3 kg today."
            ),

            // Riya Nair (child 2 yrs, missed_vaccination flagged, follow-up in 3 days)
            VisitRecord(
                id = "v_r1",
                patientId = riya.id,
                visitDate = today.minusDays(11),
                visitTime = LocalTime.of(12, 0),
                category = PatientCategory.CHILD,
                readings = Readings(weightKg = 11.4),
                followupDate = today.minusDays(5),
                transcript = "Riya Nair 2 years routine visit."
            ),
            VisitRecord(
                id = "v_r2",
                patientId = riya.id,
                visitDate = today.minusDays(5),
                visitTime = LocalTime.of(11, 30),
                category = PatientCategory.CHILD,
                symptoms = listOf(SymptomEntry(SymptomKey.MISSED_VACCINATION)),
                readings = Readings(weightKg = 11.5),
                followupDate = today.plusDays(3),
                transcript = "Riya Nair missed vaccination, follow up in 3 days."
            ),

            // Ramesh Verma (TB patient, 45, missed_medicine_doses flagged, follow-up due today)
            VisitRecord(
                id = "v_t1",
                patientId = ramesh.id,
                visitDate = today.minusDays(13),
                visitTime = LocalTime.of(14, 0),
                category = PatientCategory.TB,
                readings = Readings(weightKg = 54.0),
                followupDate = today.minusDays(4),
                transcript = "Ramesh Verma regular visit, weight 54 kg."
            ),
            VisitRecord(
                id = "v_t2",
                patientId = ramesh.id,
                visitDate = today.minusDays(4),
                visitTime = LocalTime.of(15, 10),
                category = PatientCategory.TB,
                symptoms = listOf(SymptomEntry(SymptomKey.MISSED_MEDICINE_DOSES)),
                readings = Readings(weightKg = 53.5),
                followupDate = today,
                transcript = "Ramesh Verma missed doses, follow up today."
            )
        )

        val warnings = listOf(
            ActiveWarning(
                id = "w_sunita_bp",
                visitId = "v_s3",
                patientId = sunita.id,
                patientName = sunita.name,
                category = sunita.category,
                warningType = WarningType.PREGNANCY_HIGH_BP,
                date = today.minusDays(2),
                resolved = false
            ),
            ActiveWarning(
                id = "w_ramesh_doses",
                visitId = "v_t2",
                patientId = ramesh.id,
                patientName = ramesh.name,
                category = ramesh.category,
                warningType = WarningType.TB_CHRONIC_MISSED_DOSES,
                date = today.minusDays(4),
                resolved = false
            ),
            ActiveWarning(
                id = "w_aarav_feed",
                visitId = "v_a1",
                patientId = aarav.id,
                patientName = aarav.name,
                category = aarav.category,
                warningType = WarningType.NEWBORN_NOT_FEEDING,
                date = today.minusDays(8),
                resolved = true
            ),
            ActiveWarning(
                id = "w_riya_vax",
                visitId = "v_r2",
                patientId = riya.id,
                patientName = riya.name,
                category = riya.category,
                warningType = WarningType.CHILD_MISSED_VACCINATION,
                date = today.minusDays(5),
                resolved = true
            )
        )

        return DemoDataset(
            patients = listOf(sunita, meena, aarav, riya, ramesh),
            visits = visits,
            warnings = warnings
        )
    }
}
