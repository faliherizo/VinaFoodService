package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AdresseReseau;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.MotDePasse;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

import java.util.Objects;
import java.util.Optional;

/**
 * Connexion par l'annuaire de l'organisme (DV-4.3, EF-30, ADR 0045) : organisation, identifiant et mot de passe d'Active Directory,
 * adresse source. Jamais journalisée (porte un secret).
 */
public record OuvrirSessionAnnuaireCommande(CodeOrganisation organisation, SujetUtilisateur identifiant, MotDePasse motDePasse,
                                            Optional<AdresseReseau> origine) {

    public OuvrirSessionAnnuaireCommande {
        Objects.requireNonNull(organisation, "organisation");
        Objects.requireNonNull(identifiant, "identifiant");
        Objects.requireNonNull(motDePasse, "motDePasse");
        Objects.requireNonNull(origine, "origine");
    }
}
