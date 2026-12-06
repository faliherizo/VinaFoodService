package ca.vinaitsolution.vinafoodservice.inventaire.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.PriseInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.PriseId;

import java.util.Optional;

/** Prises d'inventaire ; leurs écritures se font sous le verrou du site (SerialisationInventaire). */
public interface PriseInventaireRepository {

    /** Vide : prise inconnue ou d'un autre tenant. */
    Optional<PriseInventaire> charger(LocataireId locataire, PriseId prise);

    /** @throws ca.vinaitsolution.vinafoodservice.inventaire.domaine.exception.PriseDejaEnCours si le site a déjà une prise en cours */
    void ajouter(PriseInventaire prise);

    /** Enregistre la ligne de cette denrée (ajoutée ou recomptée) d'une prise en cours. */
    void enregistrerLigne(PriseInventaire prise, DenreeId denree);

    /** Enregistre la terminaison : état, instant, écarts constatés des lignes. */
    void enregistrerTerminaison(PriseInventaire prise);
}
