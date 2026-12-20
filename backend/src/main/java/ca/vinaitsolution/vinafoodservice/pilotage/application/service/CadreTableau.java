package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.IndicateurPilotage;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/** Cadre d'un tableau de bord (VF-52) : profil affiché, nom du profil du tenant qui donne la composition, indicateurs retenus. */
public record CadreTableau(ChoixProfil choix, Optional<String> composition, List<IndicateurPilotage> retenus) {

    public CadreTableau {
        Objects.requireNonNull(choix, "choix");
        Objects.requireNonNull(composition, "composition");
        retenus = List.copyOf(retenus);
    }
}
