import { useTranslation } from "react-i18next";
import type { Consommation } from "../../domaine/modele/Budgets";
import { partDu } from "../../domaine/regle/budgets";
import { useFormatDevise } from "./useFormatsControle";
import { useFormatPourcentage } from "./useFormatsBudgets";

/** Budget annuel, réel à ce jour (et sa part du budget, face à la part de l'année écoulée), engagements et comptes à payer. */
export function IndicateursBudgets({ consommation }: { readonly consommation: Consommation }) {
  const { t } = useTranslation();
  const devise = useFormatDevise();
  const pourcentage = useFormatPourcentage();
  const { indicateurs } = consommation;
  const part = partDu(indicateurs.realise, indicateurs.budgetAnnuel);
  const cartes = [
    { cle: "budget", libelle: t("budgets.indicateurs.budget"), valeur: devise(indicateurs.budgetAnnuel, consommation.devise),
      precision: t("budgets.indicateurs.disponible", { montant: devise(indicateurs.disponible, consommation.devise) }) },
    { cle: "realise", libelle: t("budgets.indicateurs.realise"), valeur: devise(indicateurs.realise, consommation.devise),
      precision: t("budgets.indicateurs.part", { budget: pourcentage(part), annee: pourcentage(consommation.partEcoulee) }) },
    { cle: "engage", libelle: t("budgets.indicateurs.engage"), valeur: devise(indicateurs.engage, consommation.devise),
      precision: t("budgets.indicateurs.commandesEnvoyees") },
    { cle: "aPayer", libelle: t("budgets.indicateurs.aPayer"), valeur: devise(indicateurs.aPayer, consommation.devise),
      precision: t("budgets.indicateurs.debours", { montant: devise(indicateurs.debours, consommation.devise) }) },
  ];
  return (
    <ul className="indicateurs" aria-label={t("budgets.indicateurs.libelle")}>
      {cartes.map((carte) => (
        <li key={carte.cle} className="indicateur">
          <span className="indicateur-libelle">{carte.libelle}</span>
          <strong className="indicateur-valeur">{carte.valeur}</strong>
          <span className="indicateur-precision">{carte.precision}</span>
        </li>
      ))}
    </ul>
  );
}
