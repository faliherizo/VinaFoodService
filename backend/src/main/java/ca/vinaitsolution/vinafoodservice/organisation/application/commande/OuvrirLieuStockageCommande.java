package ca.vinaitsolution.vinafoodservice.organisation.application.commande;

import ca.vinaitsolution.vinafoodservice.commun.domaine.valeur.LocataireId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.InstallationId;
import ca.vinaitsolution.vinafoodservice.organisation.domaine.valeur.TypeLieuId;

import java.util.Optional;

/** Nouveau lieu de stockage dans un site ; le type est facultatif. */
public record OuvrirLieuStockageCommande(LocataireId locataire, InstallationId installation, String code, String nom,
                                         Optional<TypeLieuId> type) {
}
