package no.nav.hjelpemidler.service

import io.kotest.matchers.maps.shouldContain
import io.kotest.matchers.shouldBe
import io.kotest.matchers.string.shouldContain
import io.mockk.every
import io.mockk.mockk
import io.mockk.slot
import kotlinx.coroutines.test.runTest
import no.nav.hjelpemidler.database.Database
import no.nav.hjelpemidler.database.JdbcOperations
import no.nav.hjelpemidler.database.Row
import no.nav.hjelpemidler.database.UpdateResult
import no.nav.hjelpemidler.database.createTestDataSource
import no.nav.hjelpemidler.database.testTransaction
import no.nav.hjelpemidler.database.transaction
import no.nav.hjelpemidler.models.Resultat
import no.nav.hjelpemidler.models.Serviceforespørsel
import no.nav.hjelpemidler.models.SfArtikkel
import no.nav.hjelpemidler.models.Stønadsklasse
import org.junit.jupiter.api.Test

class ServiceforespørselDaoTest {
    @Test
    fun `Skal opprette serviceforespørsel`() = runTest {
        testTransaction {
            serviceforespørselDao.opprettServiceforespørsel(
                serviceforespørsel(),
            )
        } shouldBe 1
    }

    @Test
    fun `Skal sette kontaktopplysninger`() {
        val (sql, params) = fangOpprettelse()
        sql shouldContain "json_notatinfo_in, kontakt_opplysninger"
        sql shouldContain ":notat, :kontaktopplysninger"
        params shouldContain ("kontaktopplysninger" to "Navn Navnesen, telefon: 11111111")
    }

    @Test
    fun `Skal lagre kontaktopplysninger uendret eller null`() = runTest {
        val dataSource = createTestDataSource()
        val kontaktopplysninger = "Kontakt \"test\"\ntelefon: 11111111"
        Database(dataSource).use {
            transaction(dataSource) { tx ->
                val dao = ServiceforespørselDao(tx)
                dao.opprettServiceforespørsel(serviceforespørsel().copy(kontaktopplysninger = kontaktopplysninger))
                dao.opprettServiceforespørsel(serviceforespørsel().copy(kontaktopplysninger = null))

                tx.list(
                    "SELECT kontakt_opplysninger FROM apps.xxrtv_cs_digihot_sf_opprett ORDER BY id",
                    emptyMap(),
                    Row::asMap,
                ).map { row -> row["KONTAKT_OPPLYSNINGER"] } shouldBe listOf(kontaktopplysninger, null)
            }
        }
    }

    private fun fangOpprettelse(): Pair<String, Map<String, Any?>> {
        val tx = mockk<JdbcOperations>()
        val sql = slot<CharSequence>()
        val params = slot<Map<String, Any?>>()
        every { tx.update(capture(sql), capture(params)) } returns UpdateResult(1)

        ServiceforespørselDao(tx).opprettServiceforespørsel(serviceforespørsel()) shouldBe 1

        return sql.captured.toString() to params.captured
    }

    private fun serviceforespørsel() = Serviceforespørsel(
        fødselsnummer = "12345678910",
        navn = "",
        stønadsklasse = Stønadsklasse.HJDAAN,
        resultat = Resultat.IM,
        referansenummer = "1",
        problemsammendrag = "1; terskeleliminator",
        kontaktopplysninger = "Navn Navnesen, telefon: 11111111",
        artikler = listOf(
            SfArtikkel(hmsnr = "1", antall = "1"),
            SfArtikkel(hmsnr = "2", antall = "1"),
        ),
    )
}
