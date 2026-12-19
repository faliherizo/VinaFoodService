package ca.vinaitsolution.vinafoodservice.menu.domaine.valeur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Jours dont le résident peut lire le menu (VF-42, ADR 0170) : de {@value #JOURS} jours avant à {@value #JOURS} jours après
 * aujourd'hui, au fuseau du site. Le jour par défaut est aujourd'hui.
 */
public record FenetreMenuDuJour(LocalDate aujourdhui) {

    public static final int JOURS = 7;
    public static final String HORS_FENETRE = "menu.menu-du-jour.jour-hors-fenetre";

    public FenetreMenuDuJour {
        Objects.requireNonNull(aujourdhui, "aujourdhui");
    }

    /**
     * Le jour demandé, ou aujourd'hui.
     *
     * @throws ValidationEchouee sur {@code jour} hors de la fenêtre
     */
    public LocalDate jour(Optional<LocalDate> demande) {
        LocalDate jour = demande.orElse(aujourdhui);
        if (!contient(jour)) {
            throw ValidationEchouee.surLeChamp("jour", HORS_FENETRE);
        }
        return jour;
    }

    /** La veille, si elle est dans la fenêtre. */
    public Optional<LocalDate> precedent(LocalDate jour) {
        return Optional.of(jour.minusDays(1)).filter(this::contient);
    }

    /** Le lendemain, s'il est dans la fenêtre. */
    public Optional<LocalDate> suivant(LocalDate jour) {
        return Optional.of(jour.plusDays(1)).filter(this::contient);
    }

    private boolean contient(LocalDate jour) {
        return !jour.isBefore(aujourdhui.minusDays(JOURS)) && !jour.isAfter(aujourdhui.plusDays(JOURS));
    }
}
