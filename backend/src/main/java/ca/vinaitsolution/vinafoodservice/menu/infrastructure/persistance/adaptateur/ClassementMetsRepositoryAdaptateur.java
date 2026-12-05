package ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.menu.application.port.ClassementsLecture;
import ca.vinaitsolution.vinafoodservice.menu.application.vue.ClassementVue;
import ca.vinaitsolution.vinafoodservice.menu.domaine.entite.ClassementMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.port.ClassementMetsRepository;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamilleId;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.FamillesDuMets;
import ca.vinaitsolution.vinafoodservice.menu.domaine.valeur.RecetteId;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.depot.ClassementMetsDepot;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.jpa.ClassementMetsJpa;
import ca.vinaitsolution.vinafoodservice.menu.infrastructure.persistance.sql.MenuSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * Classements des mets (ADR 0119) écrits sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la ligne existe),
 * sinon mise à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class ClassementMetsRepositoryAdaptateur implements ClassementMetsRepository, ClassementsLecture {

    private final ClassementMetsDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ClassementMetsRepositoryAdaptateur(ClassementMetsDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ClassementMets> charger(LocataireId locataire, RecetteId recette) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndRecetteId(locataire.valeur(), recette.valeur()).map(ClassementMetsRepositoryAdaptateur::classement);
    }

    @Override
    @Transactional
    public void enregistrer(ClassementMets classement, VersionAgregat versionLue) {
        portee.appliquer(classement.locataire());
        boolean estPremier = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremier ? MenuSql.INSERTION_CLASSEMENT : MenuSql.MISE_A_JOUR_CLASSEMENT);
        if (!estPremier) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = classement.revision();
        int ecrites = ecriture.setParameter("locataire", classement.locataire().valeur())
                .setParameter("recette", classement.recette().valeur())
                .setParameter("familles", MenuSql.tableau(classement.familles().familles().stream().map(FamilleId::valeur).sorted().toList()))
                .setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow()).setParameter("le", revision.le())
                .executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(classement.locataire(), classement.recette()).map(ClassementMets::revision)
                    .orElseGet(() -> new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH)).concurrente();
        }
    }

    @Override
    @Transactional(readOnly = true)
    public Map<RecetteId, ClassementMets> classements(LocataireId locataire, Set<RecetteId> recettes) {
        portee.appliquer(locataire);
        return lignes(locataire, recettes).stream().map(ClassementMetsRepositoryAdaptateur::classement)
                .collect(Collectors.toMap(ClassementMets::recette, Function.identity()));
    }

    @Override
    @Transactional(readOnly = true)
    public List<ClassementVue> familles(LocataireId locataire, Set<RecetteId> recettes) {
        portee.appliquer(locataire);
        return lignes(locataire, recettes).stream()
                .map(ligne -> new ClassementVue(ligne.recetteId(), Set.copyOf(ligne.familles()), ligne.version()))
                .sorted(Comparator.comparing(ClassementVue::recetteId)).toList();
    }

    private List<ClassementMetsJpa> lignes(LocataireId locataire, Set<RecetteId> recettes) {
        if (recettes.isEmpty()) {
            return List.of();
        }
        return depot.findByLocataireIdAndRecetteIdIn(locataire.valeur(), recettes.stream().map(RecetteId::valeur).toList());
    }

    static ClassementMets classement(ClassementMetsJpa ligne) {
        return new ClassementMets(new LocataireId(ligne.locataireId()), new RecetteId(ligne.recetteId()),
                new FamillesDuMets(ligne.familles().stream().map(FamilleId::new).collect(Collectors.toSet())),
                new Revision(new VersionAgregat(ligne.version()), Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe()));
    }
}
