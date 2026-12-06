package ca.vinaitsolution.vinafoodservice.synchronisation.application.service;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.port.ComptesHorsLigne;
import ca.vinaitsolution.vinafoodservice.synchronisation.application.commande.SynchroniserLotCommande;
import ca.vinaitsolution.vinafoodservice.synchronisation.domaine.valeur.TypeOperation;

import java.util.Objects;
import java.util.Optional;

/** Rejoue le compte d'une denrée par la commande publiée de l'inventaire ; une prise ne porte pas de version. */
public class ExecutantCompteInventaire implements ExecutantOperation {

    private final ComptesHorsLigne comptes;

    public ExecutantCompteInventaire(ComptesHorsLigne comptes) {
        this.comptes = Objects.requireNonNull(comptes, "comptes");
    }

    @Override
    public TypeOperation type() {
        return TypeOperation.COMPTE_INVENTAIRE;
    }

    @Override
    public Optional<Long> executer(LocataireId locataire, SynchroniserLotCommande.Charge charge, Acteur auteur) {
        if (!(charge instanceof SynchroniserLotCommande.CompteInventaire compte)) {
            throw new IllegalArgumentException("Charge d'un autre type : " + charge.type());
        }
        comptes.compter(locataire, compte.compte(), auteur);
        return Optional.empty();
    }
}
