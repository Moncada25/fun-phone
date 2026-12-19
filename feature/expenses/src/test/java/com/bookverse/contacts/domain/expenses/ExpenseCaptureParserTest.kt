package com.bookverse.contacts.domain.expenses

import com.bookverse.contacts.data.expenses.ExpenseType
import java.time.LocalDate
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ExpenseCaptureParserTest {
    private val today = LocalDate.of(2026, 12, 17)
    private val colombia = Locale.forLanguageTag("es-CO")
    private val germany = Locale.GERMANY
    private val france = Locale.FRANCE
    private val brazil = Locale.forLanguageTag("pt-BR")

    private fun parse(text: String, locale: Locale = colombia, fractionDigits: Int = 0) =
        ExpenseCaptureParser.parse(text, locale, today, fractionDigits)

    @Test
    fun readsNoteAmountAndRelativeDateFromOneLine() {
        val draft = parse("almuerzo 25000 ayer")

        assertEquals(25000.0, draft.amount!!, 0.0)
        assertEquals(today.minusDays(1), draft.date)
        assertEquals("Almuerzo", draft.note)
        assertNull(draft.type)
    }

    @Test
    fun leavesMissingFieldsEmpty() {
        assertEquals(ExpenseCaptureDraft(), parse("   "))
        assertEquals(ExpenseCaptureDraft(note = "Almuerzo con amigos"), parse("almuerzo con amigos"))
        assertEquals(ExpenseCaptureDraft(amount = 4500.0), parse("4500"))
    }

    @Test
    fun aLeadingSignSetsTheType() {
        assertEquals(ExpenseType.INCOME, parse("+1500000 salario").type)
        assertEquals(ExpenseType.INCOME, parse("+ 1500000 salario").type)
        assertEquals(ExpenseType.EXPENSE, parse("-20000 taxi").type)
        assertEquals(1500000.0, parse("+ 1500000 salario").amount!!, 0.0)
        assertEquals("Salario", parse("+1500000 salario").note)
    }

    @Test
    fun aLoneSeparatorBeforeThreeDigitsGroupsThousands() {
        assertEquals(25000.0, parse("taxi 25.000").amount!!, 0.0)
        assertEquals(25000.0, parse("taxi 25,000").amount!!, 0.0)
        assertEquals(25000.0, parse("taxi 25.000", Locale.US, 2).amount!!, 0.0)
        assertEquals(1250000.0, parse("arriendo 1.250.000").amount!!, 0.0)
        assertEquals(1250000.0, parse("rent 1'250'000", Locale.US, 2).amount!!, 0.0)
    }

    @Test
    fun readsDecimalsWithEitherSeparator() {
        assertEquals(12.5, parse("coffee 12.5", Locale.US, 2).amount!!, 0.0)
        assertEquals(12.5, parse("kaffee 12,50", germany, 2).amount!!, 0.0)
        assertEquals(1234.56, parse("flight 1,234.56", Locale.US, 2).amount!!, 0.0)
        assertEquals(1234.56, parse("flug 1.234,56", germany, 2).amount!!, 0.0)
        assertEquals(12.345, parse("coffee 12.345", Locale.US, 3).amount!!, 0.0)
        assertEquals(3.5, parse("coffee 3.5.", Locale.US, 2).amount!!, 0.0)
    }

    @Test
    fun roundsToTheFractionDigitsOfTheCurrency() {
        assertEquals(13.0, parse("cafe 12.5").amount!!, 0.0)
        assertEquals(12.35, parse("coffee 12.3456", Locale.US, 2).amount!!, 0.0)
    }

    @Test
    fun multipliesByThousandWithASuffixOrAWord() {
        assertEquals(25000.0, parse("almuerzo 25k").amount!!, 0.0)
        assertEquals(2500.0, parse("almuerzo 2.5K").amount!!, 0.0)
        assertEquals(25000.0, parse("almuerzo 25 mil").amount!!, 0.0)
        assertEquals(25000.0, parse("lunch 25 thousand", Locale.US).amount!!, 0.0)
        assertEquals(25000.0, parse("essen 25 tausend", germany).amount!!, 0.0)
        assertEquals(25000.0, parse("repas 25 mille", france).amount!!, 0.0)
        assertEquals("Almuerzo", parse("almuerzo 25 mil").note)
    }

    @Test
    fun prefersTheAmountNextToACurrencySymbolAndOtherwiseTheLargest() {
        assertEquals(15000.0, parse("2 cervezas 15000").amount!!, 0.0)
        assertEquals("2 cervezas", parse("2 cervezas 15000").note)
        assertEquals(900.0, parse("iphone 15000 cuota \$900").amount!!, 0.0)
        assertEquals(900.0, parse("iphone 15000 cuota 900€").amount!!, 0.0)
        assertEquals(900.0, parse("iphone 15000 cuota \$ 900").amount!!, 0.0)
        assertEquals("Iphone 15000 cuota", parse("iphone 15000 cuota \$ 900").note)
    }

    @Test
    fun readsRelativeDatesInTheFivePublishedLanguages() {
        assertEquals(today, parse("lunch 10 today", Locale.US).date)
        assertEquals(today, parse("almuerzo 10 hoy").date)
        assertEquals(today, parse("essen 10 heute", germany).date)
        assertEquals(today, parse("repas 10 aujourd\u2019hui", france).date)
        assertEquals(today, parse("almoço 10 hoje", brazil).date)
        assertEquals(today.minusDays(1), parse("lunch 10 Yesterday", Locale.US).date)
        assertEquals(today.minusDays(1), parse("essen 10 gestern", germany).date)
        assertEquals(today.minusDays(1), parse("repas 10 hier", france).date)
        assertEquals(today.minusDays(1), parse("almoço 10 ontem", brazil).date)
        assertEquals(today.minusDays(2), parse("lunch 10 the day before yesterday", Locale.US).date)
        assertEquals(today.minusDays(2), parse("almuerzo 10 antes de ayer").date)
        assertEquals(today.minusDays(2), parse("almuerzo 10 anteayer,").date)
        assertEquals(today.minusDays(2), parse("essen 10 vorgestern", germany).date)
        assertEquals(today.minusDays(2), parse("repas 10 avant-hier", france).date)
        assertEquals(today.minusDays(2), parse("almoço 10 anteontem", brazil).date)
    }

    @Test
    fun removesTheDateWordsFromTheNote() {
        assertEquals("Lunch", parse("lunch 10 the day before yesterday", Locale.US).note)
        assertEquals("Almuerzo", parse("antes de ayer almuerzo 10").note)
    }

    @Test
    fun hierIsOnlyADateInFrench() {
        val german = parse("hier gekauft 10", germany)

        assertNull(german.date)
        assertEquals("Hier gekauft", german.note)
    }

    @Test
    fun readsExplicitDatesInTheOrderOfTheLocale() {
        assertEquals(LocalDate.of(2026, 5, 3), parse("almuerzo 10 3/5").date)
        assertEquals(LocalDate.of(2026, 3, 5), parse("lunch 10 3/5", Locale.US).date)
        assertEquals(LocalDate.of(2025, 5, 3), parse("almuerzo 10 03-05-2025").date)
        assertEquals(LocalDate.of(2025, 5, 3), parse("almuerzo 10 3/5/25").date)
        assertEquals(LocalDate.of(2026, 5, 3), parse("essen 10 3.5.", germany).date)
        assertEquals(LocalDate.of(2025, 5, 3), parse("essen 10 03.05.2025", germany).date)
    }

    @Test
    fun aDateWithoutYearNeverLandsInTheFuture() {
        assertEquals(LocalDate.of(2025, 12, 31), parse("cena 10 31/12").date)
        assertEquals(today, parse("cena 10 17/12").date)
    }

    @Test
    fun anImpossibleDateStaysInTheNote() {
        val draft = parse("cena 10 31/02")

        assertNull(draft.date)
        assertEquals(10.0, draft.amount!!, 0.0)
        assertEquals("Cena 31/02", draft.note)
    }

    @Test
    fun aTimeIsNotAnAmount() {
        val draft = parse("cine 18:30 20000")

        assertEquals(20000.0, draft.amount!!, 0.0)
        assertEquals("Cine 18:30", draft.note)
    }

    @Test
    fun zeroIsNotAnAmount() {
        assertNull(parse("nada 0").amount)
    }

    @Test
    fun readsTypicalSpeechTranscripts() {
        val spanish = parse("almuerzo 25 mil ayer")
        assertEquals(25000.0, spanish.amount!!, 0.0)
        assertEquals(today.minusDays(1), spanish.date)
        assertEquals("Almuerzo", spanish.note)

        val english = parse("coffee \$4.50 today", Locale.US, 2)
        assertEquals(4.5, english.amount!!, 0.0)
        assertEquals(today, english.date)
        assertEquals("Coffee", english.note)

        val german = parse("Taxi 18,90 € gestern", germany, 2)
        assertEquals(18.9, german.amount!!, 0.0)
        assertEquals("Taxi", german.note)

        val spelledOut = parse("almuerzo veinticinco mil")
        assertNull(spelledOut.amount)
    }

    private fun shared(text: String, locale: Locale = colombia, fractionDigits: Int = 0) =
        ExpenseCaptureParser.parseSharedText(text, locale, today, fractionDigits)

    @Test
    fun aCurrencyCodeNextToTheAmountMarksItAndLeavesTheNote() {
        val draft = parse("hotel 2 noches 350 USD", Locale.US, 2)

        assertEquals(350.0, draft.amount!!, 0.0)
        assertEquals("Hotel 2 noches", draft.note)
    }

    @Test
    fun sharedTextTakesTheAmountNextToTheCurrencyNotTheAccountOrTheCard() {
        val draft = shared(
            "Banco Ejemplo: compra aprobada por \$45.900 en TIENDA DEMO con tu tarjeta *1234 " +
                "el 15/12/2026 a las 18:42. Referencia 900123456789. Saldo disponible 1.250.000",
        )

        assertEquals(45900.0, draft.amount!!, 0.0)
        assertEquals(LocalDate.of(2026, 12, 15), draft.date)
        assertNull(draft.type)
    }

    @Test
    fun sharedTextReadsACodeBeforeTheAmountAndAnIsoDate() {
        val draft = shared("Payment of USD 23.40 to DEMO STORE on 2026-12-16.", Locale.US, 2)

        assertEquals(23.4, draft.amount!!, 0.0)
        assertEquals(LocalDate.of(2026, 12, 16), draft.date)
    }

    @Test
    fun sharedTextWithoutCurrencyTakesTheLargestNumberThatIsNotALongDigitRun() {
        val draft = shared("Transferencia enviada\nValor 80.000\nCuenta 3001234567\nComprobante 0000482215")

        assertEquals(80000.0, draft.amount!!, 0.0)
        assertNull(draft.date)
    }

    @Test
    fun sharedTextUsesItsFirstLineAsTheNoteAndCutsItShort() {
        val draft = shared("\n  Pago   exitoso en Demo  \nValor: (\$12.000)\n")
        val long = shared("x".repeat(200) + " \$5")

        assertEquals("Pago exitoso en Demo", draft.note)
        assertEquals(12000.0, draft.amount!!, 0.0)
        assertEquals(80, long.note!!.length)
    }

    @Test
    fun sharedTextWithoutNumbersOnlyGivesTheNote() {
        assertEquals(ExpenseCaptureDraft(note = "Hola"), shared("Hola"))
        assertEquals(ExpenseCaptureDraft(), shared("  \n "))
    }
}
