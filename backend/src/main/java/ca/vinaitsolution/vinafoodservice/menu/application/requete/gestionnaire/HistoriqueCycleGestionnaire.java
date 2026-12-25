package ca.vinaitsolution.vinafoodservice.menu.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.menu.application.port.HistoriqueMenusLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.requete.HistoriqueCycleRequete;
import ca.vinaitsolution.vinafoodservice.menu.application.service.AccesLectureCycle;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.HistoriqueCycleVue;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ModificationMenuVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.PermissionMenu;

import java.util.HashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Historique des remplacements de repas d'un cycle (VF-08, CA-14, EF-27), l'accès vérifié sur la projection du cycle (ADR 0003) ;
 * vide si le cycle est inconnu ou hors portée. Chaque auteur distinct de la page est nommé par le port publié de l'annuaire (VF-90 ;
 * au plus une lecture par auteur distinct de la page, bornée par la taille de page).
 */
public class HistoriqueCycleGestionnaire {

    private final AccesLectureCycle acces;
    private final HistoriqueMenusLecture historique;
    private final AnnuaireAuteurs annuaire;

    public HistoriqueCycleGestionnaire(AccesLectureCycle acces, HistoriqueMenusLecture historique, AnnuaireAuteurs annuaire) {
        this.acces = acces;
        this.historique = historique;
        this.annuaire = annuaire;
    }

    public Optional<HistoriqueCycleVue> traiter(HistoriqueCycleRequete requete) {
        if (!acces.estVisible(requete.locataire(), requete.cycle(), PermissionMenu.LIRE.code())) {
            return Optional.empty();
        }
        Page<ModificationMenuVue> page = historique.modifications(requete.locataire(), requete.cycle(), requete.pagination());
        Map<String, String> noms = new HashMap<>();
        page.elements().stream().map(ModificationMenuVue::auteur).distinct()
                .forEach(sujet -> annuaire.nomAffiche(requete.locataire(), new Acteur(sujet)).ifPresent(nom -> noms.put(sujet, nom)));
        return Optional.of(new HistoriqueCycleVue(page, noms));
    }
}
