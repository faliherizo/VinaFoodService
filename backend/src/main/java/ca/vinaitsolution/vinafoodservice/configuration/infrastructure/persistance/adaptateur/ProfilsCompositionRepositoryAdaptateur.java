package ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.ProfilComposition;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.entite.TableauDeBord;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionEnConflit;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.exception.ProfilCompositionIntrouvable;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.port.ProfilsCompositionRepository;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ContenuProfil;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.IndicateurTableau;
import ca.vinaitsolution.vinafoodservice.configuration.domaine.valeur.ProfilCompositionId;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.depot.ProfilTableauDepot;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.depot.RoleProfilTableauDepot;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa.ProfilTableauJpa;
import ca.vinaitsolution.vinafoodservice.configuration.infrastructure.persistance.jpa.RoleProfilTableauJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.PersistenceException;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Component;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;
import tools.jackson.core.type.TypeReference;
import tools.jackson.databind.json.JsonMapper;

import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Profils du tableau de bord sur Spring Data JPA (VF-52, ADR 0009) : le profil et ses rôles s'écrivent ensemble ; la version
 * enregistrée est relue sous verrou avant un remplacement (ADR 0040) ; un nom ou un rôle pris entre la vérification et l'écriture
 * répond 409, pas 500. Un indicateur retiré du code est ignoré à la lecture ; un profil devenu vide n'est plus servi.
 */
@Repository
public class ProfilsCompositionRepositoryAdaptateur implements ProfilsCompositionRepository {

    private static final TypeReference<List<String>> NOMS = new TypeReference<>() {
    };

    private final ProfilTableauDepot profils;
    private final RoleProfilTableauDepot roles;
    private final PorteeLocataire portee;
    private final EntityManager entites;
    private final JsonMapper json;

    /** Outils de persistance : gestionnaire d'entités (insertion seule) et JSON. */
    @Component
    public record Outils(EntityManager entites, JsonMapper json) {
    }

    public ProfilsCompositionRepositoryAdaptateur(ProfilTableauDepot profils, RoleProfilTableauDepot roles, PorteeLocataire portee,
                                                  Outils outils) {
        this.profils = profils;
        this.roles = roles;
        this.portee = portee;
        this.entites = outils.entites();
        this.json = outils.json();
    }

    @Override
    @Transactional(readOnly = true)
    public List<ProfilComposition> tous(LocataireId locataire) {
        portee.appliquer(locataire);
        Map<UUID, Set<UUID>> rattaches = roles.findByLocataireId(locataire.valeur()).stream().collect(Collectors.groupingBy(
                RoleProfilTableauJpa::profilId, Collectors.mapping(RoleProfilTableauJpa::roleId, Collectors.toSet())));
        return profils.findByLocataireIdOrderByPrioriteAscNomAsc(locataire.valeur(), PageRequest.of(0, ProfilComposition.MAXIMUM))
                .stream().flatMap(jpa -> profil(locataire, jpa, rattaches.getOrDefault(jpa.id(), Set.of())).stream()).toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProfilComposition> charger(LocataireId locataire, ProfilCompositionId profil) {
        portee.appliquer(locataire);
        return profils.findById(new ProfilTableauJpa.Cle(locataire.valeur(), profil.valeur())).flatMap(jpa -> profil(locataire, jpa,
                roles.findByLocataireIdAndProfilId(locataire.valeur(), jpa.id()).stream().map(RoleProfilTableauJpa::roleId)
                        .collect(Collectors.toSet())));
    }

    @Override
    @Transactional
    public void ajouter(ProfilComposition profil) {
        portee.appliquer(profil.locataire());
        try {
            entites.persist(new ProfilTableauJpa(cle(profil), contenu(profil), ecriture(profil)));
            entites.flush();
            rattacher(profil);
        } catch (DataIntegrityViolationException | PersistenceException pris) {
            throw new ProfilCompositionEnConflit();
        }
    }

    @Override
    @Transactional
    public void remplacer(ProfilComposition profil) {
        portee.appliquer(profil.locataire());
        ProfilTableauJpa jpa = profils.verrouiller(profil.locataire().valeur(), profil.id().valeur())
                .orElseThrow(ProfilCompositionIntrouvable::new);
        if (jpa.version() + 1 != profil.revision().version().numero()) {
            throw revision(jpa).concurrente();
        }
        try {
            jpa.remplacer(contenu(profil), ecriture(profil));
            roles.deleteAll(roles.findByLocataireIdAndProfilId(profil.locataire().valeur(), profil.id().valeur()));
            entites.flush();
            rattacher(profil);
        } catch (DataIntegrityViolationException | PersistenceException pris) {
            throw new ProfilCompositionEnConflit();
        }
    }

    @Override
    @Transactional
    public void retirer(LocataireId locataire, ProfilCompositionId profil) {
        portee.appliquer(locataire);
        roles.deleteAll(roles.findByLocataireIdAndProfilId(locataire.valeur(), profil.valeur()));
        profils.deleteById(new ProfilTableauJpa.Cle(locataire.valeur(), profil.valeur()));
        profils.flush();
    }

    /** Insertion seule (jamais une fusion qui réécrirait le rattachement d'un autre profil) : un rôle déjà pris lève à l'écriture. */
    private void rattacher(ProfilComposition profil) {
        profil.contenu().roles().forEach(role -> entites.persist(new RoleProfilTableauJpa(
                new RoleProfilTableauJpa.Cle(profil.locataire().valeur(), role), profil.id().valeur())));
        entites.flush();
    }

    private Optional<ProfilComposition> profil(LocataireId locataire, ProfilTableauJpa jpa, Set<UUID> rattaches) {
        List<IndicateurTableau> indicateurs = json.readValue(jpa.indicateurs(), NOMS).stream()
                .flatMap(nom -> IndicateurTableau.parNom(nom).stream()).toList();
        if (!TableauDeBord.estValide(indicateurs)) {
            return Optional.empty();
        }
        return Optional.of(new ProfilComposition(locataire, new ProfilCompositionId(jpa.id()),
                new ContenuProfil(jpa.nom(), jpa.priorite(), rattaches, indicateurs), revision(jpa)));
    }

    private static Revision revision(ProfilTableauJpa jpa) {
        return new Revision(new VersionAgregat(jpa.version()), Optional.of(new Acteur(jpa.modifiePar())), jpa.modifieLe());
    }

    private static ProfilTableauJpa.Cle cle(ProfilComposition profil) {
        return new ProfilTableauJpa.Cle(profil.locataire().valeur(), profil.id().valeur());
    }

    private ProfilTableauJpa.Contenu contenu(ProfilComposition profil) {
        return new ProfilTableauJpa.Contenu(profil.contenu().nom(), profil.contenu().priorite(),
                json.writeValueAsString(profil.contenu().indicateurs().stream().map(Enum::name).toList()));
    }

    private static ProfilTableauJpa.Ecriture ecriture(ProfilComposition profil) {
        return new ProfilTableauJpa.Ecriture(profil.revision().version().numero(),
                profil.revision().auteur().map(Acteur::sujet).orElseThrow(), profil.revision().le());
    }
}
