package ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Période d'une affectation : du premier jour inclus au jour de fin exclu. Sans fin fixée, l'affectation est ouverte : sa fin
 * peut encore être fixée, une seule fois.
 */
public record PeriodeAffectation(LocalDate debut, Optional<LocalDate> fin) {

    static final String INVALIDE = "organisation.affectation.periode-invalide";

    public PeriodeAffectation {
        Objects.requireNonNull(debut, "debut");
        Objects.requireNonNull(fin, "fin");
        if (fin.filter(jour -> !jour.isAfter(debut)).isPresent()) {
            throw ValidationEchouee.surLeChamp("fin", INVALIDE);
        }
    }

    public boolean estOuverte() {
        return fin.isEmpty();
    }

    /** À venir avant le premier jour, terminée dès le jour de fin (exclu), en cours entre les deux. */
    public EtatAffectation etatLe(LocalDate jour) {
        if (jour.isBefore(debut)) {
            return EtatAffectation.A_VENIR;
        }
        return avantFin(jour) ? EtatAffectation.EN_COURS : EtatAffectation.TERMINEE;
    }

    /** Vrai si un jour au moins appartient aux deux périodes (fins exclues). */
    public boolean chevauche(PeriodeAffectation autre) {
        return avantFin(autre.debut) && autre.avantFin(debut);
    }

    private boolean avantFin(LocalDate jour) {
        return fin.map(jour::isBefore).orElse(true);
    }
}
