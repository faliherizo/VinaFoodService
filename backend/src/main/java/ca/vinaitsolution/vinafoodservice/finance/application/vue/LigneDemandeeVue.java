package ca.vinaitsolution.vinafoodservice.finance.application.vue;

import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.EtatAjustement;
import ca.vinaitsolution.vinafoodservice.finance.domaine.valeur.NatureAjustement;

import java.util.UUID;

/** Ligne de facture (facture, denrée) portée par une demande non refusée : la demande, son numéro, sa nature et son état. */
public record LigneDemandeeVue(UUID facture, UUID denree, UUID demande, String numero, NatureAjustement nature, EtatAjustement etat) {
}
