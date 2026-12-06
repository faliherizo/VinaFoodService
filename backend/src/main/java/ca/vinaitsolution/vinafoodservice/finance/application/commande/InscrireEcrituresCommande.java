package ca.vinaitsolution.vinafoodservice.finance.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureEcriture;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.SourceEcriture;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

/** Écritures directes nées d'un fait de la finance (charge interne, demande de crédit ou de charge émise). */
public record InscrireEcrituresCommande(LocataireId locataire, Fait fait, List<Ligne> lignes) {

    public InscrireEcrituresCommande {
        lignes = List.copyOf(lignes);
    }

    /** Source, identifiant, référence lisible, date d'effet et devise du fait. */
    public record Fait(SourceEcriture source, UUID id, String reference, LocalDate date, String devise) {
    }

    /** Site, nature et montant signé d'une écriture. */
    public record Ligne(UUID site, NatureEcriture nature, BigDecimal montant) {
    }
}
