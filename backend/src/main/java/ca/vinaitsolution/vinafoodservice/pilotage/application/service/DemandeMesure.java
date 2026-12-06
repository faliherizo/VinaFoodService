package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ProfilTableau;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Set;
import java.util.UUID;

/** Ce qu'un indicateur mesure : les sites qu'il compte (lisibles et dans le périmètre), le profil (ses périodes) et le jour. */
public record DemandeMesure(LocataireId locataire, Set<UUID> sites, ProfilTableau profil, LocalDate aujourdhui) {

    public DemandeMesure {
        Objects.requireNonNull(locataire, "locataire");
        sites = Set.copyOf(sites);
        Objects.requireNonNull(profil, "profil");
        Objects.requireNonNull(aujourdhui, "aujourdhui");
    }
}
