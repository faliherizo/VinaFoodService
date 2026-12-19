package ca.vinaitsolution.vinafoodservice.synchronisation.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.CongelationsHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;

import java.util.Objects;
import java.util.Optional;

/** Rejoue la sortie du congélateur d'un surplus par la commande publiée de l'inventaire (VF-40). */
public class ExecutantSortieCongelation implements ExecutantOperation {

    private final CongelationsHorsLigne congelations;

    public ExecutantSortieCongelation(CongelationsHorsLigne congelations) {
        this.congelations = Objects.requireNonNull(congelations, "congelations");
    }

    @Override
    public TypeOperation type() {
        return TypeOperation.SORTIE_CONGELATION;
    }

    @Override
    public Optional<Long> executer(LocataireId locataire, SynchroniserLotCommande.Charge charge, Acteur auteur) {
        if (!(charge instanceof SynchroniserLotCommande.SortieCongelation saisie)) {
            throw new IllegalArgumentException("Charge d'un autre type : " + charge.type());
        }
        congelations.sortir(locataire, saisie.sortie(), auteur);
        return Optional.empty();
    }
}
