package ca.vinaitsolution.vinafoodservice.synchronisation.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.application.port.RegistresProductionHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;

import java.util.Objects;
import java.util.Optional;

/** Rejoue l'inscription d'un surplus par la commande publiée de la production ; chaque saisie est un surplus nouveau (VF-40). */
public class ExecutantSurplusRepas implements ExecutantOperation {

    private final RegistresProductionHorsLigne registres;

    public ExecutantSurplusRepas(RegistresProductionHorsLigne registres) {
        this.registres = Objects.requireNonNull(registres, "registres");
    }

    @Override
    public TypeOperation type() {
        return TypeOperation.SURPLUS_REPAS;
    }

    @Override
    public Optional<Long> executer(LocataireId locataire, SynchroniserLotCommande.Charge charge, Acteur auteur) {
        if (!(charge instanceof SynchroniserLotCommande.SurplusRepas saisie)) {
            throw new IllegalArgumentException("Charge d'un autre type : " + charge.type());
        }
        registres.enregistrerSurplus(locataire, saisie.surplus(), auteur);
        return Optional.empty();
    }
}
