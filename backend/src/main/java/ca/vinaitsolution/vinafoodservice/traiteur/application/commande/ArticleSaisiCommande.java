package ca.vinaitsolution.vinafoodservice.traiteur.application.commande;

import java.math.BigDecimal;
import java.util.UUID;

/** Article de proposition tel que saisi par le chef : nature, objet (mets ou denrée) et quantité ; à valider. */
public record ArticleSaisiCommande(String nature, UUID objetId, BigDecimal quantite) {
}
