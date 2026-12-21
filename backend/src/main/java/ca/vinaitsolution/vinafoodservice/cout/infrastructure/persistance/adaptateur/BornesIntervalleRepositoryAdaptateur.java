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
    private final PorteeLocataire portee;

    public BornesIntervalleRepositoryAdaptateur(BornesIntervalleDepot depot, PorteeLocataire portee) {
        this.depot = depot;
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
        BornesIntervalleJpa ligne = enregistrement(bornes);
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        int ecrites = estPremiere ? depot.inserer(ligne) : depot.mettreAJour(ligne, versionLue.numero());
        if (ecrites == 0) {
            throw charger(bornes.locataire(), bornes.typePlat()).map(BornesIntervalle::revision)
                    .orElseGet(() -> new Revision(VersionAgregat.INITIALE, Optional.empty(), Instant.EPOCH)).concurrente();
        }
    }

    private static BornesIntervalleJpa enregistrement(BornesIntervalle bornes) {
        Revision revision = bornes.revision();
        return new BornesIntervalleJpa(new BornesIntervalleJpa.Cle(bornes.locataire().valeur(), bornes.typePlat().valeur()),
                new BornesIntervalleJpa.Bornes(bornes.bornes().basse(), bornes.bornes().haute()), new BornesIntervalleJpa.Revision(
                revision.version().numero(), revision.auteur().map(Acteur::sujet).orElseThrow(), revision.le()));
    }

    static BornesIntervalle bornes(BornesIntervalleJpa ligne) {
        return new BornesIntervalle(new LocataireId(ligne.locataireId()), new TypePlatId(ligne.typePlatId()),
                new Bornes(ligne.borneBasse(), ligne.borneHaute()), new Revision(new VersionAgregat(ligne.version()),
                Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe()));
    }
}
