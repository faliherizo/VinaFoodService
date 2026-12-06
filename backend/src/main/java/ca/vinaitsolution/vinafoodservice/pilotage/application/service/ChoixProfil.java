package ca.vinaitsolution.vinafoodservice.pilotage.application.service;

import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ProfilTableau;

import java.time.LocalDate;
import java.util.List;

/** Profil affiché, profils offerts par la portée et jour de la lecture (ADR 0141). */
public record ChoixProfil(ProfilTableau profil, List<ProfilTableau> offerts, LocalDate aujourdhui) {

    public ChoixProfil {
        offerts = List.copyOf(offerts);
    }
}
