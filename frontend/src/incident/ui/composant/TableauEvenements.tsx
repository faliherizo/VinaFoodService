import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import type { EvenementSecurite } from "../../domaine/modele/Incident";

/** Registre des événements de sécurité, du plus récent au plus ancien. */
export function TableauEvenements({ evenements }: { readonly evenements: readonly EvenementSecurite[] }) {
  const { t, i18n } = useTranslation();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "short" });
  return (
    <table>
      <caption>{t("incident.registre.tableau")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("incident.registre.signaleLe")}</th>
          <th scope="col">{t("incident.registre.nature")}</th>
          <th scope="col">{t("incident.registre.acteur")}</th>
          <th scope="col">{t("incident.registre.personnes")}</th>
          <th scope="col">{t("incident.registre.statut")}</th>
        </tr>
      </thead>
      <tbody>
        {evenements.map((evenement) => (
          <tr key={evenement.id}>
            <th scope="row"><Link to={`/administration/securite/${evenement.id}`}>{moment.format(new Date(evenement.signaleLe))}</Link></th>
            <td>{t(`incident.natures.${evenement.nature}`)}</td>
            <td>{evenement.acteurEnCause}</td>
            <td>{evenement.rubriques.personnesConcernees}</td>
            <td>{t(`incident.statuts.${evenement.statut}`)}</td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
