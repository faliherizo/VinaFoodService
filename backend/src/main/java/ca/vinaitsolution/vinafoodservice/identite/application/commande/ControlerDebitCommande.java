package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.CodeOrganisation;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;

import java.util.Objects;
import java.util.Optional;

/** Une demande anonyme de la connexion locale : origine réseau, organisation visée et, si elle vise un compte, son identifiant. */
public record ControlerDebitCommande(String origine, CodeOrganisation organisation, Optional<SujetUtilisateur> identifiant) {

    public ControlerDebitCommande {
        Objects.requireNonNull(origine, "origine");
        Objects.requireNonNull(organisation, "organisation");
        Objects.requireNonNull(identifiant, "identifiant");
    }
}
