package ca.vinaitsolution.vinafoodservice.cout.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.cout.application.port.BornesLecture;
import ca.vinaitsolution.vinafoodservice.cout.application.vue.BornesIntervalleVue;
import ca.vinaitsolution.vinafoodservice.cout.domaine.entite.BornesIntervalle;
import ca.vinaitsolution.vinafoodservice.cout.domaine.port.BornesIntervalleRepository;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;
import ca.vinaitsolution.vinafoodservice.cout.infrastructure.persistance.depot.BornesIntervalleDepot;
import ca.vinaitsolution.vinafoodservice.cout.infrastructure.persistance.jpa.BornesIntervalleJpa;
import ca.vinaitsolution.vinafoodservice.cout.infrastructure.persistance.sql.CoutSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

/**
 * Bornes d'intervalle écrites sur la version lue (ADR 0040) : insertion sur la version 0 (sans effet si la ligne existe), sinon mise
 * à jour conditionnelle ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 */
@Repository
public class BornesIntervalleRepositoryAdaptateur implements BornesIntervalleRepository, BornesLecture {

    private final BornesIntervalleDepot depot;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public BornesIntervalleRepositoryAdaptateur(BornesIntervalleDepot depot, EntityManager entites, PorteeLocataire portee) {
        this.depot = depot;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<BornesIntervalle> charger(LocataireId locataire, TypePlatId typePlat) {
        portee.appliquer(locataire);
        return depot.findByLocataireIdAndTypePlatId(locataire.valeur(), typePlat.valeur())
                .map(BornesIntervalleRepositoryAdaptateur::bornes);
    }

    @Override
    @Transactional(readOnly = true)
    public List<BornesIntervalleVue> toutes(LocataireId locataire) {
        portee.appliquer(locataire);
        return depot.findByLocataireId(locataire.valeur()).stream()
                .map(ligne -> new BornesIntervalleVue(ligne.typePlatId(), ligne.borneBasse(), ligne.borneHaute(), ligne.version()))
                .sorted(Comparator.comparing(BornesIntervalleVue::typePlatId)).toList();
    }

    @Override
    @Transactional
    public void enregistrer(BornesIntervalle bornes, VersionAgregat versionLue) {
        portee.appliquer(bornes.locataire());
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? CoutSql.INSERTION_BORNES : CoutSql.MISE_A_JOUR_BORNES);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = bornes.revision();
        int ecrites = ecriture.setParameter("locataire", bornes.locataire().valeur())
                .setParameter("typePlat", bornes.typePlat().valeur()).setParameter("basse", bornes.bornes().basse())
                .setParameter("haute", bornes.bornes().haute()).setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().map(Acteur::sujet).orElseThrow()).setParameter("le", revision.le())
                .executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(bornes.locataire(), bornes.typePlat()).map(BornesIntervalle::revision)
                    .orElseGet(() -> new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH)).concurrente();
        }
    }

    static BornesIntervalle bornes(BornesIntervalleJpa ligne) {
        return new BornesIntervalle(new LocataireId(ligne.locataireId()), new TypePlatId(ligne.typePlatId()),
                new Bornes(ligne.borneBasse(), ligne.borneHaute()), new Revision(new VersionAgregat(ligne.version()),
                Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe()));
    }
}
