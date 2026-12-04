package ca.vinaitsolution.vinafoodservice.identite.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionFederationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.Collection;
import java.util.List;
import java.util.Objects;

/**
 * Recalcule les attributions {@code federation} de chaque personne visée : l'union des rôles des groupes dont elle est membre
 * (ENF-09, ADR 0111). Appelé par chaque changement de membres, de rôles liés ou de groupe ; effet dès la requête suivante.
 */
public class RecalculRolesProvisionnes {

    private final GroupeProvisionneRepository groupes;
    private final AttributionFederationRepository attributions;

    public RecalculRolesProvisionnes(GroupeProvisionneRepository groupes, AttributionFederationRepository attributions) {
        this.groupes = Objects.requireNonNull(groupes, "groupes");
        this.attributions = Objects.requireNonNull(attributions, "attributions");
    }

    public void recalculer(LocataireId locataire, Collection<UtilisateurId> membres) {
        membres.forEach(membre -> attributions.remplacer(locataire, membre, groupes.rolesDuMembre(locataire, membre)));
    }

    /** La personne quitte tous ses groupes et perd leurs rôles. */
    public void retirer(LocataireId locataire, UtilisateurId membre) {
        groupes.retirerDesGroupes(locataire, membre);
        recalculer(locataire, List.of(membre));
    }
}
