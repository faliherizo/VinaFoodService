package ca.vinaitsolution.vinafoodservice.approvisionnement.api.dto;

import java.time.LocalDate;

/** Commencement d'une réception : numéro du bon de livraison (1 à 40 caractères) et jour de la livraison (au plus aujourd'hui). */
public record NouvelleReceptionDemande(String numeroBonLivraison, LocalDate livreeLe) {
}
