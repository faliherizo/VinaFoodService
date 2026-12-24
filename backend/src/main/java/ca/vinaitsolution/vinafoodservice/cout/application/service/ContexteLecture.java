package ca.vinaitsolution.vinafoodservice.cout.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.Horloge;
import ca.vinaitsolution.vinafoodservice.commun.application.port.PorteeUtilisateur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.port.SitesCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.exception.SiteCoutIntrouvable;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.PermissionCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.SiteId;

import java.time.LocalDate;
import java.util.Objects;
import java.util.Optional;

/**
 * Portée de l'utilisateur de la requête (ADR 0101), sites du tenant et horloge : le site lu et la date des prix d'une lecture de
 * coûts. Un site hors portée, inconnu ou d'un autre tenant rend la même réponse (404), sans rien révéler de son existence.
 */
public record ContexteLecture(PorteeUtilisateur portee, SitesCout sites, Horloge horloge) {

    /**
     * Permission du bottin qui ouvre la composition d'une version quelconque (brouillon compris) : le coût d'une version en expose
     * les lignes (VF-88).
     */
    static final String LECTURE_RECETTES = "recette.lire";

    public ContexteLecture {
        Objects.requireNonNull(portee, "portee");
        Objects.requireNonNull(sites, "sites");
        Objects.requireNonNull(horloge, "horloge");
    }

    /** @throws SiteCoutIntrouvable si le site est hors de la portée de lecture des coûts, inconnu ou d'un autre tenant */
    public void exigerSite(LocataireId locataire, SiteId site) {
        if (!portee.autorise(PermissionCout.LIRE.code(), site.valeur().toString()) || !sites.existe(locataire, site)) {
            throw new SiteCoutIntrouvable();
        }
    }

    /** L'utilisateur lit-il le bottin (sur quelque portée que ce soit) ? Échec fermé, comme {@link PorteeUtilisateur#detient}. */
    public boolean litLesRecettes() {
        return portee.detient(LECTURE_RECETTES);
    }

    /** La date demandée, sinon le jour de l'horloge. */
    public LocalDate jour(Optional<LocalDate> demande) {
        return demande.orElseGet(horloge::aujourdhui);
    }
}
