package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.EnumSet;
import java.util.Set;

/**
 * Rapports de coûts (EF-13 à EF-16) : coût des portions servies (coût de revient à la date de référence de la période, ADR 0128),
 * valeur des pertes (figée à l'écriture, ADR 0125), achats reçus (réceptions attestées au prix de la réception), valeur de
 * l'inventaire théorique en fin de période (coût moyen pondéré, ADR 0124) et coût des denrées consommées par convive (ADR 0179).
 * Seul le coût servi s'attribue aux prix, aux ingrédients et aux recettes. Chaque rapport n'admet que les axes qui ont un sens pour
 * ses faits : un achat n'a pas de repas, une valeur d'inventaire n'est connue que par site ; seule une perte a une cause et une
 * catégorie (VF-98).
 */
public enum TypeRapport {
    SERVI(Lecture.PRODUCTION, Mesure.PORTIONS, EnumSet.of(AxeConsolidation.RECETTE, AxeConsolidation.MENU)),
    PERTES(Lecture.PRODUCTION, Mesure.PORTIONS, EnumSet.of(AxeConsolidation.RECETTE, AxeConsolidation.MENU, AxeConsolidation.CAUSE,
            AxeConsolidation.CATEGORIE)),
    ACHATS(Lecture.COMPTABLE, Mesure.AUCUNE, EnumSet.of(AxeConsolidation.RECETTE, AxeConsolidation.FOURNISSEUR,
            AxeConsolidation.FAMILLE)),
    VALEUR_INVENTAIRE(Lecture.COMPTABLE, Mesure.AUCUNE, EnumSet.noneOf(AxeConsolidation.class)),
    COUT_CONVIVE(Lecture.COMPTABLE, Mesure.PRESENCES, EnumSet.noneOf(AxeConsolidation.class));

    /** Source des faits : la production du module, ou une lecture comptable d'un autre module (achats, inventaire). */
    private enum Lecture { PRODUCTION, COMPTABLE }

    /** Quantité qui divise le montant : portions, présences, ou aucune (un montant seul). */
    private enum Mesure { PORTIONS, PRESENCES, AUCUNE }

    private static final Set<AxeConsolidation> AXES_COMMUNS = EnumSet.of(AxeConsolidation.SITE, AxeConsolidation.PRESTATAIRE,
            AxeConsolidation.ORGANISATION);

    private final Lecture lecture;
    private final Mesure mesure;
    private final Set<AxeConsolidation> axesPropres;

    TypeRapport(Lecture lecture, Mesure mesure, Set<AxeConsolidation> axesPropres) {
        this.lecture = lecture;
        this.mesure = mesure;
        this.axesPropres = axesPropres;
    }

    public boolean estAttribuable() {
        return this == SERVI;
    }

    /** Les faits viennent-ils de la production (portions servies, pertes) ? Sinon d'une lecture comptable. */
    public boolean litLaProduction() {
        return lecture == Lecture.PRODUCTION;
    }

    /** Le montant se rapporte-t-il à une quantité (portions, présences) qui donne un coût unitaire ? */
    public boolean mesureUneQuantite() {
        return mesure != Mesure.AUCUNE;
    }

    /** La quantité est-elle un nombre de présences (coût par convive) ? */
    public boolean mesureDesPresences() {
        return mesure == Mesure.PRESENCES;
    }

    /** Le rapport se consolide-t-il sur cet axe ? Site, prestataire et organisation valent pour tous. */
    public boolean admet(AxeConsolidation axe) {
        return AXES_COMMUNS.contains(axe) || axesPropres.contains(axe);
    }

    /** Axes admis, dans l'ordre de l'énumération. */
    public Set<AxeConsolidation> axes() {
        Set<AxeConsolidation> axes = EnumSet.copyOf(AXES_COMMUNS);
        axes.addAll(axesPropres);
        return axes;
    }
}
