import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { FacteurQuantite, QuantiteRecommandee } from "../../domaine/modele/Quantites";
import { ecartSigne } from "../../domaine/regle/prevision";
import { valeurFacteurQuantite } from "../../domaine/regle/quantites";

interface Proprietes {
  readonly nomMets: string;
  readonly quantite: QuantiteRecommandee;
  readonly onFermer: () => void;
}

function LigneFacteur({ facteur }: { readonly facteur: FacteurQuantite }) {
  const { t, i18n } = useTranslation();
  const effet = facteur.retenu ? ecartSigne(facteur.effet, (valeur) => formaterNombre(valeur, i18n.language)) : t("quantites.nonRetenu");
  return (
    <tr>
      <th scope="row">{t(`quantites.source.${facteur.source}`)}</th>
      <td className="nombre">{valeurFacteurQuantite(facteur, i18n.language)}</td>
      <td className="nombre">{effet}</td>
      <td>{t(`quantites.fondement.${facteur.source}`, { count: facteur.observations })}</td>
    </tr>
  );
}

/**
 * « Pourquoi ce chiffre ? » d'une quantité (VF-18, EF-64, ADR 0104) : intervalle, stratégie, repli éventuel et facteurs dans
 * l'ordre du calcul ; les effets retenus s'additionnent en la quantité recommandée.
 */
export function ModalePourquoiQuantite({ nomMets, quantite, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const nombre = (valeur: number) => formaterNombre(valeur, i18n.language);
  return (
    <ModaleDialogue titre={t("quantites.pourquoiTitre", { mets: nomMets })} onFermer={onFermer}>
      <p>{t("quantites.pourquoiResume", { mets: nomMets, portions: nombre(quantite.portions), minimum: nombre(quantite.minimum),
        maximum: nombre(quantite.maximum) })}</p>
      <p>{t("quantites.strategieLigne", { strategie: t(`quantites.strategie.${quantite.strategie}`, { defaultValue: quantite.strategie }) })}</p>
      {quantite.repli && <p role="note">{t("quantites.repli")}</p>}
      <table>
        <caption>{t("quantites.facteurs.legende")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("quantites.facteurs.facteur")}</th>
            <th scope="col">{t("quantites.facteurs.valeur")}</th>
            <th scope="col">{t("quantites.facteurs.effet")}</th>
            <th scope="col">{t("quantites.facteurs.fondement")}</th>
          </tr>
        </thead>
        <tbody>
          {quantite.facteurs.map((facteur) => <LigneFacteur key={facteur.source} facteur={facteur} />)}
        </tbody>
      </table>
    </ModaleDialogue>
  );
}
