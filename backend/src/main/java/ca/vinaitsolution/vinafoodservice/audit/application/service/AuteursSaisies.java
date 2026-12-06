package ca.vinaitsolution.vinafoodservice.audit.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.AnnuaireAuteurs;
import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesActeurs;

import java.util.Objects;

/** Ce que le journal des saisies sait des auteurs : leur nom affiché, ou les rôles qu'ils portent (EF-62). */
public record AuteursSaisies(AnnuaireAuteurs annuaire, RolesActeurs roles) {

    public AuteursSaisies {
        Objects.requireNonNull(annuaire, "annuaire");
        Objects.requireNonNull(roles, "roles");
    }
}
