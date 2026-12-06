package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Revision;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.entite.ParametresAlertes;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.port.ParametresAlertesRepository;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.NiveauCritique;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.ReglageAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.domaine.valeur.TypeAlerte;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.NiveauxCritiquesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.ParametresAlertesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.depot.ReglagesAlertesDepot;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ParametresAlertesJpa;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.sql.PilotageSql;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;
import java.util.stream.Collectors;

/**
 * Paramètres des alertes du tenant, écrits sur la version lue (ADR 0040) : la ligne du tenant est insérée sur la version 0 (sans
 * effet si elle existe), sinon mise à jour sous condition ; 0 ligne écrite ⇒ la révision courante nomme son auteur. Réglages et
 * niveaux critiques sont remplacés en entier dans la même transaction.
 */
@Repository
public class ParametresAlertesRepositoryAdaptateur implements ParametresAlertesRepository {

    private final ParametresAlertesDepot parametres;
    private final Enfants enfants;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Dépôts des réglages et des niveaux critiques. */
    public record Enfants(ReglagesAlertesDepot reglages, NiveauxCritiquesDepot niveaux) {
    }

    public ParametresAlertesRepositoryAdaptateur(ParametresAlertesDepot parametres, Enfants enfants, EntityManager entites,
                                                 PorteeLocataire portee) {
        this.parametres = parametres;
        this.enfants = enfants;
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresAlertes> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return parametres.findByLocataireId(locataire.valeur()).map(ligne -> parametres(locataire, ligne));
    }

    private ParametresAlertes parametres(LocataireId locataire, ParametresAlertesJpa ligne) {
        ParametresAlertes.Configuration configuration = new ParametresAlertes.Configuration(
                enfants.reglages().findByLocataireId(locataire.valeur()).stream()
                        .flatMap(reglage -> TypeAlerte.parNom(reglage.type())
                                .map(type -> new ReglageAlerte(type, reglage.actif(), reglage.seuil())).stream())
                        .collect(Collectors.toMap(ReglageAlerte::type, reglage -> reglage)),
                enfants.niveaux().findByLocataireIdOrderByDenreeIdAscSiteIdAsc(locataire.valeur()).stream()
                        .map(niveau -> new NiveauCritique(niveau.denreeId(), niveau.siteId(), niveau.quantite())).toList());
        return new ParametresAlertes(locataire, configuration, new Revision(new VersionAgregat(ligne.version()),
                Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe()));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresAlertes aEcrire, VersionAgregat versionLue) {
        portee.appliquer(aEcrire.locataire());
        UUID locataire = aEcrire.locataire().valeur();
        boolean estPremiere = versionLue.equals(VersionAgregat.INITIALE);
        Query ecriture = entites.createNativeQuery(estPremiere ? PilotageSql.INSERTION_PARAMETRES : PilotageSql.MISE_A_JOUR_PARAMETRES);
        if (!estPremiere) {
            ecriture.setParameter("versionLue", versionLue.numero());
        }
        Revision revision = aEcrire.revision();
        int ecrites = ecriture.setParameter("locataire", locataire).setParameter("version", revision.version().numero())
                .setParameter("par", revision.auteur().orElseThrow().sujet()).setParameter("le", revision.le()).executeUpdate();
        if (ecrites == 0) {
            entites.clear();
            throw charger(aEcrire.locataire()).orElseGet(() -> ParametresAlertes.parDefaut(aEcrire.locataire())).revision().concurrente();
        }
        remplacerEnfants(locataire, aEcrire);
    }

    private void remplacerEnfants(UUID locataire, ParametresAlertes aEcrire) {
        entites.createNativeQuery(PilotageSql.EFFACEMENT_REGLAGES).setParameter("locataire", locataire).executeUpdate();
        aEcrire.reglages().forEach(reglage -> entites.createNativeQuery(PilotageSql.INSERTION_REGLAGE).setParameter("locataire", locataire)
                .setParameter("type", reglage.type().name()).setParameter("actif", reglage.estActif())
                .setParameter("seuil", reglage.seuil()).executeUpdate());
        entites.createNativeQuery(PilotageSql.EFFACEMENT_NIVEAUX).setParameter("locataire", locataire).executeUpdate();
        aEcrire.niveaux().forEach(niveau -> entites.createNativeQuery(PilotageSql.INSERTION_NIVEAU).setParameter("locataire", locataire)
                .setParameter("denree", niveau.denree()).setParameter("site", niveau.site().map(UUID::toString).orElse(null))
                .setParameter("quantite", niveau.quantite()).executeUpdate());
    }
}
