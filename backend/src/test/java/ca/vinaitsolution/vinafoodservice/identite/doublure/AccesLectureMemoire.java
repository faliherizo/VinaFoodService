package ca.vinaitsolution.vinafoodservice.identite.doublure;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Pagination;
import ca.vinaitsolution.vinafoodservice.commun.application.vue.PermissionsEffectivesVue;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.identite.application.port.AccesLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.AttributionVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.RoleVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.UtilisateurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;

import java.util.List;
import java.util.Optional;

/** Lecture des accès projetée depuis la doublure des utilisateurs : seule la fiche d'un utilisateur est servie. */
public final class AccesLectureMemoire implements AccesLecture {

    private final UtilisateurRepository utilisateurs;

    public AccesLectureMemoire(UtilisateurRepository utilisateurs) {
        this.utilisateurs = utilisateurs;
    }

    @Override
    public List<RoleVue> roles(LocataireId locataire) {
        return List.of();
    }

    @Override
    public Page<UtilisateurVue> utilisateurs(LocataireId locataire, Pagination pagination) {
        return new Page<>(List.of(), 1, 1, 0);
    }

    @Override
    public Optional<UtilisateurVue> utilisateur(LocataireId locataire, UtilisateurId id) {
        return utilisateurs.charger(locataire, id).map(utilisateur -> new UtilisateurVue(utilisateur.id().valeur(),
                utilisateur.identite().sujet().valeur(), utilisateur.identite().nom().valeur(), utilisateur.estActif()));
    }

    @Override
    public List<AttributionVue> attributions(LocataireId locataire, UtilisateurId utilisateur) {
        return List.of();
    }

    @Override
    public Optional<PermissionsEffectivesVue> permissionsDe(LocataireId locataire, String sujet) {
        return Optional.empty();
    }
}
