package ca.vinaitsolution.vinafoodservice.prevision.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.entite.Cedule;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.ContingentId;
import ca.vinaitsolution.vinafoodservice.prevision.domaine.valeur.SiteId;

import java.util.Collection;
import java.util.List;
import java.util.Set;

/** Cédules des contingents du tenant ; elles s'ajoutent et ne se modifient jamais (VF-07a, CA-3). */
public interface CeduleRepository {

    int LIMITE = 1000;

    /** Nombre maximal de contingents demandés à {@link #desContingents} (VF-87 : la liste devient une liste {@code IN}). */
    int CONTINGENTS_MAX = 200;

    /** @throws ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.CeduleDejaDefinie même contingent, site et première arrivée */
    void ajouter(Cedule cedule);

    /**
     * Cédules de ces contingents, par première arrivée ; complètes (plafond de {@value #LIMITE} par tenant).
     *
     * @throws ca.vinaitsolution.vinafoodservice.prevision.domaine.exception.LectureCedulesTropVaste au-delà de
     *                                                                                      {@value #CONTINGENTS_MAX} contingents
     */
    List<Cedule> desContingents(LocataireId locataire, Collection<ContingentId> contingents);

    /** Cédules d'un site, tous contingents, par première arrivée ; complètes (plafond de {@value #LIMITE} par tenant). */
    List<Cedule> duSite(LocataireId locataire, SiteId site);

    /** Cédules de ces sites, lues en une fois (VF-81) : les mêmes que {@link #duSite} pour chacun ; plafond de {@value #LIMITE} par tenant. */
    List<Cedule> desSites(LocataireId locataire, Set<SiteId> sites);

    /** Nombre de cédules du tenant. */
    long compterCedules(LocataireId locataire);
}
