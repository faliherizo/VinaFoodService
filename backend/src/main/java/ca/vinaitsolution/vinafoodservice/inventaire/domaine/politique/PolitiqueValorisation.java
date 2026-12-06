package ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique;

import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Valorisation;

/** Méthode de valorisation d'un mouvement selon la position de la denrée au moment de l'écriture (ADR 0124). */
public interface PolitiqueValorisation {

    /** @throws ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee sur {@code coutUnitaire} */
    Valorisation valoriser(DemandeMouvement demande, Position position);
}
