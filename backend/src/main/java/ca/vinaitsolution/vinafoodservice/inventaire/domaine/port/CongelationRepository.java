package ca.vinaitsolution.vinafoodservice.inventaire.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.Congelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.RetraitCongelation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.CongelationId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SurplusId;

import java.math.BigDecimal;
import java.util.Optional;

/** Registre de congélation et ses retraits, en ajout seul (EF-44 ; ADR 0133). */
public interface CongelationRepository {

    void ajouter(Congelation congelation);

    /** Inscription du tenant ; vide si elle est inconnue ou d'un autre tenant. */
    Optional<Congelation> congelation(LocataireId locataire, CongelationId congelation);

    void retirer(RetraitCongelation retrait);

    /** Somme des retraits d'une inscription ; 0 sans retrait. */
    BigDecimal retire(LocataireId locataire, CongelationId congelation);

    /** Portions d'un surplus déjà congelées ; 0 s'il n'a jamais été congelé. */
    BigDecimal congeleDuSurplus(LocataireId locataire, SurplusId surplus);
}
