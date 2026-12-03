package ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.mappeur.EntreeJournalMappeur;
import ca.vinaitsolution.vinafoodservice.audit.application.port.CalculEmpreinte;
import ca.vinaitsolution.vinafoodservice.audit.application.port.JournalConfigurationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.VerifierChaineRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VerificationChaineVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.service.ChaineEmpreintes;
import ca.vinaitsolution.vinafoodservice.audit.domaine.valeur.TeteChaine;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;

import java.util.List;
import java.util.Optional;

/** Vérifie toute la chaîne du tenant par pages de {@value Pagination#TAILLE_MAXIMALE} (MT-05, règle 3, CA-4). */
public class VerifierChaineGestionnaire {

    private final JournalConfigurationLecture lecture;
    private final CalculEmpreinte calcul;

    public VerifierChaineGestionnaire(JournalConfigurationLecture lecture, CalculEmpreinte calcul) {
        this.lecture = lecture;
        this.calcul = calcul;
    }

    public Optional<VerificationChaineVue> traiter(VerifierChaineRequete requete) {
        TeteChaine tete = TeteChaine.INITIALE;
        int numero = 1;
        Page<EntreeJournalVue> page;
        do {
            page = lecture.chaine(requete.locataire(), new Pagination(numero, Pagination.TAILLE_MAXIMALE));
            List<EntreeJournalVue> entrees = page.elements();
            Optional<Long> altere = ChaineEmpreintes.premierRangAltere(tete, entrees.stream()
                    .map(vue -> EntreeJournalMappeur.entree(requete.locataire(), vue)).toList(), calcul::empreinte);
            if (altere.isPresent()) {
                return Optional.of(new VerificationChaineVue(false, page.total(), altere));
            }
            tete = entrees.isEmpty() ? tete : new TeteChaine(entrees.getLast().rang(), entrees.getLast().chainage().empreinte());
            numero++;
        } while (numero <= page.totalPages());
        return Optional.of(new VerificationChaineVue(true, page.total(), Optional.empty()));
    }
}
