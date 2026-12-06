package ca.vinaitsolution.vinafoodservice.inventaire.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.port.GenerateurIdentifiant;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.entite.MouvementInventaire;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.politique.PolitiqueValorisation;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.port.MouvementRepository;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DemandeMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.DenreeId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Ecriture;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.MouvementId;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.OrigineMouvement;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.Position;
import ca.vinaitsolution.vinafoodservice.inventaire.domaine.valeur.SiteId;

import java.util.Map;

/**
 * Écrit au journal un mouvement valorisé selon la position de sa denrée (ADR 0124) ; une sortie consomme les lots de la denrée par
 * péremption la plus proche (ADR 0132). Appelé sous le verrou du site : la position lue est celle que le mouvement modifie.
 */
public class EcritureMouvements {

    private final MouvementRepository mouvements;
    private final PolitiqueValorisation politique;
    private final GenerateurIdentifiant identifiants;
    private final RegistreLots lots;

    public EcritureMouvements(MouvementRepository mouvements, PolitiqueValorisation politique, GenerateurIdentifiant identifiants,
                              RegistreLots lots) {
        this.mouvements = mouvements;
        this.politique = politique;
        this.identifiants = identifiants;
        this.lots = lots;
    }

    public RegistreLots lots() {
        return lots;
    }

    /** Valorise sur la position courante de la denrée et ajoute. */
    public MouvementInventaire ajouter(Ecriture ecriture, DemandeMouvement demande) {
        return ajouter(ecriture, demande, position(ecriture.locataire(), ecriture.site(), demande.denree()));
    }

    /** Valorise sur la position fournie (lue sous le même verrou) et ajoute. */
    public MouvementInventaire ajouter(Ecriture ecriture, DemandeMouvement demande, Position position) {
        MouvementInventaire mouvement = new MouvementInventaire(new MouvementId(identifiants.nouveau()), ecriture, demande,
                politique.valoriser(demande, position));
        mouvements.ajouter(mouvement);
        if (demande.quantite().signum() < 0) {
            lots.consommer(ecriture, demande.denree(), demande.quantite().negate(), mouvement.id());
        }
        return mouvement;
    }

    public Position position(LocataireId locataire, SiteId site, DenreeId denree) {
        return mouvements.position(locataire, site, denree);
    }

    public Map<DenreeId, Position> positions(LocataireId locataire, SiteId site) {
        return mouvements.positions(locataire, site);
    }

    public boolean existe(LocataireId locataire, SiteId site, OrigineMouvement origine, DenreeId denree) {
        return mouvements.existe(locataire, site, origine, denree);
    }
}
