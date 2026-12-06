import { useTranslation } from "react-i18next";
import type { FacteursEcart } from "../../domaine/modele/ControlePrix";
import { EcartSigne } from "./EcartSigne";
import { useEcritureEcart, useFormatDevise, useFormatNombre } from "./useFormatsControle";

interface Proprietes {
  readonly facteurs: FacteursEcart;
  readonly devise: string;
}

/** Facteurs publiés d'un écart (ADR 0104) : prix convenu et sa source, prix facturé, quantités facturée et reçue, composantes. */
export function FacteursLigne({ facteurs, devise: code }: Proprietes) {
  const { t } = useTranslation();
  const devise = useFormatDevise();
  const nombre = useFormatNombre();
  const ecart = useEcritureEcart();
  const absent = t("controlePrix.aucunPrix");
  const source = facteurs.sourcePrix === null ? absent : t(`controlePrix.source.${facteurs.sourcePrix}`);
  return (
    <dl className="facteurs-ecart">
      <dt>{t("controlePrix.facteurs.prixConvenu")}</dt>
      <dd>{facteurs.prixConvenu === null ? absent : devise(facteurs.prixConvenu, code)}</dd>
      <dt>{t("controlePrix.facteurs.source")}</dt>
      <dd>{source}</dd>
      <dt>{t("controlePrix.facteurs.prixFacture")}</dt>
      <dd>{devise(facteurs.prixFacture, code)}</dd>
      <dt>{t("controlePrix.facteurs.quantiteFacturee")}</dt>
      <dd>{nombre(facteurs.quantiteFacturee)}</dd>
      <dt>{t("controlePrix.facteurs.quantiteRecue")}</dt>
      <dd>{facteurs.quantiteRecue === null ? t("controlePrix.statut.SUSPENDU") : nombre(facteurs.quantiteRecue)}</dd>
      <dt>{t("controlePrix.facteurs.ecartPrix")}</dt>
      <dd><EcartSigne ecriture={ecart(facteurs.ecartPrix, code)} /></dd>
      <dt>{t("controlePrix.facteurs.ecartQuantite")}</dt>
      <dd><EcartSigne ecriture={ecart(facteurs.ecartQuantite, code)} /></dd>
    </dl>
  );
}
