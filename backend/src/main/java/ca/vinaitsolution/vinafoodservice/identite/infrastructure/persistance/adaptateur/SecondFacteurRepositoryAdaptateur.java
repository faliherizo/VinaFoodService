package ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.adaptateur;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.infrastructure.locataire.PorteeLocataire;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.DefiSecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.entite.SecondFacteur;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.DefiSecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.port.SecondFacteurRepository;
import ca.vinaitsolution.vinafoodservice.identite.domaine.valeur.UtilisateurId;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.DefiSecondFacteurDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.depot.SecondFacteurDepot;
import ca.vinaitsolution.vinafoodservice.identite.infrastructure.persistance.mappeur.AnnuairePersistanceMappeur;
import jakarta.persistence.EntityManager;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.Optional;
import java.util.Set;

/** Seconds facteurs, codes de secours (empreintes) et défis du tenant (ADR 0045), dans la portée du tenant. */
@Repository
public class SecondFacteurRepositoryAdaptateur implements SecondFacteurRepository, DefiSecondFacteurRepository {

    private final Depots depots;
    private final EntityManager entites;
    private final PorteeLocataire portee;

    /** Dépôts du second facteur et des défis. */
    public record Depots(SecondFacteurDepot facteurs, DefiSecondFacteurDepot defis) {
    }

    public SecondFacteurRepositoryAdaptateur(SecondFacteurDepot facteurs, DefiSecondFacteurDepot defis, EntityManager entites,
                                             PorteeLocataire portee) {
        this.depots = new Depots(facteurs, defis);
        this.entites = entites;
        this.portee = portee;
    }

    @Override
    @Transactional(readOnly = true)
    public Optional<SecondFacteur> charger(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depots.facteurs().findByLocataireIdAndUtilisateurId(locataire.valeur(), utilisateur.valeur())
                .map(AnnuairePersistanceMappeur::facteur);
    }

    @Override
    @Transactional
    public Optional<SecondFacteur> chargerPourModification(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depots.facteurs().findVerrouilleByLocataireIdAndUtilisateurId(locataire.valeur(), utilisateur.valeur())
                .map(AnnuairePersistanceMappeur::facteur);
    }

    @Override
    @Transactional
    public void enregistrer(SecondFacteur facteur) {
        portee.appliquer(facteur.locataire());
        entites.merge(AnnuairePersistanceMappeur.ligne(facteur));
        entites.flush();
    }

    @Override
    @Transactional
    public boolean supprimer(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        entites.clear();
        return depots.facteurs().supprimer(locataire.valeur(), utilisateur.valeur()) > 0;
    }

    @Override
    @Transactional
    public void remplacerCodesSecours(LocataireId locataire, UtilisateurId utilisateur, Set<String> empreintes) {
        portee.appliquer(locataire);
        depots.facteurs().supprimerCodes(locataire.valeur(), utilisateur.valeur());
        empreintes.forEach(empreinte -> depots.facteurs().insererCode(locataire.valeur(), utilisateur.valeur(), empreinte));
    }

    @Override
    @Transactional
    public boolean consommerCodeSecours(LocataireId locataire, UtilisateurId utilisateur, String empreinte) {
        portee.appliquer(locataire);
        return depots.facteurs().consommerCode(locataire.valeur(), utilisateur.valeur(), empreinte) == 1;
    }

    @Override
    @Transactional(readOnly = true)
    public long compterCodesSecours(LocataireId locataire, UtilisateurId utilisateur) {
        portee.appliquer(locataire);
        return depots.facteurs().compterCodes(locataire.valeur(), utilisateur.valeur());
    }

    @Override
    @Transactional
    public void enregistrer(DefiSecondFacteur defi) {
        portee.appliquer(defi.locataire());
        entites.merge(AnnuairePersistanceMappeur.ligne(defi));
        entites.flush();
    }

    @Override
    @Transactional
    public Optional<DefiSecondFacteur> chargerPourModification(LocataireId locataire, String empreinte) {
        portee.appliquer(locataire);
        return depots.defis().findVerrouilleByLocataireIdAndEmpreinte(locataire.valeur(), empreinte)
                .flatMap(AnnuairePersistanceMappeur::defi);
    }

    @Override
    @Transactional
    public void supprimer(LocataireId locataire, String empreinte) {
        portee.appliquer(locataire);
        entites.clear();
        depots.defis().supprimer(locataire.valeur(), empreinte);
    }

    @Override
    @Transactional
    public int supprimerEchus(LocataireId locataire, Instant avant, int limite) {
        portee.appliquer(locataire);
        entites.clear();
        return depots.defis().supprimerEchus(locataire.valeur(), avant, DefiSecondFacteur.ESSAIS_MAXIMUM, limite);
    }
}
