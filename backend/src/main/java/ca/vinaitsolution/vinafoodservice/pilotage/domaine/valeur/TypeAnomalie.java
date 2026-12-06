package ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur;

import java.util.Arrays;
import java.util.Optional;

/**
 * Catalogue des types d'anomalie (EF-63, ADR 0155) : stratégies fermées du logiciel, que le tenant active et règle par un seuil et
 * une fenêtre (ADR 0005). Corrections répétées : une même saisie corrigée au moins N fois en T heures. Écart hors norme : une
 * valeur saisie dont le score robuste (médiane, écart absolu médian) sur les J jours précédents atteint N dixièmes. Saisie
 * incohérente : des portions servies sans présence, ou plus de N portions servies par convive. Modification tardive : une saisie
 * faite plus de N jours après le jour qu'elle concerne.
 */
public enum TypeAnomalie {
    CORRECTIONS_REPETEES(new BornesSeuil(UniteSeuil.CORRECTIONS, 2, 20, 3), new BornesSeuil(UniteSeuil.HEURES, 1, 168, 24)),
    ECART_HORS_NORME(new BornesSeuil(UniteSeuil.DIXIEMES, 20, 100, 35), new BornesSeuil(UniteSeuil.JOURS, 14, 90, 56)),
    SAISIE_INCOHERENTE(new BornesSeuil(UniteSeuil.PORTIONS_PAR_CONVIVE, 1, 20, 4), BornesSeuil.SANS_OBJET),
    MODIFICATION_TARDIVE(new BornesSeuil(UniteSeuil.JOURS, 1, 60, 3), BornesSeuil.SANS_OBJET);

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
