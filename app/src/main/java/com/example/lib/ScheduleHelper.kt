package com.example.lib

import com.example.i18n.AppStrings
import com.example.model.ActiveWarning
import com.example.model.Patient
import com.example.model.VisitRecord
import java.time.LocalDate

data class PrioritizedScheduleItem(
    val patientId: String,
    val patientName: String,
    val categoryName: String,
    val reason: String,
    val priority: Int, // 0 = active warning, 1 = overdue/pending follow-up, 2 = recorded visit
    val hasWarning: Boolean,
    val isFollowup: Boolean,
    val visit: VisitRecord? = null
) {
    fun spokenLine(): String {
        val raw = "$patientName, $categoryName, $reason."
        return SafetyFilter.sanitizeFreeText(raw, "$patientName, $categoryName.")
    }
}

object ScheduleHelper {

    /**
     * Returns follow-ups due on [targetDate] where the patient does not already have
     * a visit recorded on or after [targetDate] fulfilling that follow-up.
     */
    fun pendingFollowupsForDate(
        targetDate: LocalDate,
        visits: List<VisitRecord>
    ): List<VisitRecord> {
        val latestFollowupVisits = visits
            .filter { it.followupDate == targetDate }
            .filter { scheduledSource ->
                visits.none { later ->
                    later.patientId == scheduledSource.patientId &&
                        later.id != scheduledSource.id &&
                        !later.visitDate.isBefore(targetDate) &&
                        later.visitDate.isAfter(scheduledSource.visitDate)
                }
            }
        return latestFollowupVisits.distinctBy { it.patientId }
    }

    /**
     * Prioritizes items for [targetDate]:
     * 1. Active unresolved warnings for patients involved on [targetDate] (or overdue warnings)
     * 2. Overdue / pending follow-ups due on [targetDate]
     * 3. Recorded visits on [targetDate] sorted by time
     */
    fun buildPrioritizedListForDate(
        targetDate: LocalDate,
        patients: List<Patient>,
        visits: List<VisitRecord>,
        warnings: List<ActiveWarning>,
        strings: AppStrings
    ): List<PrioritizedScheduleItem> {
        val patientMap = patients.associateBy { it.id }
        val activeWarningsByPatient = warnings.filter { !it.resolved }.groupBy { it.patientId }
        val result = mutableListOf<PrioritizedScheduleItem>()

        val dayFollowups = pendingFollowupsForDate(targetDate, visits)
        val dayVisits = visits.filter { it.visitDate == targetDate }.sortedBy { it.visitTime }

        dayFollowups.forEach { sourceVisit ->
            val patient = patientMap[sourceVisit.patientId] ?: return@forEach
            val patientWarnings = activeWarningsByPatient[patient.id].orEmpty()
            val hasWarning = patientWarnings.isNotEmpty()
            val reason = if (hasWarning) {
                strings.pleaseReferHealthCentre
            } else {
                strings.pendingFollowupsSection
            }
            result += PrioritizedScheduleItem(
                patientId = patient.id,
                patientName = patient.name,
                categoryName = strings.categoryLabel(patient.category),
                reason = reason,
                priority = if (hasWarning) 0 else 1,
                hasWarning = hasWarning,
                isFollowup = true,
                visit = sourceVisit
            )
        }

        dayVisits.forEach { visit ->
            val patient = patientMap[visit.patientId] ?: return@forEach
            val visitWarnings = warnings.filter { it.visitId == visit.id && !it.resolved }
            val hasWarning = visitWarnings.isNotEmpty()
            val firstSym = visit.symptoms.firstOrNull()?.let { entry ->
                entry.key?.let { strings.symptomLabel(it) }
                    ?: entry.otherText?.let { SafetyFilter.sanitizeFreeText(it, strings.otherSymptomPrefix) }
            }
            val reason = when {
                hasWarning -> strings.pleaseReferHealthCentre
                firstSym != null -> firstSym
                else -> strings.recordedVisitsSection
            }
            result += PrioritizedScheduleItem(
                patientId = patient.id,
                patientName = patient.name,
                categoryName = strings.categoryLabel(visit.category),
                reason = reason,
                priority = if (hasWarning) 0 else 2,
                hasWarning = hasWarning,
                isFollowup = false,
                visit = visit
            )
        }

        return result.sortedWith(
            compareBy<PrioritizedScheduleItem> { it.priority }
                .thenBy { it.visit?.visitTime }
        )
    }

    /**
     * Match patient on name + optional age. Returns:
     * - empty list if unknown patient
     * - 1 item if exact or unique match
     * - 2+ items if ambiguous (e.g. multiple patients with same first/full name)
     */
    fun matchPatients(
        spokenName: String?,
        spokenAge: Int?,
        patients: List<Patient>
    ): List<Patient> {
        val query = spokenName?.trim()?.lowercase().orEmpty()
        if (query.isEmpty()) return emptyList()

        val nameMatches = patients.filter { patient ->
            val pName = patient.name.lowercase()
            pName == query || pName.split(" ").any { part -> part == query } || pName.contains(query)
        }

        if (nameMatches.size <= 1) return nameMatches

        if (spokenAge != null) {
            val ageMatches = nameMatches.filter { it.age == spokenAge }
            if (ageMatches.isNotEmpty()) return ageMatches
        }

        return nameMatches
    }
}
