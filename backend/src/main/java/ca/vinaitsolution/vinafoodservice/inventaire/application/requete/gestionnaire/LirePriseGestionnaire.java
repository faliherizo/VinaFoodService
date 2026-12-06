package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.LirePriseRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.Optional;

/** Une prise d'inventaire, si son site est dans la portée de lecture. */
public class LirePriseGestionnaire {

    private final ContexteInventaire contexte;
    private final LecturesInventaire lectures;

    public LirePriseGestionnaire(ContexteInventaire contexte, LecturesInventaire lectures) {
        this.contexte = contexte;
        this.lectures = lectures;
    }

    /** Vide : prise inconnue, d'un autre tenant ou d'un site hors de la portée de {@code inventaire.lire} ({@link PriseIntrouvable}). */
    public Optional<PriseVue> traiter(LirePriseRequete requete) {
        return lectures.prises().prise(requete.locataire(), requete.prise())
                .filter(prise -> contexte.autorise(new SiteId(prise.siteId()), PermissionInventaire.LIRE))
                .map(prise -> lectures.prise(requete.locataire(), prise));
    }
}
