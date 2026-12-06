package ca.vinaitsolution.vinafoodservice.production.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.production.domaine.entite.Production;
import ca.vinaitsolution.vinafoodservice.production.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.List;

/** Productions du tenant (VF-13) : une par repas et par mets. */
public interface ProductionRepository {

    /** Productions du site ce jour-là, tous repas confondus (au plus 8 repas × 30 mets). */
    List<Production> duJour(LocataireId locataire, SiteId site, LocalDate jour);

    /** Ajoute une production, ou corrige celle du même repas et du même mets (dont l'identifiant est conservé). */
    void enregistrer(Production production);
}
