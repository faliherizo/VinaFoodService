package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomGroupeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.GroupeProvisionneDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.GroupeProvisionneJpa;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiFunction;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Groupes provisionnés sur Spring Data JPA (ADR 0009, ADR 0111) : description par l'entité, membres et rôles liés par écart avec la
 * base. Un ajout d'un membre à un groupe de 10 000 n'écrit qu'une ligne.
 */
@Repository
public class GroupeProvisionneRepositoryAdaptateur implements GroupeProvisionneRepository {

    private final GroupeProvisionneDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public GroupeProvisionneRepositoryAdaptateur(GroupeProvisionneDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(GroupeProvisionne groupe) {
        portee.appliquer(groupe.locataire());
        ecrire(() -> entites.persist(new GroupeProvisionneJpa(groupe.locataire().valeur(), groupe.id().valeur(),
                groupe.description().nom().valeur(), externe(groupe))));
        ecrireComposition(groupe);
    }

    @Override
    @Transactional
    public void mettreAJour(GroupeProvisionne groupe) {
        portee.appliquer(groupe.locataire());
        ecrire(() -> depot.findByLocataireIdAndId(groupe.locataire().valeur(), groupe.id().valeur())
                .ifPresent(ligne -> ligne.decrire(groupe.description().nom().valeur(), externe(groupe))));
        ecrireComposition(groupe);
    }

    private void ecrire(Runnable ecriture) {
        try {
            ecriture.run();
            entites.flush();
        } catch (RuntimeException erreur) {
            throw ViolationUnicite.traduire(erreur, NomGroupeDejaUtilise::new);
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GroupeProvisionne> charger(LocataireId locataire, GroupeProvisionneId id) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndId(locataire.valeur(), id.valeur()).map(ligne -> new GroupeProvisionne(id, locataire,
                new GroupeProvisionne.Description(new NomGroupe(ligne.nom()),
                        Optional.ofNullable(ligne.identifiantExterne()).map(IdentifiantExterneScim::new)),
                new GroupeProvisionne.Composition(
                        convertir(depot.membres(locataire.valeur(), id.valeur()), UtilisateurId::new),
                        convertir(depot.roles(locataire.valeur(), id.valeur()), RoleId::new))));
    }

    @Override
    @Transactional
    public void retirer(GroupeProvisionne groupe) {
        portee.appliquer(groupe.locataire());
        depot.retirer(groupe.locataire().valeur(), groupe.id().valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Set<RoleId> rolesDuMembre(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return Set.copyOf(convertir(depot.rolesDuMembre(locataire.valeur(), utilisateur.valeur()), RoleId::new));
    }

    @Override
    @Transactional
    public void retirerDesGroupes(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        depot.retirerDesGroupes(locataire.valeur(), utilisateur.valeur());
    }

    /** Table de liaison d'un groupe : lecture des cibles présentes, ajout et retrait d'une cible. */
    private record Lien(BiFunction<UUID, UUID, List<UUID>> lire, Ecriture ajouter, Ecriture retirer) {
    }

    @FunctionalInterface
    private interface Ecriture {
        int appliquer(UUID locataire, UUID groupe, UUID cible);
    }

    private void ecrireComposition(GroupeProvisionne groupe) {
        ecrireEcart(groupe, new Lien(depot::membres, depot::ajouterMembre, depot::retirerMembre),
                groupe.membres().stream().map(UtilisateurId::valeur).collect(Collectors.toSet()));
        ecrireEcart(groupe, new Lien(depot::roles, depot::lierRole, depot::delierRole),
                groupe.roles().stream().map(RoleId::valeur).collect(Collectors.toSet()));
    }

    private static void ecrireEcart(GroupeProvisionne groupe, Lien lien, Set<UUID> attendus) {
        UUID locataire = groupe.locataire().valeur();
        UUID id = groupe.id().valeur();
        Set<UUID> presents = new HashSet<>(lien.lire().apply(locataire, id));
        presents.stream().filter(present -> !attendus.contains(present)).forEach(retire -> lien.retirer().appliquer(locataire, id, retire));
        attendus.stream().filter(attendu -> !presents.contains(attendu)).forEach(ajoute -> lien.ajouter().appliquer(locataire, id, ajoute));
    }

    private static <T> Set<T> convertir(List<UUID> valeurs, Function<UUID, T> conversion) {
        return valeurs.stream().map(conversion).collect(Collectors.toSet());
    }

    private static String externe(GroupeProvisionne groupe) {
        return groupe.description().identifiantExterne().map(IdentifiantExterneScim::valeur).orElse(null);
    }
}
