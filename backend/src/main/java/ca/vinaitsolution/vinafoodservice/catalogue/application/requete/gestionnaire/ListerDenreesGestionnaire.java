package ca.vinaitsolution.vinafoodservice.catalogue.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.catalogue.application.critere.CriteresDenrees;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.DenreeLecture;
import ca.vinaitsolution.vinafoodservice.catalogue.application.port.PorteeCatalogue;
import ca.vinaitsolution.vinafoodservice.catalogue.application.requete.ListerDenreesRequete;
import ca.vinaitsolution.vinafoodservice.catalogue.application.vue.DenreeResumeVue;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.exception.CatalogueHorsPortee;
import ca.vinaitsolution.vinafoodservice.catalogue.domaine.valeur.PermissionCatalogue;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.util.Optional;

/** Denrées du tenant par page, triées par nom, filtrées côté serveur (EF-29) ; filtres combinables. */
public class ListerDenreesGestionnaire {

    static final int RECHERCHE_MAXIMALE = 100;
    static final String RECHERCHE_TROP_LONGUE = "catalogue.recherche.trop-longue";

    private final DenreeLecture lecture;
    private final PorteeCatalogue portee;

    public ListerDenreesGestionnaire(DenreeLecture lecture, PorteeCatalogue portee) {
        this.lecture = lecture;
        this.portee = portee;
    }

    /**
     * @throws CatalogueHorsPortee si la permission de lire ne vaut sur aucun site
     * @throws ValidationEchouee   sur le champ {@code recherche} au-delà de {@value #RECHERCHE_MAXIMALE} caractères
     */
    public Page<DenreeResumeVue> traiter(ListerDenreesRequete requete) {
        if (!portee.estOuverte(PermissionCatalogue.LIRE)) {
            throw new CatalogueHorsPortee();
        }
        Optional<String> recherche = requete.recherche().map(String::strip).filter(texte -> !texte.isEmpty());
        if (recherche.filter(texte -> texte.length() > RECHERCHE_MAXIMALE).isPresent()) {
            throw ValidationEchouee.surLeChamp("recherche", RECHERCHE_TROP_LONGUE);
        }
        ListerDenreesRequete.Filtres filtres = requete.filtres();
        return lecture.denrees(requete.locataire(), new CriteresDenrees(recherche, filtres.categorie(), filtres.allergene(),
                filtres.inclureRetirees()), requete.pagination());
    }
}
