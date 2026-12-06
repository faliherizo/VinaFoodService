package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAnomalies;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAnomaliesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAnomalie;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.ParametresAnomaliesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.ReglagesAnomaliesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ParametresAnomaliesJpa;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.sql.AnomaliesSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Paramètres de la détection d'anomalies du tenant, écrits sur la version lue (ADR 0040) : la ligne du tenant est insérée sur la
 * version 0 (sans effet si elle existe), sinon mise à jour sous condition ; 0 ligne écrite ⇒ la révision courante nomme son auteur.
 * Les réglages sont remplacés en entier dans la même transaction. Un type inconnu du logiciel (retiré) est ignoré à la lecture.
 */
@Repository
public class ParametresAnomaliesRepositoryAdaptateur implements ParametresAnomaliesRepository {

    private final ParametresAnomaliesDepot parametres;
    private final ReglagesAnomaliesDepot reglages;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    public ParametresAnomaliesRepositoryAdaptateur(ParametresAnomaliesDepot parametres, ReglagesAnomaliesDepot reglages,
                                                   EntityManager entites, PorteeLocataire portee) {
        this.parametres = parametres;
        this.reglages = reglages;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresAnomalies> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return parametres.findByLocataireId(locataire.valeur()).map(ligne -> parametres(locataire, ligne));
    }

    private ParametresAnomalies parametres(LocataireId locataire, ParametresAnomaliesJpa ligne) {
        return new ParametresAnomalies(locataire, reglages.findByLocataireId(locataire.valeur()).stream()
                .flatMap(reglage -> TypeAnomalie.parNom(reglage.type())
                        .map(type -> new ReglageAnomalie(type, reglage.actif(), reglage.seuil(), reglage.fenetre())).stream())
                .collect(Collectors.toMap(ReglageAnomalie::type, reglage -> reglage)),
                new Revision(new VersionAgregat(ligne.version()), Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe()));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresAnomalies aEcrire, VersionAgregat versionLue) {
        portee.appliquer(aEcrire.locataire());
        UUID locataire = aEcrire.locataire().valeur();
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? AnomaliesSql.INSERTION_PARAMETRES : AnomaliesSql.MISE_A_JOUR_PARAMETRES);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = aEcrire.revision();
        int ecrites = ecriture.setParameter("locataire", locataire).setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().orElseThrow().sujet()).setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(aEcrire.locataire()).orElseGet(() -> ParametresAnomalies.parDefaut(aEcrire.locataire())).revision().concurrente();
        }
        entites.createNativeQuery(AnomaliesSql.EFFACEMENT_REGLAGES).setParameter("locataire", locataire).executeUpdate();
        aEcrire.reglages().forEach(reglage -> entites.createNativeQuery(AnomaliesSql.INSERTION_REGLAGE).setParameter("locataire", locataire)
                .setParameter("type", reglage.type().name()).setParameter("actif", reglage.estActif())
                .setParameter("seuil", reglage.seuil()).setParameter("fenetre", reglage.fenetre()).executeUpdate());
    }
}
