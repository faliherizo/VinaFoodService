package ca.vinaitsolution.vinafoodservice.synchronisation.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;

import java.util.Objects;
import java.util.Optional;

/** Rejoue les portions d'un mets à un repas par la commande publiée de la production ; une production ne porte pas de version (VF-40). */
public class ExecutantProductionRepas implements ExecutantOperation {

    private final RegistresProductionHorsLigne registres;

    public ExecutantProductionRepas(RegistresProductionHorsLigne registres) {
        this.registres = Objects.requireNonNull(registres, "registres");
    }

    @Override
    public TypeOperation type() {
        return TypeOperation.PRODUCTION_REPAS;
    }

    @Override
    public Optional<Long> executer(LocataireId locataire, SynchroniserLotCommande.Charge charge, Acteur auteur) {
        if (!(charge instanceof SynchroniserLotCommande.ProductionRepas saisie)) {
            throw new IllegalArgumentException("Charge d'un autre type : " + charge.type());
        }
        registres.enregistrerProduction(locataire, saisie.production(), auteur);
        return Optional.empty();
    }
}
