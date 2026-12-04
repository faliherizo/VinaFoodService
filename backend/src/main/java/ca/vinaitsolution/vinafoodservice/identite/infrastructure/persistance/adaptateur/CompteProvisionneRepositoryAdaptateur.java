package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomUtilisateurDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.CompteProvisionneDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.CompteProvisionneJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Comptes provisionnés par SCIM sur Spring Data JPA (ADR 0009, ADR 0111) ; unicités du nom d'utilisateur (sans égard à la casse) et
 * de l'identifiant externe, traduites ici même par {@code flush}.
 */
@Repository
public class CompteProvisionneRepositoryAdaptateur implements CompteProvisionneRepository {

    private final CompteProvisionneDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public CompteProvisionneRepositoryAdaptateur(CompteProvisionneDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(CompteProvisionne compte) {
        portee.appliquer(compte.locataire());
        ecrire(() -> entites.persist(new CompteProvisionneJpa(compte.locataire().valeur(), compte.utilisateur().valeur(),
                compte.nomUtilisateur().valeur(), compte.identifiantExterne().valeur())));
    }

    @Override
    @Transactional
    public void mettreAJour(CompteProvisionne compte) {
        portee.appliquer(compte.locataire());
        ecrire(() -> depot.findByLocataireIdAndUtilisateurId(compte.locataire().valeur(), compte.utilisateur().valeur())
                .ifPresent(ligne -> ligne.renommer(compte.nomUtilisateur().valeur())));
    }

    private void ecrire(Runnable ecriture) {
        try {
            ecriture.run();
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, NomUtilisateurDejaUtilise::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<CompteProvisionne> charger(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndUtilisateurId(locataire.valeur(), utilisateur.valeur())
                .map(ligne -> new CompteProvisionne(utilisateur, locataire, new NomUtilisateurScim(ligne.nomUtilisateur()),
                        new IdentifiantExterneScim(ligne.identifiantExterne())));
    }

    @Override
    @Transactional
    public void retirer(CompteProvisionne compte) {
        portee.appliquer(compte.locataire());
        depot.retirer(compte.locataire().valeur(), compte.utilisateur().valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Set<UtilisateurId> provisionnesParmi(LocataireId locataire, Set<UtilisateurId> utilisateurs) {
        if (utilisateurs.isEmpty()) {
            return Set.of();
        }
        portee.appliquer(locataire);
        return depot.provisionnesParmi(locataire.valeur(), utilisateurs.stream().map(UtilisateurId::valeur).toList()).stream()
                .map(UtilisateurId::new).collect(Collectors.toUnmodifiableSet());
    }
}
