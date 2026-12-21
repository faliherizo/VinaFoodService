package ca.vinaitsolution.vinafoodservice.inventaire.domaine.port;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.TypeOrigine;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

/** Journal des mouvements d'inventaire en ajout seul (ADR 0123) et positions qu'on en déduit. */
public interface MouvementRepository {

    /** Ajoute le mouvement ; il ne sera jamais modifié ni supprimé. */
    void ajouter(MouvementInventaire mouvement);

    /** Un mouvement de cette origine existe-t-il déjà pour cette denrée (idempotence d'un événement rejoué) ? */
    boolean existe(LocataireId locataire, SiteId site, OrigineMouvement origine, DenreeId denree);

    /**
     * Le site porte-t-il un mouvement d'une autre origine que {@code origine}, une saisie sans origine comprise (VF-49 : un site déjà
     * exploité n'accepte plus d'inventaire d'ouverture) ?
     */
    boolean aUnMouvementHors(LocataireId locataire, SiteId site, TypeOrigine origine);

    /** Instant du plus ancien mouvement du site ; vide sans mouvement (VF-64 : une ouverture ne se date pas après lui). */
    Optional<Instant> premierMouvement(LocataireId locataire, SiteId site);

    /** Position d'une denrée au site ; {@link Position#VIDE} sans mouvement. */
    Position position(LocataireId locataire, SiteId site, DenreeId denree);

    /** Positions des denrées qui ont au moins un mouvement au site (bornées par le catalogue, ≤ 6 000). */
    Map<DenreeId, Position> positions(LocataireId locataire, SiteId site);
}
