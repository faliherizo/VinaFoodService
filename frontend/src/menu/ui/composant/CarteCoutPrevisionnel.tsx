import { useTranslation } from "react-i18next";
import { formaterListe } from "../../../commun/domaine/regle/formatsLocaux";
import type { CoutPrevisionnel } from "../../domaine/modele/Composition";

interface Proprietes {
  readonly cout: CoutPrevisionnel;
  readonly noms: ReadonlyMap<string, string>;
}

/** Coût par convive de chaque jour composé. */
function TableauCoutsJours({ cout, montant }: { readonly cout: CoutPrevisionnel; readonly montant: (valeur: number, estPartiel: boolean) => string }) {
  const { t } = useTranslation();
  return (
    <table className="tableau-couts">
      <thead>
        <tr>
          <th scope="col">{t("menu.cout.jour")}</th>
          <th scope="col" className="nombre">{t("menu.cout.coutJour")}</th>
        </tr>
      </thead>
      <tbody>
        {cout.jours.map((jour) => (
          <tr key={jour.jour}>
            <th scope="row">{t("menu.grille.jour", { jour: jour.jour })}</th>
            <td className="nombre">{montant(jour.cout, jour.estPartiel)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}

/**
 * Carte « Coût prévisionnel » (EF-11, ADR 0121, 0204) : coût par convive du cycle et moyenne par jour, la stratégie appliquée et le
 * nombre de repas pondérés par la popularité ou aux parts égales (facteurs, ADR 0104), puis le coût de chaque jour ; un montant
 * partiel est écrit « au moins », et les mets sans coût complet sont nommés (jamais comptés à 0 $ sans le dire).
 */
export function CarteCoutPrevisionnel({ cout, noms }: Proprietes) {
  const { t, i18n } = useTranslation();
  const format = new Intl.NumberFormat(i18n.language, { style: "currency", currency: "CAD" });
  const montant = (valeur: number, estPartiel: boolean) => (estPartiel ? t("menu.cout.auMoins", { montant: format.format(valeur) })
    : format.format(valeur));
  const incomplets = cout.metsIncomplets.map((id) => noms.get(id) ?? t("menu.grille.metsInactif"));
  return (
    <section aria-labelledby="titre-cout-previsionnel">
      <h2 id="titre-cout-previsionnel">{t("menu.cout.titre")}</h2>
      <dl className="synthese-cout">
        <div>
          <dt>{t("menu.cout.cycle")}</dt>
          <dd>{montant(cout.cout, cout.estPartiel)}</dd>
        </div>
        <div>
          <dt>{t("menu.cout.moyenne")}</dt>
          <dd>{montant(cout.moyenneParJour, cout.estPartiel)}</dd>
        </div>
      </dl>
      <p>{t(`menu.cout.regle.${cout.regle}`, { defaultValue: cout.regle })}</p>
      {cout.facteurs.strategie !== cout.regle && <p>{t("menu.cout.strategieRetenue", { strategie: cout.facteurs.strategie })}</p>}
      <p>{t("menu.cout.ponderation", { popularite: cout.facteurs.repasParPopularite, partsEgales: cout.facteurs.repasPartsEgales })}</p>
      {incomplets.length > 0 && <p>{t("menu.cout.incomplets", { mets: formaterListe(incomplets, i18n.language) })}</p>}
      {cout.jours.length > 0 && <TableauCoutsJours cout={cout} montant={montant} />}
    </section>
  );
}
