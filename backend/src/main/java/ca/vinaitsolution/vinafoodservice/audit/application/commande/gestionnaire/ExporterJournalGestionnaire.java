package ca.vinaitsolution.vinafoodservice.audit.application.commande.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.commande.ExporterJournalCommande;
import ca.vinaitsolution.vinafoodservice.audit.application.critere.CriteresJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.port.FormatJournal;
import ca.vinaitsolution.vinafoodservice.audit.application.port.JournalConfigurationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.VerifierChaineRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire.VerifierChaineGestionnaire;
import ca.vinaitsolution.vinafoodservice.audit.application.validator.PeriodeJournalValidation;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.FichierJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VerificationChaineVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.exception.ExportJournalTropVolumineux;
import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ModificationConfiguration;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Optional;

/**
 * Export de preuve du journal d'une période (MT-05, règle 5, CA-5) : entrées (au plus {@value #MAXIMUM}) et vérification de la
 * chaîne, dans le format demandé ; l'export est lui-même journalisé.
 */
public class ExporterJournalGestionnaire {

    public static final int MAXIMUM = 10_000;
    static final String DEBUT_REQUIS = "audit.journal.debut-requis";
    static final String FIN_REQUISE = "audit.journal.fin-requise";
    static final String FORMAT_INCONNU = "audit.journal.format-inconnu";

    private final JournalConfigurationLecture lecture;
    private final VerifierChaineGestionnaire verification;
    private final List<FormatJournal> formats;

    public ExporterJournalGestionnaire(JournalConfigurationLecture lecture, VerifierChaineGestionnaire verification,
                                       List<FormatJournal> formats) {
        this.lecture = lecture;
        this.verification = verification;
        this.formats = List.copyOf(formats);
    }

    @ModificationConfiguration(domaine = "audit.journal.exporter")
    public FichierJournalVue traiter(ExporterJournalCommande commande) {
        FormatJournal format = controler(commande);
        LocalDate debut = commande.debut().orElseThrow();
        LocalDate fin = commande.fin().orElseThrow();
        CriteresJournal criteres = new CriteresJournal(Optional.empty(), Optional.empty(), Optional.empty(), commande.debut(), commande.fin());
        List<EntreeJournalVue> entrees = new ArrayList<>();
        int numero = 1;
        Page<EntreeJournalVue> page;
        do {
            page = lecture.lister(commande.locataire(), criteres, new Pagination(numero, Pagination.TAILLE_MAXIMALE));
            if (page.total() > MAXIMUM) {
                throw new ExportJournalTropVolumineux();
            }
            entrees.addAll(page.elements());
            numero++;
        } while (numero <= page.totalPages());
        VerificationChaineVue resultat = verification.traiter(new VerifierChaineRequete(commande.locataire())).orElseThrow();
        return new FichierJournalVue("journal-configuration-" + debut + "_" + fin, format.format(), format.produire(entrees, resultat));
    }

    private FormatJournal controler(ExporterJournalCommande commande) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (commande.debut().isEmpty()) {
            erreurs.add(new ErreurChamp("debut", DEBUT_REQUIS));
        }
        if (commande.fin().isEmpty()) {
            erreurs.add(new ErreurChamp("fin", FIN_REQUISE));
        }
        Optional<FormatJournal> format = commande.format().map(code -> code.toUpperCase(Locale.ROOT))
                .flatMap(code -> formats.stream().filter(candidat -> candidat.format().equals(code)).findFirst());
        if (format.isEmpty()) {
            erreurs.add(new ErreurChamp("format", FORMAT_INCONNU));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        PeriodeJournalValidation.controler(commande.debut(), commande.fin());
        return format.orElseThrow();
    }
}
