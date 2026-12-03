package ca.vinaitsolution.vinafoodservice.audit.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.audit.application.port.JournalConfigurationLecture;
import ca.vinaitsolution.vinafoodservice.audit.application.requete.LireVersionsRequete;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.EntreeJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.application.vue.VersionJournalVue;
import ca.vinaitsolution.vinafoodservice.audit.domaine.service.Differences;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

/**
 * Versions d'un objet et leurs écarts avec la précédente (MT-05, règle 4, CA-3) : toutes restent consultables ; l'écart de la
 * plus ancienne version d'une page est calculé sur la version qui la précède, lue à part.
 */
public class LireVersionsGestionnaire {

    static final String FAMILLE_REQUISE = "audit.journal.famille-requise";
    static final String OBJET_REQUIS = "audit.journal.objet-requis";

    private final JournalConfigurationLecture lecture;

    public LireVersionsGestionnaire(JournalConfigurationLecture lecture) {
        this.lecture = lecture;
    }

    public Page<VersionJournalVue> traiter(LireVersionsRequete requete) {
        Optional<String> saisieFamille = requete.famille().filter(texte -> !texte.isBlank());
        Optional<String> saisieObjet = requete.objet().filter(texte -> !texte.isBlank());
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (saisieFamille.isEmpty()) {
            erreurs.add(new ErreurChamp("famille", FAMILLE_REQUISE));
        }
        if (saisieObjet.isEmpty()) {
            erreurs.add(new ErreurChamp("objet", OBJET_REQUIS));
        }
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        String famille = saisieFamille.orElseThrow();
        String objet = saisieObjet.orElseThrow();
        Page<EntreeJournalVue> page = lecture.versions(requete.locataire(), famille, objet, requete.pagination());
        List<EntreeJournalVue> entrees = page.elements();
        return page.convertir(entree -> new VersionJournalVue(entree, ecarts(precedente(requete.locataire(), famille, entrees, entree),
                entree)));
    }

    private Optional<EntreeJournalVue> precedente(LocataireId locataire, String famille, List<EntreeJournalVue> entrees,
                                                  EntreeJournalVue entree) {
        Optional<EntreeJournalVue> dansLaPage = entrees.stream().filter(candidate -> candidate.version() == entree.version() - 1)
                .findFirst();
        return dansLaPage.isPresent() || entree.version() == 1 ? dansLaPage
                : lecture.version(locataire, famille, entree.objet(), entree.version() - 1);
    }

    private static List<VersionJournalVue.Ecart> ecarts(Optional<EntreeJournalVue> precedente, EntreeJournalVue entree) {
        Map<String, String> avant = precedente.map(EntreeJournalVue::contenu).orElse(new TreeMap<>());
        return precedente.isEmpty() ? List.of() : Differences.entre(new TreeMap<>(avant), entree.contenu()).stream()
                .map(ecart -> new VersionJournalVue.Ecart(ecart.chemin(), ecart.nature().name(), ecart.avant(), ecart.apres())).toList();
    }
}
