package ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ModificationConcurrente;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.integration.domaine.entite.ProfilOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.port.ProfilODataRepository;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.ChampOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.CollectionOData;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.EnvoiSecret;
import ca.vinaitsolution.vinafoodservice.integration.domaine.valeur.NomOData;
import ca.vinaitsolution.vinafoodservice.integration.infrastructure.persistance.jpa.ProfilODataJpa;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

/**
 * Profil OData du connecteur comptable en JPA (VF-47, ADR 0009), dans la portée du tenant : relu sous verrou de ligne avant d'être
 * remplacé sur la version lue. Les noms relus sont revalidés par leurs objets valeur.
 */
@Repository
public class ProfilODataPersistanceAdaptateur implements ProfilODataRepository {

    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ProfilODataPersistanceAdaptateur(EntityManager entites, PorteeLocataire portee) {
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ProfilOData> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return Optional.ofNullable(entites.find(ProfilODataJpa.class, locataire.valeur())).map(ProfilODataPersistanceAdaptateur::profil);
    }

    @Override
    @Transactional
    public void enregistrer(ProfilOData profil, VersionAgregat versionLue) {
        portee.appliquer(profil.locataire());
        ProfilODataJpa courant = entites.find(ProfilODataJpa.class, profil.locataire().valeur(), LockModeType.PESSIMISTIC_WRITE);
        ProfilODataJpa.Contenu contenu = contenu(profil.contenu());
        ProfilODataJpa.Revision revision = new ProfilODataJpa.Revision(profil.revision().version().numero(),
                profil.revision().auteur().map(Acteur::sujet).orElseThrow(), profil.revision().le());
        if (courant == null && versionLue.numero() == 0) {
            entites.persist(new ProfilODataJpa(profil.locataire().valeur(), contenu, revision));
        } else {
            ProfilODataJpa.Revision lue = Optional.ofNullable(courant).map(ProfilODataJpa::revision)
                    .orElseThrow(() -> new ModificationConcurrente(Optional.empty(), Instant.EPOCH));
            if (lue.version() != versionLue.numero()) {
                throw new ModificationConcurrente(Optional.of(lue.par()), lue.le());
            }
            courant.remplacer(contenu, revision);
        }
        entites.flush();
    }

    private static ProfilODataJpa.Contenu contenu(ProfilOData.Contenu contenu) {
        return new ProfilODataJpa.Contenu(ecrire(contenu.collections()), ecrire(contenu.champs()), contenu.filtreIncremental().valeur(),
                contenu.envoiSecret().name());
    }

    private static ProfilOData profil(ProfilODataJpa jpa) {
        ProfilODataJpa.Contenu contenu = jpa.contenu();
        ProfilODataJpa.Revision revision = jpa.revision();
        return new ProfilOData(new LocataireId(jpa.locataireId()), new ProfilOData.Contenu(lire(contenu.collections(),
                CollectionOData.class), lire(contenu.champs(), ChampOData.class), new NomOData(contenu.filtreIncremental()),
                EnvoiSecret.valueOf(contenu.envoiSecret())), new Revision(new VersionAgregat(revision.version()),
                Optional.of(new Acteur(revision.par())), revision.le()));
    }

    private static <K extends Enum<K>> String ecrire(Map<K, NomOData> noms) {
        return noms.entrySet().stream().map(entree -> entree.getKey().name() + "=" + entree.getValue().valeur())
                .collect(Collectors.joining(","));
    }

    private static <K extends Enum<K>> Map<K, NomOData> lire(String texte, Class<K> type) {
        Map<K, NomOData> noms = new EnumMap<>(type);
        Arrays.stream(texte.split(",")).map(paire -> paire.split("=", 2))
                .forEach(paire -> noms.put(Enum.valueOf(type, paire[0]), new NomOData(paire[1])));
        return noms;
    }
}
