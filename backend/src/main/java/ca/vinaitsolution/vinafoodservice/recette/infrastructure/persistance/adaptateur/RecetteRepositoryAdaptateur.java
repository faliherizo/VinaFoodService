package ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.persistance.ViolationUnicite;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.Recette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.entite.VersionRecette;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.MetsDejaExistant;
import ca.vinaitsolution.vinafoodservice.recette.domaine.exception.RecetteIntrouvable;
import ca.vinaitsolution.vinafoodservice.recette.domaine.port.RecetteRepository;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.EtatVersion;
import ca.vinaitsolution.vinafoodservice.recette.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.RecetteDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.depot.VersionRecetteDepot;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.RecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.jpa.VersionRecetteJpa;
import ca.vinaitsolution.vinafoodservice.recette.infrastructure.persistance.mappeur.RecettePersistanceMappeur;
import jakarta.persistence.EntityManager;
import jakarta.persistence.LockModeType;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Spring Data JPA / Hibernate (ADR 0009) dans la portée du tenant. La mise à jour est conditionnelle (ADR 0040) : la ligne de la
 * recette est relue verrouillée ({@code SELECT … FOR UPDATE}) et sa version comparée à la version lue avant toute écriture.
 * Seules les versions nouvelles ou changées sont écrites : une version active ou remplacée inchangée n'émet aucune requête (les
 * déclencheurs de la base refuseraient d'ailleurs d'en modifier le contenu). Un mets déjà pris est traduit ici.
 */
@Repository
public class RecetteRepositoryAdaptateur implements RecetteRepository {

    private final RecetteDepot recettes;
    private final VersionRecetteDepot versions;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Les deux dépôts de l'agrégat. */
    public record Depots(RecetteDepot recettes, VersionRecetteDepot versions) {
    }

    public RecetteRepositoryAdaptateur(Depots depots, EntityManager entites, PorteeLocataire portee) {
        this.recettes = depots.recettes();
        this.versions = depots.versions();
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional
    public void ajouter(Recette recette) {
        portee.appliquer(recette.locataire());
        ecrire(() -> {
            entites.persist(new RecetteJpa(new RecetteJpa.Cle(recette.locataire().valeur(), recette.id().valeur()),
                    RecettePersistanceMappeur.fiche(recette), RecettePersistanceMappeur.suivi(recette.revision())));
            recette.versions().forEach(version -> ecrireVersion(recette, version, null));
        });
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<Recette> charger(LocataireId locataire, RecetteId recette) {
        portee.appliquer(locataire);
        return recettes.findByLocataireIdAndId(locataire.valeur(), recette.valeur()).map(ligne -> RecettePersistanceMappeur.recette(
                ligne, versions.findByLocataireIdAndRecetteIdOrderByNumero(locataire.valeur(), recette.valeur())));
    }

    @Override
    @Transactional
    public void mettreAJour(Recette recette, VersionAgregat versionLue) {
        portee.appliquer(recette.locataire());
        RecetteJpa courante = recettes.findByLocataireIdAndId(recette.locataire().valeur(), recette.id().valeur())
                .orElseThrow(RecetteIntrouvable::new);
        entites.refresh(courante, LockModeType.PESSIMISTIC_WRITE);
        if (courante.suivi().version() != versionLue.numero()) {
            throw RecettePersistanceMappeur.revision(courante.suivi()).concurrente();
        }
        Map<Integer, VersionRecetteJpa> enregistrees = versions.findByLocataireIdAndRecetteIdOrderByNumero(
                recette.locataire().valeur(), recette.id().valeur()).stream()
                .collect(Collectors.toMap(version -> version.cle().numero(), Function.identity()));
        ecrire(() -> {
            courante.actualiser(RecettePersistanceMappeur.fiche(recette), RecettePersistanceMappeur.suivi(recette.revision()));
            recette.versions().forEach(version -> ecrireVersion(recette, version, enregistrees.get(version.numero())));
        });
    }

    private void ecrireVersion(Recette recette, VersionRecette version, VersionRecetteJpa enregistree) {
        if (enregistree == null) {
            VersionRecetteJpa nouvelle = RecettePersistanceMappeur.naissance(recette, version);
            entites.persist(nouvelle);
            cheminer(nouvelle, RecettePersistanceMappeur.cycle(version));
            return;
        }
        if (enregistree.cycle().etat().equals(EtatVersion.BROUILLON.name())) {
            enregistree.actualiser(RecettePersistanceMappeur.contenu(version.contenu()), RecettePersistanceMappeur.lignes(version.contenu()));
        }
        cheminer(enregistree, RecettePersistanceMappeur.cycle(version));
    }

    /**
     * Mène la version à son état cible par les seuls passages admis par la base (BROUILLON → ACTIVE → REMPLACEE), après avoir
     * écrit ses lignes tant qu'elle est encore un brouillon.
     */
    private void cheminer(VersionRecetteJpa version, VersionRecetteJpa.Cycle cible) {
        VersionRecetteJpa.Cycle actuel = version.cycle();
        if (actuel.equals(cible)) {
            return;
        }
        entites.flush();
        if (actuel.etat().equals(EtatVersion.BROUILLON.name()) && cible.etat().equals(EtatVersion.REMPLACEE.name())) {
            version.passer(new VersionRecetteJpa.Cycle(EtatVersion.ACTIVE.name(), cible.creeeLe(), cible.activeeLe(), null));
            entites.flush();
        }
        version.passer(cible);
    }

    private void ecrire(Runnable ecriture) {
        try {
            ecriture.run();
            entites.flush();
        } catch (RuntimeException erreur) {
            throw traduire(erreur);
        }
    }

    /** Seule contrainte d'unicité écrite en cours de transaction : le mets du tenant ({@code recette_mets_uk}). */
    static RuntimeException traduire(RuntimeException erreur) {
        return ViolationUnicite.estEnCause(erreur) ? new MetsDejaExistant() : erreur;
    }
}
