package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.CongelationsSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.CongelationVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DelaiEcheance;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Registre de congélation d'un site (VF-12, EF-44) par date limite croissante : ce qui reste au congélateur, ou tout le registre ;
 * chaque inscription avec le nom de son auteur et l'échéance de sa date limite (« utiliser en priorité »).
 */
public class CongelationsSiteGestionnaire {

    private final ContexteInventaire contexte;
    private final LecturesLots lots;
    private final LecturesInventaire lectures;

    public CongelationsSiteGestionnaire(ContexteInventaire contexte, LecturesLots lots, LecturesInventaire lectures) {
        this.contexte = contexte;
        this.lots = lots;
        this.lectures = lectures;
    }

    /** @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.lire}, inconnu ou d'un autre tenant */
    public Page<CongelationVue> traiter(CongelationsSiteRequete requete) {
        LocataireId locataire = requete.locataire();
        contexte.exigerSite(locataire, requete.site(), PermissionInventaire.LIRE);
        LocalDate aujourdhui = lots.horloge().aujourdhui();
        DelaiEcheance delai = new DelaiEcheance(lectures.parametresCourants(locataire).delaiEcheanceJours());
        return lots.congelations().congelations(locataire, requete.site(), !requete.tout(), requete.pagination())
                .convertir(congelation -> new CongelationVue(congelation, lectures.nom(locataire, congelation.trace().auteur()),
                        delai.echeance(Optional.of(congelation.conservation().utiliserAuPlusTard()), aujourdhui)));
    }
}
