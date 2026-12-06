import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { PriseResume, Reference } from "../../domaine/modele/Inventaire";
import { formaterInstant } from "../../domaine/regle/quantites";
import { libelleReference } from "../../domaine/regle/references";

interface Proprietes {
  readonly prises: readonly PriseResume[];
  readonly periodicites: readonly Reference[];
  readonly siteId: string;
}

function Ligne({ prise, periodicites, siteId }: { readonly prise: PriseResume; readonly periodicites: readonly Reference[]; readonly siteId: string }) {
  const { t, i18n } = useTranslation();
  const periodicite = libelleReference(periodicites, prise.periodiciteId, i18n.language);
  return (
    <tr>
      <th scope="row">
        <Link to={`/site/prises-inventaire/${encodeURIComponent(prise.id)}?site=${encodeURIComponent(siteId)}`}>
          {t("inventaire.prises.lien", { periodicite, instant: formaterInstant(prise.commenceeLe, i18n.language) })}
        </Link>
      </th>
      <td data-libelle={t("inventaire.prises.etat")}>{t(`inventaire.etat.${prise.etat}`)}</td>
      <td data-libelle={t("inventaire.prises.par")}>{prise.commenceePar ?? t("inventaire.auteurInconnu")}</td>
      <td data-libelle={t("inventaire.prises.terminee")}>{prise.termineeLe === null ? "—" : formaterInstant(prise.termineeLe, i18n.language)}</td>
      <td className="nombre" data-libelle={t("inventaire.prises.comptes")}>
        {t("inventaire.prises.progression", { comptees: prise.comptees, total: prise.aCompter })}
      </td>
    </tr>
  );
}

/** Historique des prises d'inventaire du site (EF-32), de la plus récente à la plus ancienne. */
export function TableauPrises({ prises, periodicites, siteId }: Proprietes) {
  const { t } = useTranslation();
  return (
    <table className="tableau-empile tableau-inventaire">
      <caption>{t("inventaire.prises.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("inventaire.prises.prise")}</th>
          <th scope="col">{t("inventaire.prises.etat")}</th>
          <th scope="col">{t("inventaire.prises.par")}</th>
          <th scope="col">{t("inventaire.prises.terminee")}</th>
          <th scope="col" className="nombre">{t("inventaire.prises.comptes")}</th>
        </tr>
      </thead>
      <tbody>{prises.map((prise) => <Ligne key={prise.id} prise={prise} periodicites={periodicites} siteId={siteId} />)}</tbody>
    </table>
  );
}
