package ca.vinaitsolution.vinafoodservice.finance.application.service;

import ca.vinaitsolution.vinafoodservice.commun.application.validator.ErreursValidation;
import ca.vinaitsolution.vinafoodservice.finance.application.commande.EnvoyerTransfertCommande;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.LotTransfere;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.Quantite;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

/**
 * Lots désignés d'une ligne d'envoi (VF-58 ; ADR 0185), champ par champ : seulement pour des denrées, au plus {@value #LOTS_MAX} ;
 * chaque lot nommé une seule fois avec une quantité valide ; leur somme ne dépasse pas la quantité de la ligne. Leur présence en stock
 * se vérifie à la valorisation, sur les lots lus au site émetteur.
 */
public final class VerificationLotsDesignes {

    public static final int LOTS_MAX = 100;
    public static final String LOTS_INVALIDES = "finance.transfert.lots-invalides";
    public static final String LOT_INVALIDE = "finance.transfert.lot-invalide";
    public static final String LOTS_EXCEDENT = "finance.transfert.lots-excedent";

    /** Ligne saisie, son champ ({@code lignes[i]}), sa quantité vérifiée et si elle transfère une denrée. */
    public record Ligne(String champ, List<EnvoyerTransfertCommande.LotDesigne> saisis, Optional<Quantite> quantite, boolean estDenree) {

        public Ligne {
            saisis = List.copyOf(saisis);
        }
    }

    private VerificationLotsDesignes() {
    }

    /** Lots vérifiés de la ligne ; une erreur par champ fautif est ajoutée à {@code erreurs}. */
    public static List<LotTransfere> verifier(Ligne ligne, ErreursValidation erreurs) {
        if (ligne.saisis().isEmpty()) {
            return List.of();
        }
        if (!ligne.estDenree() || ligne.saisis().size() > LOTS_MAX) {
            erreurs.ajouter(ligne.champ() + ".lots", LOTS_INVALIDES);
            return List.of();
        }
        Set<UUID> vus = new HashSet<>();
        List<LotTransfere> lots = new ArrayList<>();
        for (int rang = 0; rang < ligne.saisis().size(); rang++) {
            EnvoyerTransfertCommande.LotDesigne saisi = ligne.saisis().get(rang);
            String champ = ligne.champ() + ".lots[" + rang + "]";
            Optional<UUID> lot = saisi.lot().filter(vus::add);
            Optional<Quantite> quantite = saisi.quantite().filter(valeur -> Quantite.estValide(valeur, false)).map(Quantite::new);
            signaler(champ, lot.isEmpty(), quantite.isEmpty(), erreurs);
            lot.ifPresent(trouve -> quantite.ifPresent(valeur -> lots.add(LotTransfere.designe(trouve, valeur))));
        }
        BigDecimal designe = lots.stream().map(lot -> lot.quantite().valeur()).reduce(BigDecimal.ZERO, BigDecimal::add);
        if (ligne.quantite().filter(quantite -> designe.compareTo(quantite.valeur()) > 0).isPresent()) {
            erreurs.ajouter(ligne.champ() + ".lots", LOTS_EXCEDENT);
        }
        return List.copyOf(lots);
    }

    private static void signaler(String champ, boolean lotInvalide, boolean quantiteInvalide, ErreursValidation erreurs) {
        if (lotInvalide) {
            erreurs.ajouter(champ + ".lotId", LOT_INVALIDE);
        }
        if (quantiteInvalide) {
            erreurs.ajouter(champ + ".quantite", VerificationEnvoi.QUANTITE_INVALIDE);
        }
    }
}
