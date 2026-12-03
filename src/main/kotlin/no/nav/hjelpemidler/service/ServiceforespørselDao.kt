package no.nav.hjelpemidler.service

import io.github.oshai.kotlinlogging.KotlinLogging
import no.nav.hjelpemidler.configuration.Environment
import no.nav.hjelpemidler.database.JdbcOperations
import no.nav.hjelpemidler.database.parameterOf
import no.nav.hjelpemidler.models.Serviceforespørsel
import no.nav.hjelpemidler.models.ServiceforespørselFeil
import no.nav.hjelpemidler.serialization.jackson.jsonMapper

private val log = KotlinLogging.logger {}

class ServiceforespørselDao(
    private val tx: JdbcOperations,
) {
    fun opprettServiceforespørsel(sf: Serviceforespørsel): Int {
        val sql = """
                INSERT INTO apps.xxrtv_cs_digihot_sf_opprett
                (id, fnr, navn, stonadsklass, sakstype, resultat, sfdato, referansenummer, kilde, processed, last_update_date,
                 last_updated_by, creation_date, created_by, job_id, saksblokk, beskrivelse, json_artikkelinfo_in, json_notatinfo_in, kontakt_opplysninger)
                VALUES (apps.xxrtv_cs_digihot_sf_opprett_s.nextval, :fnr, :navn, :stonadsklasse, :sakstype, :resultat, SYSDATE,
                        :referansenummer, :kilde, :processed, SYSDATE, :oppdatertAv, SYSDATE, :oppdatertAv, :jobId, 'X', :beskrivelse, :artikler, :notat, :kontaktopplysninger )
        """.trimIndent()

        val params = mutableMapOf(
            "fnr" to sf.fødselsnummer,
            "navn" to sf.navn,
            "stonadsklasse" to sf.stønadsklasse.name,
            "sakstype" to "S",
            "resultat" to sf.resultat.name,
            "referansenummer" to sf.referansenummer,
            "kilde" to sf.kilde,
            "processed" to "N",
            "oppdatertAv" to no.nav.hjelpemidler.Configuration.OEBS_BRUKER_ID,
            "jobId" to -1,
            "beskrivelse" to parameterOf(sf.problemsammendrag),
            "artikler" to when {
                sf.artikler.isNullOrEmpty() -> parameterOf<String>(null)

                else -> {
                    // Map forsendelsesinfo/utleveringsmerknad  til hver artikkel slik at dette vises pr kostnadslinje på SF
                    val artiklerMedShippingInstructions = if (!sf.forsendelsesinfo.isNullOrBlank()) {
                        sf.artikler.map { it.copy(shippinginstructions = sf.forsendelsesinfo) }
                    } else {
                        sf.artikler
                    }
                    jsonMapper.writeValueAsString(artiklerMedShippingInstructions)
                }
            },
            "notat" to when {
                sf.notat == null -> parameterOf<String>(null)
                else -> jsonMapper.writeValueAsString(sf.notat)
            },
            "kontaktopplysninger" to when {
                sf.kontaktopplysninger == null -> parameterOf<String>(null)
                else -> jsonMapper.writeValueAsString(sf.kontaktopplysninger)
            },
        )

        return tx.update(sql, params).actualRowCount
    }
}
