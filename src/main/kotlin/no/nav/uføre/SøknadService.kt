package no.nav.uføre

import io.github.oshai.kotlinlogging.KotlinLogging

private val logger = KotlinLogging.logger {}

class SøknadService(
    private val safClient: SafClient,
    private val oppgaveClient: OppgaveClient,
    private val målinger: Målinger
) {

    suspend fun mottaDokument(journalpostId: String) {
        val journalpost = safClient.hentJournalpost(journalpostId)

        if (journalpost.journalstatus != Journalstatus.MOTTATT) {
            logger.info { "Avslutter videre behandling da journalpost ${journalpost.journalpostId} har status ${journalpost.journalstatus}" }
            return
        }

        if (journalpost.bruker == null) {
            logger.info { "Bruker er null for journalpost $journalpostId" }
        } else {
            logger.info { "Bruker er av typen ${journalpost.bruker.type}" }
        }

        målinger.kategoriserSøknad(journalpost)
        målinger.tellTitler(journalpost)

        if (journalpost.erDigitalSøknad()) {
            val søknad = safClient.hentJsonDokument(journalpost)
            logger.info(teamLogsMarker) { "Hentet journalpost ${journalpost.journalpostId} med sivilstatus ${søknad.data.data.hvaErDinSivilstatus}" }
            // TODO: automatisk journalføring
        } else {
            // TODO: Opprett journalføringsoppgave
        }

        val harOppgave = oppgaveClient.harJournalpostOppgave(journalpost.journalpostId)
        logger.info { "Har oppgave ${journalpost.journalpostId}: $harOppgave" }

        if (!harOppgave && erDev) {
            logger.info { "Prøver å opprette oppgave for journalpost: ${journalpost.journalpostId}" }
            oppgaveClient.opprettJournalføringsOppgave(journalpost)
        }
    }
}
