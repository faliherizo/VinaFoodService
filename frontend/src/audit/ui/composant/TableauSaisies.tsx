import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterListe, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import type { AuteurSaisie, TraceSaisie } from "../../domaine/modele/Saisies";
import { cleNature } from "../../domaine/regle/saisies";

/** Nom de l'auteur, ou ses rôles s'il n'est pas identifiable par le lecteur (aucune donnée personnelle superflue). */
function Auteur({ auteur }: { readonly auteur: AuteurSaisie }) {
  const { t, i18n } = useTranslation();
  if (auteur.nom !== null) return <>{auteur.nom}</>;
  if (auteur.roles.length === 0) return <>{t("audit.saisies.sansRole")}</>;
  return <>{t("audit.saisies.roles", { count: auteur.roles.length, roles: formaterListe(auteur.roles, i18n.language) })}</>;
}

/** Traces de la page, de la plus récente à la plus ancienne ; sous 36 rem, chaque ligne devient une carte libellée (1.4.10). */
export function TableauSaisies({ traces }: { readonly traces: readonly TraceSaisie[] }) {
  const { t, i18n } = useTranslation();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "long", timeStyle: "short" });
  return (
    <table className="tableau-empile tableau-saisies">
      <caption>{t("audit.saisies.legende")}</caption>
      <thead>
        <tr>
          <th scope="col">{t("audit.saisies.colonne.moment")}</th>
          <th scope="col">{t("audit.saisies.colonne.nature")}</th>
          <th scope="col">{t("audit.saisies.colonne.jour")}</th>
          <th scope="col">{t("audit.saisies.colonne.valeur")}</th>
          <th scope="col">{t("audit.saisies.colonne.auteur")}</th>
        </tr>
      </thead>
      <tbody>
        {traces.map((trace) => (
          <tr key={trace.id}>
            <th scope="row">{moment.format(new Date(trace.saisieLe))}</th>
            <td data-libelle={t("audit.saisies.colonne.nature")}>
              {t(`audit.saisies.natures.${cleNature(trace.nature)}`, { defaultValue: trace.nature })}
            </td>
            <td data-libelle={t("audit.saisies.colonne.jour")}>{trace.jour === null ? t("audit.saisies.sansJour") : formaterDateCivile(trace.jour, i18n.language)}</td>
            <td data-libelle={t("audit.saisies.colonne.valeur")}>{trace.valeur === null ? t("audit.saisies.sansValeur") : formaterNombre(trace.valeur, i18n.language)}</td>
            <td data-libelle={t("audit.saisies.colonne.auteur")}><Auteur auteur={trace.auteur} /></td>
          </tr>
        ))}
      </tbody>
    </table>
  );
}
