package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.LectureComposeeBornee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.ReferencesCongelationRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesLots;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.SourcesReferencesCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferenceInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.ReferencesCongelationVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.SurplusCongelableVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DureeConservation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.RoleReference;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;

import java.math.BigDecimal;
import java.util.List;

/**
 * Ce que propose la saisie d'une congélation sur un site (VF-12, EF-44) : ses lieux de stockage, les durées de conservation du
 * tenant dont le code est une période lisible (retirées comprises, marquées), et les surplus encore utilisables aujourd'hui qui ont
 * des portions à congeler.
 */
public class ReferencesCongelationGestionnaire {

    private final ContexteInventaire contexte;
    private final LecturesLots lots;
    private final SourcesReferencesCongelation sources;

    public ReferencesCongelationGestionnaire(ContexteInventaire contexte, LecturesLots lots, SourcesReferencesCongelation sources) {
        this.contexte = contexte;
        this.lots = lots;
        this.sources = sources;
    }

    /** @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.lire}, inconnu ou d'un autre tenant */
    @LectureComposeeBornee(borne = "lieux de stockage d'un site ; durées du référentiel du tenant ; ≤ 100 surplus utilisables")
    public ReferencesCongelationVue traiter(ReferencesCongelationRequete requete) {
        LocataireId locataire = requete.locataire();
        contexte.exigerSite(locataire, requete.site(), PermissionInventaire.LIRE);
        List<ReferenceInventaireVue> durees = sources.references().valeurs(locataire, RoleReference.DUREES_CONSERVATION).stream()
                .filter(valeur -> DureeConservation.lire(valeur.code()).isPresent()).toList();
        List<SurplusCongelableVue> surplus = sources.surplus().utilisables(locataire, requete.site(), lots.horloge().aujourdhui()).stream()
                .map(vue -> new SurplusCongelableVue(vue, vue.portions().subtract(sources.congelations()
                        .congeleDuSurplus(locataire, new SurplusId(vue.id())))))
                .filter(congelable -> congelable.portionsCongelables().compareTo(BigDecimal.ZERO) > 0).toList();
        return new ReferencesCongelationVue(lots.lieux().lieux(locataire, requete.site()), durees, surplus);
    }
}
