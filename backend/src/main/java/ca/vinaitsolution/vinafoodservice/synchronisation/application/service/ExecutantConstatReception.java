package ca.vinaitsolution.vinafoodservice.synchronisation.application.service;

import ca.vinaitsolution.vinafoodservice.approvisionnement.application.port.ReceptionsHorsLigne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;

import java.util.Objects;
import java.util.Optional;

/** Rejoue un constat d'article par la commande publiée de l'approvisionnement ; rend la version de la réception. */
public class ExecutantConstatReception implements ExecutantOperation {

    private final ReceptionsHorsLigne receptions;

    public ExecutantConstatReception(ReceptionsHorsLigne receptions) {
        this.receptions = Objects.requireNonNull(receptions, "receptions");
    }

    @Override
    public TypeOperation type() {
        return TypeOperation.CONSTAT_RECEPTION;
    }

    @Override
    public Optional<Long> executer(LocataireId locataire, SynchroniserLotCommande.Charge charge, Acteur auteur) {
        if (!(charge instanceof SynchroniserLotCommande.ConstatReception constat)) {
            throw new IllegalArgumentException("Charge d'un autre type : " + charge.type());
        }
        return Optional.of(receptions.constater(locataire, constat.constat(), auteur));
    }
}
