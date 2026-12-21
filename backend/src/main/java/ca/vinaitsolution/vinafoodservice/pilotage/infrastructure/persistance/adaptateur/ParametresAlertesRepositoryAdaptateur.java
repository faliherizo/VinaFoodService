package ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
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
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.NiveauCritiqueJpa;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ParametresAlertesJpa;
import ca.vinaitsolution.vinafoodservice.pilotage.infrastructure.persistance.jpa.ReglageAlerteJpa;
import jakarta.persistence.EntityManager;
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

    private final Depots depots;
    private final EntityManager entites;
    private final GenerateurIdentifiant identifiants;
    private final PorteeLocataire portee;

    /** Dépôts de la ligne du tenant, de ses réglages et de ses niveaux critiques. */
    public record Depots(ParametresAlertesDepot parametres, ReglagesAlertesDepot reglages, NiveauxCritiquesDepot niveaux) {
    }

    public ParametresAlertesRepositoryAdaptateur(Depots depots, EntityManager entites, GenerateurIdentifiant identifiants,
                                                 PorteeLocataire portee) {
        this.depots = depots;
        this.entites = entites;
        this.identifiants = identifiants;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ParametresAlertes> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depots.parametres().findByLocataireId(locataire.valeur()).map(ligne -> parametres(locataire, ligne));
    }

    private ParametresAlertes parametres(LocataireId locataire, ParametresAlertesJpa ligne) {
        ParametresAlertes.Configuration configuration = new ParametresAlertes.Configuration(
                depots.reglages().findByLocataireId(locataire.valeur()).stream()
                        .flatMap(reglage -> TypeAlerte.parNom(reglage.type())
                                .map(type -> new ReglageAlerte(type, reglage.actif(), reglage.seuil())).stream())
                        .collect(Collectors.toMap(ReglageAlerte::type, reglage -> reglage)),
                depots.niveaux().findByLocataireIdOrderByDenreeIdAscSiteIdAsc(locataire.valeur()).stream()
                        .map(niveau -> new NiveauCritique(niveau.denreeId(), niveau.siteId(), niveau.quantite())).toList());
        return new ParametresAlertes(locataire, configuration, new Revision(new VersionAgregat(ligne.version()),
                Optional.of(new Acteur(ligne.modifiePar())), ligne.modifieLe()));
    }

    @Override
    @Transactional
    public void enregistrer(ParametresAlertes aEcrire, VersionAgregat versionLue) {
        portee.appliquer(aEcrire.locataire());
        Revision revision = aEcrire.revision();
        ParametresAlertesJpa nouveaux = new ParametresAlertesJpa(aEcrire.locataire().valeur(), revision.version().numero(),
                revision.auteur().orElseThrow().sujet(), revision.le());
        int ecrites = versionLue.equals(VersionAgregat.INITIALE) ? depots.parametres().inserer(nouveaux)
                : depots.parametres().mettreAJour(nouveaux, versionLue.numero());
        if (ecrites == 0) {
            throw charger(aEcrire.locataire()).orElseGet(() -> ParametresAlertes.parDefaut(aEcrire.locataire())).revision().concurrente();
        }
        remplacerEnfants(aEcrire);
    }

    private void remplacerEnfants(ParametresAlertes aEcrire) {
        UUID locataire = aEcrire.locataire().valeur();
        depots.reglages().effacer(locataire);
        depots.niveaux().effacer(locataire);
        aEcrire.reglages().forEach(reglage -> entites.persist(new ReglageAlerteJpa(
                new ReglageAlerteJpa.Cle(locataire, reglage.type().name()), reglage.estActif(), reglage.seuil())));
        aEcrire.niveaux().forEach(niveau -> entites.persist(new NiveauCritiqueJpa(
                new NiveauCritiqueJpa.Cle(locataire, identifiants.nouveau()), niveau.denree(), niveau.site().orElse(null),
                niveau.quantite())));
        entites.flush();
    }
}
