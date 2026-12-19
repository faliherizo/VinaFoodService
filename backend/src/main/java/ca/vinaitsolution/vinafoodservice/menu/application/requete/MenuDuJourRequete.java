package ca.vinaitsolution.vinafoodservice.menu.application.requete;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;
import java.util.UUID;

/** Menu du jour d'un site (VF-42) : site (le premier de la portée par défaut) et jour (aujourd'hui au fuseau du site par défaut). */
public record MenuDuJourRequete(LocataireId locataire, Optional<UUID> site, Optional<LocalDate> jour) {

    public MenuDuJourRequete {
        Objects.requireNonNull(locataire, "locataire");
        Objects.requireNonNull(site, "site");
        Objects.requireNonNull(jour, "jour");
    }
}
