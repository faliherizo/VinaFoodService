package ca.vinaitsolution.vinafoodservice.identite.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;

import java.util.List;
import java.util.UUID;

/** Création d'un groupe par le répertoire (SCIM {@code POST /Groups}, ENF-09) ; {@code identifiantExterne} nul : aucun. */
public record ProvisionnerGroupeCommande(LocataireId locataire, String nom, String identifiantExterne, List<UUID> membres,
                                         Acteur auteur) {

    public ProvisionnerGroupeCommande {
        membres = List.copyOf(membres);
    }
}
