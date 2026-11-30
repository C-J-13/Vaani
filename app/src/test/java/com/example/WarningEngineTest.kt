package com.example

import com.example.i18n.MAIN_LANGUAGES
import com.example.i18n.StringsRegistry
import com.example.lib.SafetyFilter
import com.example.lib.WarningEngine
import com.example.model.PatientCategory
import com.example.model.Readings
import com.example.model.SymptomEntry
import com.example.model.SymptomKey
import com.example.model.VisitRecord
import com.example.model.WarningType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.LocalDate
import java.time.LocalTime

class WarningEngineTest {

    private val today = LocalDate.of(2026, 11, 29)

    private fun visit(
        id: String = "v1",
        patientId: String = "p1",
        category: PatientCategory,
        date: LocalDate = today,
        symptoms: List<SymptomKey> = emptyList(),
        bpSys: Int? = null,
        bpDia: Int? = null
    ) = VisitRecord(
        id = id,
        patientId = patientId,
        visitDate = date,
        visitTime = LocalTime.of(10, 0),
        category = category,
        symptoms = symptoms.map { SymptomEntry(key = it) },
        readings = Readings(bpSystolic = bpSys, bpDiastolic = bpDia)
    )

    @Test
    fun pregnancy_combinedBpSwellingHeadache_emitsStrongCombinedWarning() {
        val record = visit(
            category = PatientCategory.PREGNANCY,
            symptoms = listOf(SymptomKey.SWELLING_FEET, SymptomKey.HEADACHE),
            bpSys = 150,
            bpDia = 90
        )
        val result = WarningEngine.evaluateWarnings(record)
        assertEquals(listOf(WarningType.PREGNANCY_COMBINED_BP_SWELLING_HEADACHE), result)
        val english = StringsRegistry.getStrings("en-IN").warningText(result.first())
        assertEquals(
            "Warning: high BP with swelling and headache in pregnancy. Please refer to the health centre today.",
            english
        )
    }

    @Test
    fun pregnancy_individualRules_triggerAppropriately() {
        assertEquals(
            listOf(WarningType.PREGNANCY_HIGH_BP),
            WarningEngine.evaluateWarnings(visit(category = PatientCategory.PREGNANCY, bpSys = 140, bpDia = 80))
        )
        assertEquals(
            listOf(WarningType.PREGNANCY_HIGH_BP),
            WarningEngine.evaluateWarnings(visit(category = PatientCategory.PREGNANCY, bpSys = 120, bpDia = 90))
        )
        assertEquals(
            listOf(
                WarningType.PREGNANCY_SWELLING_FACE_HANDS,
                WarningType.PREGNANCY_SEVERE_HEADACHE,
                WarningType.PREGNANCY_BLURRED_VISION,
                WarningType.PREGNANCY_BLEEDING,
                WarningType.PREGNANCY_REDUCED_MOVEMENT
            ),
            WarningEngine.evaluateWarnings(
                visit(
                    category = PatientCategory.PREGNANCY,
                    symptoms = listOf(
                        SymptomKey.SWELLING_FACE_HANDS,
                        SymptomKey.HEADACHE_SEVERE,
                        SymptomKey.BLURRED_VISION,
                        SymptomKey.BLEEDING,
                        SymptomKey.REDUCED_BABY_MOVEMENT
                    )
                )
            )
        )
    }

    @Test
    fun newborn_allFourDangerSigns_trigger() {
        val record = visit(
            category = PatientCategory.NEWBORN,
            symptoms = listOf(
                SymptomKey.FEVER,
                SymptomKey.NOT_FEEDING,
                SymptomKey.FAST_BREATHING,
                SymptomKey.YELLOW_SKIN
            )
        )
        val result = WarningEngine.evaluateWarnings(record)
        assertEquals(
            listOf(
                WarningType.NEWBORN_FEVER,
                WarningType.NEWBORN_NOT_FEEDING,
                WarningType.NEWBORN_FAST_BREATHING,
                WarningType.NEWBORN_YELLOW_SKIN
            ),
            result
        )
    }

    @Test
    fun child_missedVaccinationAndDiarrhoeaAndFeverOver3Days_trigger() {
        val direct = visit(
            category = PatientCategory.CHILD,
            symptoms = listOf(
                SymptomKey.MISSED_VACCINATION,
                SymptomKey.FEVER_OVER_3_DAYS,
                SymptomKey.DIARRHOEA_SEVERE
            )
        )
        assertEquals(
            listOf(
                WarningType.CHILD_MISSED_VACCINATION,
                WarningType.CHILD_FEVER_OVER_3_DAYS,
                WarningType.CHILD_DIARRHOEA_SEVERE
            ),
            WarningEngine.evaluateWarnings(direct)
        )
    }

    @Test
    fun child_feverAcrossTwoVisitsSpanningMoreThan3Days_triggers() {
        val past = visit(
            id = "v_past",
            patientId = "child1",
            category = PatientCategory.CHILD,
            date = today.minusDays(4),
            symptoms = listOf(SymptomKey.FEVER)
        )
        val current = visit(
            id = "v_now",
            patientId = "child1",
            category = PatientCategory.CHILD,
            date = today,
            symptoms = listOf(SymptomKey.FEVER)
        )
        val result = WarningEngine.evaluateWarnings(current, listOf(past))
        assertEquals(listOf(WarningType.CHILD_FEVER_OVER_3_DAYS), result)
    }

    @Test
    fun child_feverWithin3Days_doesNotTriggerOver3DaysWarning() {
        val past = visit(
            id = "v_past",
            patientId = "child1",
            category = PatientCategory.CHILD,
            date = today.minusDays(2),
            symptoms = listOf(SymptomKey.FEVER)
        )
        val current = visit(
            id = "v_now",
            patientId = "child1",
            category = PatientCategory.CHILD,
            date = today,
            symptoms = listOf(SymptomKey.FEVER)
        )
        val result = WarningEngine.evaluateWarnings(current, listOf(past))
        assertTrue(result.isEmpty())
    }

    @Test
    fun tbAndChronic_missedDosesAndCoughWithBlood_trigger() {
        val tbVisit = visit(
            category = PatientCategory.TB,
            symptoms = listOf(SymptomKey.MISSED_MEDICINE_DOSES, SymptomKey.COUGH_WITH_BLOOD)
        )
        assertEquals(
            listOf(WarningType.TB_CHRONIC_MISSED_DOSES, WarningType.TB_CHRONIC_COUGH_BLOOD),
            WarningEngine.evaluateWarnings(tbVisit)
        )

        val chronicVisit = visit(
            category = PatientCategory.BP_DIABETES,
            symptoms = listOf(SymptomKey.MISSED_MEDICINE_DOSES)
        )
        assertEquals(
            listOf(WarningType.TB_CHRONIC_MISSED_DOSES),
            WarningEngine.evaluateWarnings(chronicVisit)
        )
    }

    @Test
    fun safetyFilter_rejectsDiseaseAndMedicineTerms() {
        assertTrue(SafetyFilter.containsProhibitedTerm("Possible preeclampsia detected"))
        assertTrue(SafetyFilter.containsProhibitedTerm("Give paracetamol 500 mg"))
        assertFalse(SafetyFilter.containsProhibitedTerm("Swelling in feet and headache"))
        assertEquals(
            "Other sign",
            SafetyFilter.sanitizeFreeText("Take ibuprofen tablet", "Other sign")
        )
    }

    @Test
    fun all13MainLanguages_containZeroProhibitedTerms() {
        MAIN_LANGUAGES.forEach { lang ->
            val strings = StringsRegistry.getStrings(lang.code)
            WarningType.entries.forEach { type ->
                val text = strings.warningText(type)
                assertTrue("Blank warning for ${lang.code} $type", text.isNotBlank())
                assertFalse("Prohibited term in ${lang.code} $type", SafetyFilter.containsProhibitedTerm(text))
            }
        }
    }
}
