package ca.vinaitsolution.vinafoodservice.inventaire.application.port;

import ca.vinaitsolution.vinafoodservice.commun.application.annotation.ReferentielBorne;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.application.vue.LieuInventaireVue;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.LieuId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.List;
import java.util.Optional;

/** Lieux de stockage d'un site (couche anticorruption vers organisation) ; vide pour un site inconnu ou d'un autre tenant. */
public interface LieuxInventaire {

    @ReferentielBorne
    List<LieuInventaireVue> lieux(LocataireId locataire, SiteId site);

    /** Le lieu de ce site ; vide s'il n'en est pas un. */
    default Optional<LieuInventaireVue> lieu(LocataireId locataire, SiteId site, LieuId lieu) {
        return lieux(locataire, site).stream().filter(candidat -> candidat.id().equals(lieu.valeur())).findFirst();
    }
}
