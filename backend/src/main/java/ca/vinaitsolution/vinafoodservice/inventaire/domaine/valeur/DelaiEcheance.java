package ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Optional;

/**
 * Délai d'échéance du tenant, en jours (1 à 90 ; 3 par défaut) : un lot ou un produit congelé dont la date limite tombe au plus tard
 * aujourd'hui plus ce délai approche de son échéance (EF-34, EF-44 ; paramètre du tenant, ADR 0005).
 */
public record DelaiEcheance(int jours) {

    public static final DelaiEcheance PAR_DEFAUT = new DelaiEcheance(3);
    public static final String DELAI_INVALIDE = "inventaire.delai-echeance.invalide";
    static final int MAXIMUM = 90;

    /** @throws ValidationEchouee sur {@code delaiEcheanceJours} hors de 1 à 90 */
    public DelaiEcheance {
        if (jours < 1 || jours > MAXIMUM) {
            throw ValidationEchouee.surLeChamp("delaiEcheanceJours", DELAI_INVALIDE);
        }
    }

    /** Dernier jour d'une date limite qui approche de son échéance. */
    public LocalDate horizon(LocalDate aujourdhui) {
        return aujourdhui.plusDays(jours);
    }

    /** Dépassée avant aujourd'hui, proche jusqu'à l'horizon, sinon aucune ; aucune sans date. */
    public Optional<Echeance> echeance(Optional<LocalDate> limite, LocalDate aujourdhui) {
        return limite.filter(date -> !date.isAfter(horizon(aujourdhui)))
                .map(date -> date.isBefore(aujourdhui) ? Echeance.DEPASSEE : Echeance.PROCHE);
    }
}
