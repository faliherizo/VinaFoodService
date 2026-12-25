package ca.vinaitsolution.vinafoodservice.integration.api.dto;

import java.time.Instant;
import java.util.UUID;

/** Envoi d'un bon de commande par API (EF-37) : fournisseur, commande et numéro, suivi de l'envoi. */
public record EnvoiBonReponse(UUID id, UUID fournisseur, UUID commande, String numeroCommande, SuiviEnvoiBonReponse suivi) {

    /**
     * État ({@code EN_ATTENTE}, {@code ENVOYE}, {@code ABANDONNE}, {@code RETIRE}), essais, prochain essai, dernier code d'erreur et
     * instants.
     */
    public record SuiviEnvoiBonReponse(String etat, int essais, Instant prochainEssai, String dernierCode, Instant programmeLe,
                                       Instant envoyeLe) {
    }
}
