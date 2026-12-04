import { useTranslation } from "react-i18next";
import type { ReleveLicences } from "../../domaine/modele/Licences";

/** Dernier relevé du tenant (VF-32, CA-8) : jour, utilisateurs actifs, sites actifs ; absent tant qu'aucun relevé n'est pris. */
export function DernierReleve({ releve }: { readonly releve: ReleveLicences | undefined }) {
  const { t, i18n } = useTranslation();
  if (releve === undefined) return null;
  const jour = new Intl.DateTimeFormat(i18n.language, { dateStyle: "long", timeZone: "UTC" });
  const nombre = new Intl.NumberFormat(i18n.language);
  return (
    <section aria-labelledby="titre-dernier-releve">
      <h2 id="titre-dernier-releve">{t("licences.dernier", { jour: jour.format(new Date(`${releve.jour}T00:00:00Z`)) })}</h2>
      <dl>
        <div><dt>{t("licences.colonne.utilisateurs")}</dt><dd>{nombre.format(releve.utilisateursActifs)}</dd></div>
        <div><dt>{t("licences.colonne.sites")}</dt><dd>{nombre.format(releve.sitesActifs)}</dd></div>
      </dl>
    </section>
  );
}
