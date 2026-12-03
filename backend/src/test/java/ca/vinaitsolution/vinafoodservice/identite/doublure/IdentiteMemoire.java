package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Attribution;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Role;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.Utilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.AttributionDejaExistante;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.CodeRoleDejaUtilise;
import ca.vinaitsolution.vinafoodservice.identite.domaine.exception.SujetDejaInscrit;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.AttributionRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.RoleRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.AttributionId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.RoleId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.SujetUtilisateur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/** Doublure des trois ports d'écriture des accès ; mêmes garanties que les adaptateurs Spring Data (suite de contrat). */
public final class IdentiteMemoire implements RoleRepository, UtilisateurRepository, AttributionRepository {

    private final Map<List<Object>, Role> roles = new HashMap<>();
    private final Map<List<Object>, Utilisateur> utilisateurs = new HashMap<>();
    private final Map<List<Object>, Attribution> attributions = new HashMap<>();

    @Override
    public void ajouter(Role role) {
        if (roles.values().stream().anyMatch(existant -> existant.locataire().equals(role.locataire())
                && existant.definition().code().equals(role.definition().code()))) {
            throw new CodeRoleDejaUtilise();
        }
        roles.put(List.of(role.locataire(), role.id()), role);
    }

    @Override
    public Optional<Role> charger(LocataireId locataire, RoleId id) {
        return Optional.ofNullable(roles.get(List.of(locataire, id)));
    }

    @Override
    public void ajouter(Utilisateur utilisateur) {
        if (utilisateurs.values().stream().anyMatch(existant -> existant.locataire().equals(utilisateur.locataire())
                && existant.identite().sujet().equals(utilisateur.identite().sujet()))) {
            throw new SujetDejaInscrit();
        }
        utilisateurs.put(List.of(utilisateur.locataire(), utilisateur.id()), copie(utilisateur));
    }

    @Override
    public void mettreAJour(Utilisateur utilisateur) {
        utilisateurs.replace(List.of(utilisateur.locataire(), utilisateur.id()), copie(utilisateur));
    }

    @Override
    public long compterActifs(LocataireId locataire) {
        return utilisateurs.values().stream().filter(utilisateur -> utilisateur.locataire().equals(locataire))
                .filter(Utilisateur::estActif).count();
    }

    @Override
    public Optional<Utilisateur> charger(LocataireId locataire, UtilisateurId id) {
        return Optional.ofNullable(utilisateurs.get(List.of(locataire, id))).map(IdentiteMemoire::copie);
    }

    @Override
    public Optional<Utilisateur> parSujet(LocataireId locataire, SujetUtilisateur sujet) {
        return utilisateurs.values().stream().filter(utilisateur -> utilisateur.locataire().equals(locataire)
                && utilisateur.identite().sujet().equals(sujet)).findFirst().map(IdentiteMemoire::copie);
    }

    @Override
    public void ajouter(Attribution attribution) {
        if (attributions.values().stream().anyMatch(existante -> existante.locataire().equals(attribution.locataire())
                && existante.cible().equals(attribution.cible()) && existante.portee().equals(attribution.portee()))) {
            throw new AttributionDejaExistante();
        }
        attributions.put(List.of(attribution.locataire(), attribution.id()), attribution);
    }

    @Override
    public void retirer(Attribution attribution) {
        attributions.remove(List.of(attribution.locataire(), attribution.id()));
    }

    @Override
    public Optional<Attribution> charger(LocataireId locataire, AttributionId id) {
        return Optional.ofNullable(attributions.get(List.of(locataire, id)));
    }

    private static Utilisateur copie(Utilisateur utilisateur) {
        return new Utilisateur(utilisateur.id(), utilisateur.locataire(), utilisateur.identite(), utilisateur.estActif());
    }
}
