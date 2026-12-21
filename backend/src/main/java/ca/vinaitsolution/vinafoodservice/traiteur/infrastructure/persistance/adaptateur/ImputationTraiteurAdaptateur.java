package ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.traiteur.application.port.ImputationTraiteurLecture;
import ca.vinaitsolution.vinafoodservice.traiteur.application.vue.ImputationTraiteurVue;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.entite.ImputationTraiteur;
import ca.vinaitsolution.vinafoodservice.traiteur.domaine.port.ImputationTraiteurRepository;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ForfaitTypeDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.depot.ParametresImputationDepot;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ForfaitTypeJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.jpa.ParametresImputationJpa;
import ca.vinaitsolution.vinafoodservice.traiteur.infrastructure.persistance.mappeur.ImputationPersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;
import java.util.Optional;

/**
 * Paramètres de l'imputation des services de traiteur (ADR 0176) : ligne du tenant écrite sur la version lue (ADR 0040), forfaits
 * remplacés en bloc dans la même transaction.
 */
@Repository
public class ImputationTraiteurAdaptateur implements ImputationTraiteurRepository, ImputationTraiteurLecture {

    private final Depots depots;
    private final EntityManager entites;
    private final GenerateurIdentifiant identifiants;
    private final PorteeLocataire portee;

    /** Dépôts de la ligne du tenant et de ses forfaits. */
    public record Depots(ParametresImputationDepot parametres, ForfaitTypeDepot forfaits) {

        public Depots {
            Objects.requireNonNull(parametres, "parametres");
            Objects.requireNonNull(forfaits, "forfaits");
        }
    }

    public ImputationTraiteurAdaptateur(Depots depots, EntityManager entites, GenerateurIdentifiant identifiants, PorteeLocataire portee) {
        this.depots = depots;
        this.entites = entites;
        this.identifiants = identifiants;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ImputationTraiteur> charger(LocataireId locataire) {
        portee.appliquer(locataire);
        return depots.parametres().findByLocataireId(locataire.valeur())
                .map(ligne -> ImputationPersistanceMappeur.imputation(locataire, ligne, forfaits(locataire)));
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<ImputationTraiteurVue> imputation(LocataireId locataire) {
        portee.appliquer(locataire);
        return depots.parametres().findByLocataireId(locataire.valeur())
                .map(ligne -> ImputationPersistanceMappeur.vue(ligne, forfaits(locataire)));
    }

    @Override
    @Transactional
    public void enregistrer(ImputationTraiteur imputation, VersionAgregat versionLue) {
        LocataireId locataire = imputation.locataire();
        portee.appliquer(locataire);
        ParametresImputationJpa nouveaux = ImputationPersistanceMappeur.jpa(imputation);
        int ecrites = versionLue.equals(VersionAgregat.INITIALE) ? depots.parametres().inserer(nouveaux)
                : depots.parametres().mettreAJour(nouveaux, versionLue.numero());
        if (ecrites == 0) {
            throw charger(locataire).orElseGet(() -> ImputationTraiteur.parDefaut(locataire)).revision().concurrente();
        }
        depots.forfaits().effacer(locataire.valeur());
        imputation.reglages().forfaits().forEach(forfait -> entites.persist(new ForfaitTypeJpa(
                new ForfaitTypeJpa.Cle(locataire.valeur(), identifiants.nouveau()), forfait.type().valeur(), forfait.montant())));
        entites.flush();
    }

    private List<ForfaitTypeJpa> forfaits(LocataireId locataire) {
        return depots.forfaits().findByLocataireIdOrderByMontantParPersonneAscTypeTraiteurIdAsc(locataire.valeur());
    }
}
