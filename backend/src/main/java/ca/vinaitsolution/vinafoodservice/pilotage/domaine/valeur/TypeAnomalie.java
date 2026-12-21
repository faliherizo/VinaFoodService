package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Catalogue des types d'anomalie (EF-63, ADR 0155) : stratégies fermées du logiciel, que le tenant active et règle par un seuil et
 * une fenêtre (ADR 0005). Corrections répétées : une même saisie corrigée au moins N fois en T heures. Écart hors norme : une
 * valeur saisie dont le score robuste (médiane, écart absolu médian) sur les J jours précédents atteint N dixièmes. Saisie
 * incohérente : des portions servies sans présence, ou plus de N portions servies par convive. Modification tardive : une saisie
 * faite plus de N jours après le jour qu'elle concerne.
 *
 * <p>VF-39 (ADR 0167) : servi supérieur au produit — portions servies, mises en surplus et perdues d'un mets au-delà de ses portions
 * produites, à N % près ; perte supérieure au stock — une perte d'inventaire qui dépasse, à N % près, le stock de la denrée juste
 * avant elle ; réception supérieure à la commande — une quantité livrée sans substitution au-delà de la quantité commandée, à N % près ;
 * prix reçu hors de l'intervalle — un prix livré qui s'écarte de plus de N % du prix convenu de la commande ; modification après
 * clôture — une saisie faite après la clôture de la période (le mois du jour concerné), close N jours après sa fin.
 *
 * <p>VF-60 (ADR 0187) : prix facturé hors du prix convenu — une ligne de facture rapprochée dont le prix unitaire s'écarte, en hausse
 * ou en baisse, du prix convenu au contrat en vigueur le jour de la livraison de plus de N % (ou de la tolérance du contrat, si elle
 * est plus large) <em>et</em> dont l'écart sur la ligne dépasse M unités de la devise de tenue. Le second réglage de ce type n'est pas
 * une fenêtre mais cette tolérance en montant (unité {@link UniteSeuil#MONTANT}).
 */
public enum TypeAnomalie {
    CORRECTIONS_REPETEES(new BornesSeuil(UniteSeuil.CORRECTIONS, 2, 20, 3), new BornesSeuil(UniteSeuil.HEURES, 1, 168, 24)),
    ECART_HORS_NORME(new BornesSeuil(UniteSeuil.DIXIEMES, 20, 100, 35), new BornesSeuil(UniteSeuil.JOURS, 14, 90, 56)),
    SAISIE_INCOHERENTE(new BornesSeuil(UniteSeuil.PORTIONS_PAR_CONVIVE, 1, 20, 4), BornesSeuil.SANS_OBJET),
    MODIFICATION_TARDIVE(new BornesSeuil(UniteSeuil.JOURS, 1, 60, 3), BornesSeuil.SANS_OBJET),
    SERVI_SUPERIEUR_PRODUIT(new BornesSeuil(UniteSeuil.POURCENTAGE, 0, 50, 0), BornesSeuil.SANS_OBJET),
    PERTE_SUPERIEURE_STOCK(new BornesSeuil(UniteSeuil.POURCENTAGE, 0, 50, 0), BornesSeuil.SANS_OBJET),
    RECEPTION_SUPERIEURE_COMMANDE(new BornesSeuil(UniteSeuil.POURCENTAGE, 0, 100, 5), BornesSeuil.SANS_OBJET),
    PRIX_RECU_HORS_INTERVALLE(new BornesSeuil(UniteSeuil.POURCENTAGE, 1, 100, 10), BornesSeuil.SANS_OBJET),
    PRIX_FACTURE_HORS_CONVENU(new BornesSeuil(UniteSeuil.POURCENTAGE, 0, 100, 2), new BornesSeuil(UniteSeuil.MONTANT, 0, 10_000, 0)),
    MODIFICATION_APRES_CLOTURE(new BornesSeuil(UniteSeuil.JOURS, 0, 60, 5), BornesSeuil.SANS_OBJET);

    private final BornesSeuil seuil;
    private final BornesSeuil fenetre;

    TypeAnomalie(BornesSeuil seuil, BornesSeuil fenetre) {
        this.seuil = seuil;
        this.fenetre = fenetre;
    }

    public BornesSeuil seuil() {
        return seuil;
    }

    public BornesSeuil fenetre() {
        return fenetre;
    }

    /** Réglage d'un tenant qui n'a rien enregistré : actif, au seuil et à la fenêtre par défaut. */
    public ReglageAnomalie reglageParDefaut() {
        return new ReglageAnomalie(this, true, seuil.parDefaut(), fenetre.parDefaut());
    }

    public static Optional<TypeAnomalie> parNom(String nom) {
        return Arrays.stream(values()).filter(type -> type.name().equals(nom)).findFirst();
    }
}
