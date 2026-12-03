package ca.vinaitsolution.vinafoodservice.locataire.application.commande;

import java.util.List;

/** Inscription d'un tenant par un opérateur de la plateforme. */
public record InscrireLocataireCommande(String code, String nom, List<String> languesActives, String fuseauHoraire,
                                        String administrateurInitial) {
}
