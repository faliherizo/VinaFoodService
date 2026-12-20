package ca.vinaitsolution.vinafoodservice.configuration.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesAttribues;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.CompositionRetenueVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.politique.PolitiqueChoixProfil;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;

import java.util.Objects;
import java.util.Optional;

/**
 * Composition du tableau de bord d'une personne (VF-52, ADR 0180) : celle du profil de ses rôles (règle de
 * {@link PolitiqueChoixProfil}), sinon la composition par défaut du tenant, sinon celle du code.
 */
public record CompositionDuProfil(ProfilsCompositionRepository profils, TableauDeBordRepository tableaux, RolesAttribues roles) {

    public CompositionDuProfil {
        Objects.requireNonNull(profils, "profils");
        Objects.requireNonNull(tableaux, "tableaux");
        Objects.requireNonNull(roles, "roles");
    }

    public CompositionRetenueVue de(LocataireId locataire, Acteur acteur) {
        Optional<ProfilComposition> profil = PolitiqueChoixProfil.choisir(profils.tous(locataire), roles.rolesDe(locataire, acteur));
        return profil.map(retenu -> new CompositionRetenueVue(Optional.of(retenu.contenu().nom()), retenu.contenu().indicateurs()))
                .orElseGet(() -> new CompositionRetenueVue(Optional.empty(), tableaux.charger(locataire)
                        .orElseGet(() -> TableauDeBord.parDefaut(locataire)).indicateurs()));
    }
}
