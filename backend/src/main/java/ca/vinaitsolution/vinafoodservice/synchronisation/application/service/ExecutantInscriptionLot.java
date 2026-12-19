package ca.vinaitsolution.vinafoodservice.synchronisation.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.LotsHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;

import java.util.Objects;
import java.util.Optional;

/** Rejoue l'inscription d'un lot reçu par la commande publiée de l'inventaire (VF-40). */
public class ExecutantInscriptionLot implements ExecutantOperation {

    private final LotsHorsLigne lots;

    public ExecutantInscriptionLot(LotsHorsLigne lots) {
        this.lots = Objects.requireNonNull(lots, "lots");
    }

    @Override
    public TypeOperation type() {
        return TypeOperation.INSCRIPTION_LOT;
    }

    @Override
    public Optional<Long> executer(LocataireId locataire, SynchroniserLotCommande.Charge charge, Acteur auteur) {
        if (!(charge instanceof SynchroniserLotCommande.InscriptionLot saisie)) {
            throw new IllegalArgumentException("Charge d'un autre type : " + charge.type());
        }
        lots.inscrire(locataire, saisie.lot(), auteur);
        return Optional.empty();
    }
}
