package ca.vinaitsolution.vinafoodservice.inventaire.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.requete.PositionsSiteRequete;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.AnalysePositions;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.ContexteInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.LecturesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.service.PaginationMemoire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionDenreeVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.SiteInventaireIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SeuilEcart;

import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Positions des denrées d'un site (EF-33, EF-31), par nom : théorique, valeur, coût moyen, dernier compte et son écart, alerte. Les
 * positions d'un site sont bornées par le catalogue (≤ 6 000) : elles sont lues entières, nommées, triées puis paginées.
 */
public class PositionsSiteGestionnaire {

    private final ContexteInventaire contexte;
    private final LecturesInventaire lectures;
    private final DenreesInventaire denrees;

    public PositionsSiteGestionnaire(ContexteInventaire contexte, LecturesInventaire lectures, DenreesInventaire denrees) {
        this.contexte = contexte;
        this.lectures = lectures;
        this.denrees = denrees;
    }

    /** @throws SiteInventaireIntrouvable si le site est hors de la portée de {@code inventaire.lire}, inconnu ou d'un autre tenant */
    public Page<PositionDenreeVue> traiter(PositionsSiteRequete requete) {
        LocataireId locataire = requete.locataire();
        contexte.exigerSite(locataire, requete.site(), PermissionInventaire.LIRE);
        List<PositionVue> positions = lectures.mouvements().positionsDuSite(locataire, requete.site());
        AnalysePositions analyse = AnalysePositions.de(positions, lectures.prises().derniersComptages(locataire, requete.site()),
                new SeuilEcart(lectures.parametresCourants(locataire).seuilEcart()));
        Map<DenreeId, DenreeInventaireVue> connues = denrees.denrees(locataire, positions.stream()
                .map(position -> new DenreeId(position.denreeId())).collect(Collectors.toSet()));
        List<PositionDenreeVue> vues = positions.stream().filter(position -> connues.containsKey(new DenreeId(position.denreeId())))
                .map(position -> vue(position, connues.get(new DenreeId(position.denreeId())), analyse))
                .sorted(Comparator.comparing(PositionDenreeVue::nom).thenComparing(PositionDenreeVue::code)).toList();
        return PaginationMemoire.page(vues, requete.pagination());
    }

    private static PositionDenreeVue vue(PositionVue position, DenreeInventaireVue denree, AnalysePositions analyse) {
        return new PositionDenreeVue(denree.id(), denree.code(), denree.nom(), denree.conversions().unitePrincipale().valeur(),
                position.quantite(), position.valeur(), new Position(position.quantite(), position.valeur(), Optional.empty()).coutMoyen(),
                analyse.constate(denree.id()), analyse.alerte(position));
    }
}
