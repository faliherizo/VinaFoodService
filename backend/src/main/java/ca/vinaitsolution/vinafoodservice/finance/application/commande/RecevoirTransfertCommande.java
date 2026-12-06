package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.Acteur;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.VersionAgregat;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.TransfertId;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

/** Réception d'un transfert au site bénéficiaire : quantité reçue de chaque ligne (dans l'ordre) et motif d'un écart. */
public record RecevoirTransfertCommande(LocataireId locataire, TransfertId transfert, Reception reception, VersionAgregat versionLue,
                                        Acteur auteur) {

    /** Quantités reçues saisies et motif. */
    public record Reception(List<Optional<BigDecimal>> quantitesRecues, Optional<String> motif) {

        public Reception {
            quantitesRecues = List.copyOf(quantitesRecues);
        }
    }
}
