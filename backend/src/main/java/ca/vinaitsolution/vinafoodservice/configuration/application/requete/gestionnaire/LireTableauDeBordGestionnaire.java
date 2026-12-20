package ca.vinaitsolution.vinafoodservice.configuration.application.requete.gestionnaire;

import ca.vinaitsolution.vinafoodservice.commun.application.port.RolesAttribues;
import ca.vinaitsolution.vinafoodservice.configuration.application.requete.LireTableauDeBordRequete;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.ProfilCompositionVue;
import ca.vinaitsolution.vinafoodservice.configuration.application.vue.TableauDeBordVue;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.politique.PolitiqueChoixProfil;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.TableauDeBordRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;

import java.util.Arrays;
import java.util.Objects;
import java.util.Optional;

/**
 * Composition du tableau de bord pour son administration : par défaut (retenus, disponibles, provenance), profils du tenant dans
 * l'ordre de choix et rôles du tenant (VF-52).
 */
public class LireTableauDeBordGestionnaire {

    private final TableauDeBordRepository tableaux;
    private final ProfilsCompositionRepository profils;
    private final RolesAttribues roles;

    public LireTableauDeBordGestionnaire(TableauDeBordRepository tableaux, ProfilsCompositionRepository profils, RolesAttribues roles) {
        this.tableaux = Objects.requireNonNull(tableaux, "tableaux");
        this.profils = Objects.requireNonNull(profils, "profils");
        this.roles = Objects.requireNonNull(roles, "roles");
    }

    public Optional<TableauDeBordVue> traiter(LireTableauDeBordRequete requete) {
        Optional<TableauDeBord> enregistre = tableaux.charger(requete.locataire());
        TableauDeBord tableau = enregistre.orElseGet(() -> TableauDeBord.parDefaut(requete.locataire()));
        return Optional.of(new TableauDeBordVue(tableau.indicateurs().stream().map(Enum::name).toList(),
                Arrays.stream(IndicateurTableau.values()).map(Enum::name).toList(), enregistre.isEmpty(), new TableauDeBordVue.Profils(
                PolitiqueChoixProfil.ordonner(profils.tous(requete.locataire())).stream()
                        .map(LireTableauDeBordGestionnaire::vue).toList(), roles.roles(requete.locataire()))));
    }

    private static ProfilCompositionVue vue(ProfilComposition profil) {
        return new ProfilCompositionVue(profil.id().valeur(), profil.contenu().nom(), profil.contenu().priorite(),
                profil.contenu().roles().stream().sorted().toList(), profil.contenu().indicateurs().stream().map(Enum::name).toList(),
                profil.revision().version().numero());
    }
}
