package ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.ExporterJournalCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.commande.ProduireDossierPreuvesCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresConsultations;
import ca.vinaitsolution.vinafoodservice.audit.application.port.ArchivePreuves;
import ca.vinaitsolution.vinafoodservice.audit.application.port.ConsultationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.AttesterIsolementRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.AttesterIsolementGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.ConsultationVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.DossierPreuvesVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.FichierJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.exception.DossierPreuvesTropVolumineux;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Dossier de preuves d'une période (MT-09 c, règle 3, CA-3) : journal de configuration et vérification de sa chaîne (dont l'export
 * est lui-même journalisé), consultations sensibles (au plus {@value #MAXIMUM}), attestation d'isolement, assemblés en archive.
 */
public class ProduireDossierPreuvesGestionnaire {

    public static final int MAXIMUM = 10_000;
    static final String FORMAT_JOURNAL = "CSV";

    private final ExporterJournalGestionnaire journal;
    private final ConsultationLecture consultations;
    private final AttesterIsolementGestionnaire isolement;
    private final ArchivePreuves archive;

    public ProduireDossierPreuvesGestionnaire(ExporterJournalGestionnaire journal, ConsultationLecture consultations,
                                              AttesterIsolementGestionnaire isolement, ArchivePreuves archive) {
        this.journal = journal;
        this.consultations = consultations;
        this.isolement = isolement;
        this.archive = archive;
    }

    public FichierJournalVue traiter(ProduireDossierPreuvesCommande commande) {
        FichierJournalVue exporte = journal.traiter(new ExporterJournalCommande(commande.locataire(), commande.debut(), commande.fin(),
                Optional.of(FORMAT_JOURNAL)));
        List<ConsultationVue> lues = consultations(commande);
        DossierPreuvesVue dossier = new DossierPreuvesVue(commande.debut().orElseThrow(), commande.fin().orElseThrow(), exporte, lues,
                isolement.traiter(new AttesterIsolementRequete(commande.locataire())).orElseThrow());
        return new FichierJournalVue("dossier-preuves-" + dossier.debut() + "_" + dossier.fin(), "ZIP", archive.assembler(dossier));
    }

    private List<ConsultationVue> consultations(ProduireDossierPreuvesCommande commande) {
        CriteresConsultations criteres = new CriteresConsultations(Optional.empty(), commande.debut(), commande.fin());
        List<ConsultationVue> lues = new ArrayList<>();
        int numero = 1;
        Page<ConsultationVue> page;
        do {
            page = consultations.lister(commande.locataire(), criteres, new Pagination(numero, Pagination.TAILLE_MAXIMALE));
            if (page.total() > MAXIMUM) {
                throw new DossierPreuvesTropVolumineux();
            }
            lues.addAll(page.elements());
            numero++;
        } while (numero <= page.totalPages());
        return lues;
    }
}
