package ca.vinaitsolution.vinafoodservice.identite.application.service;

import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;

import java.util.Objects;

/** Utilisateurs et comptes provisionnés, regroupés pour le câblage des cas d'utilisation SCIM. */
public record DepotsProvisionnement(UtilisateurRepository utilisateurs, CompteProvisionneRepository comptes) {

    public DepotsProvisionnement {
        Objects.requireNonNull(utilisateurs, "utilisateurs");
        Objects.requireNonNull(comptes, "comptes");
    }
}
