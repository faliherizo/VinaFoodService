package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.DenreesInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.DenreeInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LigneLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LignePriseVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PositionVue;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.PriseLueVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseIntrouvable;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.EtatPrise;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PermissionInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.math.BigDecimal;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;
import java.util.stream.Collectors;

/**
 * Lignes d'une prise telles que présentées (EF-32) : une ligne comptée montre le théorique et l'écart figés à son compte ; une
 * ligne non comptée, le théorique courant. Le théorique n'est révélé qu'hors du comptage à l'aveugle, pour un compte à confirmer
 * ou une prise terminée (VF-11, CA-8). Les lectures de positions se limitent aux denrées des lignes retenues.
 */
public class LignesDePrise {

    private final ContexteInventaire contexte;
    private final LecturesInventaire lectures;
    private final DenreesInventaire denrees;

    public LignesDePrise(ContexteInventaire contexte, LecturesInventaire lectures, DenreesInventaire denrees) {
        this.contexte = contexte;
        this.lectures = lectures;
        this.denrees = denrees;
    }

    /** @throws PriseIntrouvable hors du tenant ou hors de la portée de lecture */
    public List<LignePriseVue> lignes(LocataireId locataire, PriseId prise, Predicate<DenreeId> retenue) {
        PriseLueVue lue = lectures.prises().prise(locataire, prise)
                .filter(trouvee -> contexte.autorise(new SiteId(trouvee.siteId()), PermissionInventaire.LIRE))
                .orElseThrow(PriseIntrouvable::new);
        Revelation revelation = new Revelation(lectures.parametresCourants(locataire).comptageAveugle(), lue.etat() == EtatPrise.TERMINEE);
        List<LigneLueVue> lignes = lectures.prises().lignes(locataire, prise).stream()
                .filter(ligne -> retenue.test(new DenreeId(ligne.denreeId()))).toList();
        Set<DenreeId> ids = lignes.stream().map(ligne -> new DenreeId(ligne.denreeId())).collect(Collectors.toSet());
        Map<UUID, BigDecimal> courants = lectures.mouvements().positionsDesDenrees(locataire, new SiteId(lue.siteId()), ids).stream()
                .collect(Collectors.toMap(PositionVue::denreeId, PositionVue::quantite));
        Map<DenreeId, DenreeInventaireVue> connues = denrees.denrees(locataire, ids);
        return lignes.stream().filter(ligne -> connues.containsKey(new DenreeId(ligne.denreeId())))
                .map(ligne -> revelation.presenter(ligne, connues.get(new DenreeId(ligne.denreeId())), courants))
                .sorted(Comparator.comparing(LignePriseVue::nom).thenComparing(LignePriseVue::code)).toList();
    }

    /** Ce qui décide de montrer le théorique : comptage à l'aveugle du tenant, prise terminée. */
    private record Revelation(boolean estAveugle, boolean estTerminee) {

        LignePriseVue presenter(LigneLueVue ligne, DenreeInventaireVue denree, Map<UUID, BigDecimal> courants) {
            boolean aConfirmer = ligne.quantite().isPresent() && !ligne.estConfirmee();
            Optional<BigDecimal> theorique = ligne.quantite().isPresent() ? ligne.theorique()
                    : Optional.of(courants.getOrDefault(ligne.denreeId(), BigDecimal.ZERO));
            return PresentationLignes.ligne(denree, new PresentationLignes.Compte(ligne.quantite(), aConfirmer),
                    theorique.filter(revele -> PresentationLignes.estRevele(estAveugle, aConfirmer, estTerminee)));
        }
    }
}
