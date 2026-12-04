package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.CompteProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.GroupeProvisionne;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.JetonScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomGroupeDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.NomUtilisateurDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionFederationRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.CompteProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.GroupeProvisionneRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.JetonScimRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Collectors;

/** Doublure du provisionnement SCIM (ADR 0111) ; mêmes garanties que les adaptateurs PostgreSQL (suite de contrat). */
public final class ProvisionnementMemoire implements JetonScimRepository, CompteProvisionneRepository, GroupeProvisionneRepository,
        AttributionFederationRepository {

    /** Clé d'une ligne d'un tenant. */
    private record Cle(LocataireId locataire, Object id) {
    }

    private final Map<LocataireId, JetonScim> jetons = new HashMap<>();
    private final Map<Cle, CompteProvisionne> comptes = new HashMap<>();
    private final Map<Cle, GroupeProvisionne> groupes = new HashMap<>();
    private final Map<Cle, Set<RoleId>> federation = new HashMap<>();

    @Override
    public Optional<JetonScim> charger(LocataireId locataire) {
        return Optional.ofNullable(jetons.get(locataire));
    }

    @Override
    public void remplacer(JetonScim jeton) {
        jetons.put(jeton.locataire(), jeton);
    }

    @Override
    public void retirer(LocataireId locataire) {
        jetons.remove(locataire);
    }

    @Override
    public void ajouter(CompteProvisionne compte) {
        if (comptes.values().stream().anyMatch(autre -> autre.locataire().equals(compte.locataire())
                && (memeNom(autre, compte) || autre.identifiantExterne().equals(compte.identifiantExterne())))) {
            throw new NomUtilisateurDejaUtilise();
        }
        comptes.put(new Cle(compte.locataire(), compte.utilisateur()), compte);
    }

    @Override
    public void mettreAJour(CompteProvisionne compte) {
        if (comptes.values().stream().anyMatch(autre -> autre.locataire().equals(compte.locataire())
                && !autre.utilisateur().equals(compte.utilisateur()) && memeNom(autre, compte))) {
            throw new NomUtilisateurDejaUtilise();
        }
        comptes.computeIfPresent(new Cle(compte.locataire(), compte.utilisateur()), (cle, ancien) -> compte);
    }

    private static boolean memeNom(CompteProvisionne un, CompteProvisionne autre) {
        return un.nomUtilisateur().valeur().equalsIgnoreCase(autre.nomUtilisateur().valeur());
    }

    @Override
    public Optional<CompteProvisionne> charger(LocataireId locataire, UtilisateurId utilisateur) {
        return Optional.ofNullable(comptes.get(new Cle(locataire, utilisateur)));
    }

    @Override
    public void retirer(CompteProvisionne compte) {
        comptes.remove(new Cle(compte.locataire(), compte.utilisateur()));
    }

    @Override
    public Set<UtilisateurId> provisionnesParmi(LocataireId locataire, Set<UtilisateurId> utilisateurs) {
        return utilisateurs.stream().filter(utilisateur -> comptes.containsKey(new Cle(locataire, utilisateur)))
                .collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public void ajouter(GroupeProvisionne groupe) {
        verifierNomLibre(groupe);
        groupes.put(new Cle(groupe.locataire(), groupe.id()), copie(groupe));
    }

    @Override
    public void mettreAJour(GroupeProvisionne groupe) {
        verifierNomLibre(groupe);
        groupes.computeIfPresent(new Cle(groupe.locataire(), groupe.id()), (cle, ancien) -> copie(groupe));
    }

    private void verifierNomLibre(GroupeProvisionne groupe) {
        String nom = groupe.description().nom().valeur().toLowerCase(Locale.ROOT);
        if (groupes.values().stream().anyMatch(autre -> autre.locataire().equals(groupe.locataire()) && !autre.id().equals(groupe.id())
                && autre.description().nom().valeur().toLowerCase(Locale.ROOT).equals(nom))) {
            throw new NomGroupeDejaUtilise();
        }
    }

    @Override
    public Optional<GroupeProvisionne> charger(LocataireId locataire, GroupeProvisionneId id) {
        return Optional.ofNullable(groupes.get(new Cle(locataire, id))).map(ProvisionnementMemoire::copie);
    }

    @Override
    public void retirer(GroupeProvisionne groupe) {
        groupes.remove(new Cle(groupe.locataire(), groupe.id()));
    }

    @Override
    public Set<RoleId> rolesDuMembre(LocataireId locataire, UtilisateurId utilisateur) {
        return groupes.values().stream().filter(groupe -> groupe.locataire().equals(locataire) && groupe.membres().contains(utilisateur))
                .flatMap(groupe -> groupe.roles().stream()).collect(Collectors.toUnmodifiableSet());
    }

    @Override
    public void retirerDesGroupes(LocataireId locataire, UtilisateurId utilisateur) {
        groupes.values().stream().filter(groupe -> groupe.locataire().equals(locataire))
                .forEach(groupe -> groupe.retirerMembres(Set.of(utilisateur)));
    }

    @Override
    public Set<RoleId> remplacer(LocataireId locataire, UtilisateurId utilisateur, Set<RoleId> roles) {
        Set<RoleId> retires = new HashSet<>(federation.getOrDefault(new Cle(locataire, utilisateur), Set.of()));
        retires.removeAll(roles);
        federation.put(new Cle(locataire, utilisateur), Set.copyOf(roles));
        return Set.copyOf(retires);
    }

    /** Comptes provisionnés du tenant, pour la doublure des lectures. */
    public List<CompteProvisionne> comptesDu(LocataireId locataire) {
        return comptes.values().stream().filter(compte -> compte.locataire().equals(locataire)).toList();
    }

    /** Groupes provisionnés du tenant, pour la doublure des lectures. */
    public List<GroupeProvisionne> groupesDu(LocataireId locataire) {
        return groupes.values().stream().filter(groupe -> groupe.locataire().equals(locataire)).map(ProvisionnementMemoire::copie)
                .toList();
    }

    /** Rôles donnés par la fédération à cet utilisateur (pour les assertions). */
    public Set<RoleId> rolesFederes(LocataireId locataire, UtilisateurId utilisateur) {
        return federation.getOrDefault(new Cle(locataire, utilisateur), Set.of());
    }

    private static GroupeProvisionne copie(GroupeProvisionne groupe) {
        return new GroupeProvisionne(groupe.id(), groupe.locataire(), groupe.description(),
                new GroupeProvisionne.Composition(groupe.membres(), groupe.roles()));
    }
}
