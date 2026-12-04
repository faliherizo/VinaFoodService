package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionFederationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.AttributionFederationDepot;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Attributions de source {@code federation} (ADR 0111) sur Spring Data JPA (ADR 0009), comme celles de l'annuaire : les attributions
 * manuelles et d'annuaire restent. Un rôle déjà attribué à la main n'est pas doublé ; retiré du groupe, il reste attribué à la main.
 */
@Repository
public class AttributionFederationRepositoryAdaptateur implements AttributionFederationRepository {

    private final AttributionFederationDepot depot;
    private final GenerateurIdentifiant identifiants;
    private final PorteeLocataire portee;

    public AttributionFederationRepositoryAdaptateur(AttributionFederationDepot depot, GenerateurIdentifiant identifiants,
                                                     PorteeLocataire portee) {
        this.depot = depot;
        this.identifiants = identifiants;
        this.portee = portee;
    }

    @Override
    @Transactional
    public Set<RoleId> remplacer(LocataireId locataire, UtilisateurId utilisateur, Set<RoleId> roles) {
        portee.appliquer(locataire);
        Set<UUID> attendus = roles.stream().map(RoleId::valeur).collect(Collectors.toSet());
        Set<UUID> retires = depot.roles(locataire.valeur(), utilisateur.valeur()).stream().filter(role -> !attendus.contains(role))
                .collect(Collectors.toSet());
        retires.forEach(role -> depot.retirer(locataire.valeur(), utilisateur.valeur(), role));
        attendus.forEach(role -> depot.ajouter(locataire.valeur(), identifiants.nouveau(), utilisateur.valeur(), role));
        return retires.stream().map(RoleId::new).collect(Collectors.toUnmodifiableSet());
    }
}
