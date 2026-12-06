package ca.vinaitsolution.vinafoodservice.approvisionnement.application.port;

import java.util.function.Supplier;

/** Unité de travail : l'enregistrement d'une commande et ce que ses abonnés préparent (boîte d'envoi) réussissent ou échouent ensemble. */
public interface UniteDeTravail {

    <T> T executer(Supplier<T> travail);
}
