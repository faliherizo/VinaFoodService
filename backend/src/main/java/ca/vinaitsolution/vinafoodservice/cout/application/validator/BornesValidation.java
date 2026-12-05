package ca.vinaitsolution.vinafoodservice.cout.application.validator;

import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ErreurChamp;
import ca.vinaitsolution.vinafoodservice.commun.domaine.exception.ValidationEchouee;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.cout.application.commande.RemplacerBornesCommande;
import ca.vinaitsolution.vinafoodservice.cout.application.port.TypesPlatCout;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.Bornes;
import ca.vinaitsolution.vinafoodservice.cout.domaine.valeur.TypePlatId;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * Valide une saisie de bornes et la rend en valeur du domaine (VF-06, CA-8) : toutes les erreurs sont rendues ensemble — type de
 * plat hors du catalogue désigné, chaque borne invalide, ordre des bornes.
 */
public final class BornesValidation {

    public static final String TYPE_PLAT_INCONNU = "cout.bornes.type-plat-inconnu";

    private final TypesPlatCout typesPlat;

    public BornesValidation(TypesPlatCout typesPlat) {
        this.typesPlat = Objects.requireNonNull(typesPlat, "typesPlat");
    }

    /** @throws ValidationEchouee avec toutes les erreurs de champ */
    public Bornes valider(LocataireId locataire, TypePlatId typePlat, RemplacerBornesCommande.Saisie saisie) {
        List<ErreurChamp> erreurs = new ArrayList<>();
        if (!typesPlat.estEnVigueur(locataire, typePlat)) {
            erreurs.add(new ErreurChamp("typePlatId", TYPE_PLAT_INCONNU));
        }
        erreurs.addAll(Bornes.erreurs(saisie.borneBasse(), saisie.borneHaute()));
        if (!erreurs.isEmpty()) {
            throw new ValidationEchouee(erreurs);
        }
        return Bornes.saisies(saisie.borneBasse(), saisie.borneHaute());
    }
}
