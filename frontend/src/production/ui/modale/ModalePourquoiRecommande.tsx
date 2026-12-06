import { useTranslation } from "react-i18next";
import { formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import type { FacteurRecommandation, QuantiteRecommandee } from "../../domaine/modele/Recommandation";
import { effetSigne, valeurFacteur } from "../../domaine/regle/recommandation";

interface Proprietes {
  readonly nomMets: string;
  readonly quantite: QuantiteRecommandee;
  readonly onFermer: () => void;
}

function LigneFacteur({ facteur }: { readonly facteur: FacteurRecommandation }) {
  const { t, i18n } = useTranslation();
  return (
    <tr>
      <th scope="row">{t(`production.recommande.source.${facteur.source}`)}</th>
      <td className="nombre">{valeurFacteur(facteur, i18n.language)}</td>
      <td className="nombre">
        {facteur.retenu ? effetSigne(facteur, (valeur) => formaterNombre(valeur, i18n.language)) : t("production.recommande.nonRetenu")}
      </td>
      <td>{t("production.recommande.observations", { count: facteur.observations })}</td>
    </tr>
  );
}

/**
 * « Pourquoi ce chiffre ? » d'une quantité recommandée, depuis « Ma journée » (VF-18, EF-64, ADR 0104) : intervalle, stratégie,
 * repli et facteurs dans l'ordre du calcul, dont les effets s'additionnent en la quantité.
 */
export function ModalePourquoiRecommande({ nomMets, quantite, onFermer }: Proprietes) {
  const { t, i18n } = useTranslation();
  const nombre = (valeur: number) => formaterNombre(valeur, i18n.language);
  return (
    <ModaleDialogue titre={t("production.recommande.pourquoiTitre", { mets: nomMets })} onFermer={onFermer}>
      <p>{t("production.recommande.resume", { mets: nomMets, portions: nombre(quantite.portions), minimum: nombre(quantite.minimum),
        maximum: nombre(quantite.maximum) })}</p>
      <p>{t("production.recommande.strategie", { strategie: t(`production.recommande.strategies.${quantite.strategie}`,
        { defaultValue: quantite.strategie }) })}</p>
      {quantite.repli && <p role="note">{t("production.recommande.repli")}</p>}
      <table>
        <caption>{t("production.recommande.legendeFacteurs")}</caption>
        <thead>
          <tr>
            <th scope="col">{t("production.recommande.facteur")}</th>
            <th scope="col">{t("production.recommande.valeur")}</th>
            <th scope="col">{t("production.recommande.effet")}</th>
            <th scope="col">{t("production.recommande.fondement")}</th>
          </tr>
        </thead>
        <tbody>
          {quantite.facteurs.map((facteur) => <LigneFacteur key={facteur.source} facteur={facteur} />)}
        </tbody>
      </table>
    </ModaleDialogue>
  );
}
