package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Catalogue des types d'alerte métier (EF-47, ADR 0149) : stratégies fermées du logiciel, que le tenant active et règle par un
 * seuil (ADR 0005). Utiliser en priorité : lots dont la péremption tombe dans les N jours. Date limite : lots périmés et produits
 * congelés dont la date limite est passée ou tombe dans les N jours. Surplus : surplus de production utilisables d'au moins N
 * portions. Inventaire critique : stock théorique sous le niveau critique d'une denrée, ou à moins de N % au-dessus. Écart : écart
 * d'au moins N % entre le compte et le théorique, ou part des pertes d'au moins N % des portions de la semaine. Anomalie (VF-31,
 * EF-63) : anomalie de saisie à examiner, détectée sur les N derniers jours. Budget (VF-41, EF-51 → EF-47) : réalisé du site d'au
 * moins N % au-delà de son budget au jour, ou budget annuel déjà dépassé (ADR 0169).
 */
public enum TypeAlerte {
    UTILISER_EN_PRIORITE(new BornesSeuil(UniteSeuil.JOURS, 1, 90, 3)),
    DATE_LIMITE(new BornesSeuil(UniteSeuil.JOURS, 0, 30, 1)),
    SURPLUS(new BornesSeuil(UniteSeuil.PORTIONS, 1, 10_000, 1)),
    INVENTAIRE_CRITIQUE(new BornesSeuil(UniteSeuil.POURCENTAGE, 0, 100, 20)),
    ECART(new BornesSeuil(UniteSeuil.POURCENTAGE, 1, 100, 10)),
    ANOMALIE(new BornesSeuil(UniteSeuil.JOURS, 1, 30, 7)),
    BUDGET(new BornesSeuil(UniteSeuil.POURCENTAGE, 1, 100, 5));

    private final BornesSeuil bornes;

    TypeAlerte(BornesSeuil bornes) {
        this.bornes = bornes;
    }

    public BornesSeuil bornes() {
        return bornes;
    }

    /** Réglage d'un tenant qui n'a rien enregistré : actif, au seuil par défaut. */
    public ReglageAlerte reglageParDefaut() {
        return new ReglageAlerte(this, true, bornes.parDefaut());
    }

    public static Optional<TypeAlerte> parNom(String nom) {
        return Arrays.stream(values()).filter(type -> type.name().equals(nom)).findFirst();
    }
}
