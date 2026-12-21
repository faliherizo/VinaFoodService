package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.pagination.Page;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.application.critere.CriteresScim;
import ca.vinaitsolution.vinafoodservice.identite.application.port.ProvisionnementLecture;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.GroupeProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.application.vue.UtilisateurProvisionneVue;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.GroupeProvisionneId;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.IdentifiantExterneScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomGroupe;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.NomUtilisateurScim;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.CompteProvisionneDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.GroupeProvisionneDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.enregistrement.LiaisonGroupeEnregistrement;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.jpa.GroupeProvisionneJpa;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

/**
 * Ressources SCIM du tenant (ADR 0111) : comptes provisionnés joints à leur utilisateur, groupes et leurs membres. Filtre d'égalité
 * sans égard à la casse sur {@code userName} et {@code displayName}, exact sur {@code externalId} ; au plus 100 ressources par appel.
 */
@Component
public class ProvisionnementLectureAdaptateur implements ProvisionnementLecture {

    private final CompteProvisionneDepot comptes;
    private final GroupeProvisionneDepot groupes;
    private final PorteeLocataire portee;

    public ProvisionnementLectureAdaptateur(CompteProvisionneDepot comptes, GroupeProvisionneDepot groupes, PorteeLocataire portee) {
        this.comptes = comptes;
        this.groupes = groupes;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<UtilisateurProvisionneVue> utilisateur(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return comptes.vue(locataire.valeur(), utilisateur.valeur());
    }

    @Override
    @Transactional(readOnly = true)
    public Page<UtilisateurProvisionneVue> utilisateurs(LocataireId locataire, CriteresScim criteres) {
        portee.appliquer(locataire);
        Filtre filtre = Filtre.de(criteres, NomUtilisateurScim.CHAMP);
        List<UtilisateurProvisionneVue> elements = comptes.tranche(locataire.valeur(), filtre.nom(), filtre.externe(), criteres);
        long total = comptes.nombre(locataire.valeur(), filtre.nom(), filtre.externe());
        return new Page<>(elements, criteres.debut(), criteres.nombre(), total);
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<GroupeProvisionneVue> groupe(LocataireId locataire, GroupeProvisionneId groupe) {
        portee.appliquer(locataire);
        return groupes.findByLocataireIdAndId(locataire.valeur(), groupe.valeur())
                .map(ligne -> vue(ligne, groupes.membres(locataire.valeur(), groupe.valeur())));
    }

    @Override
    @Transactional(readOnly = true)
    public Page<GroupeProvisionneVue> groupes(LocataireId locataire, CriteresScim criteres) {
        portee.appliquer(locataire);
        Filtre filtre = Filtre.de(criteres, NomGroupe.CHAMP);
        List<GroupeProvisionneJpa> lignes = groupes.tranche(locataire.valeur(), filtre.nom(), filtre.externe(), criteres);
        Map<UUID, List<UUID>> membres = lignes.isEmpty() ? Map.of() : LiaisonGroupeEnregistrement.parGroupe(
                groupes.membresDes(locataire.valeur(), lignes.stream().map(GroupeProvisionneJpa::id).toList()));
        long total = groupes.nombre(locataire.valeur(), filtre.nom(), filtre.externe());
        return new Page<>(lignes.stream().map(ligne -> vue(ligne, membres.getOrDefault(ligne.id(), List.of()))).toList(), criteres.debut(),
                criteres.nombre(), total);
    }

    private static GroupeProvisionneVue vue(GroupeProvisionneJpa ligne, List<UUID> membres) {
        return new GroupeProvisionneVue(ligne.id(), ligne.nom(), Optional.ofNullable(ligne.identifiantExterne()), membres);
    }

    /** Valeurs du filtre d'égalité : nom (attribut propre à la ressource) ou identifiant externe ; nulles sans filtre. */
    private record Filtre(String nom, String externe) {

        static Filtre de(CriteresScim criteres, String attributNom) {
            String nom = criteres.filtre().filter(egalite -> egalite.attribut().equals(attributNom))
                    .map(CriteresScim.Egalite::valeur).orElse(null);
            String externe = criteres.filtre().filter(egalite -> egalite.attribut().equals(IdentifiantExterneScim.CHAMP))
                    .map(CriteresScim.Egalite::valeur).orElse(null);
            return new Filtre(nom, externe);
        }
    }
}
