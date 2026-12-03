import { useTranslation } from "react-i18next";
import type { Rapport, Rubriques } from "../../domaine/modele/Incident";

/** Les six rubriques du signalement (CT-10.15.04 b), dans l'ordre du contrat. */
export function RubriquesEvenement({ rubriques }: { readonly rubriques: Rubriques }) {
  const { t, i18n } = useTranslation();
  const moment = new Intl.DateTimeFormat(i18n.language, { dateStyle: "short", timeStyle: "short" });
  const date = (iso: string) => moment.format(new Date(iso));
  return (
    <dl>
      <div><dt>{t("incident.rubriques.renseignementsVises")}</dt><dd>{rubriques.renseignementsVises}</dd></div>
      <div><dt>{t("incident.rubriques.circonstances")}</dt><dd>{rubriques.circonstances}</dd></div>
      <div><dt>{t("incident.rubriques.periode")}</dt><dd>{t("incident.rubriques.duAu", { debut: date(rubriques.periodeDebut),
        fin: date(rubriques.periodeFin) })}</dd></div>
      <div><dt>{t("incident.rubriques.priseConnaissance")}</dt><dd>{date(rubriques.priseConnaissance)}</dd></div>
      <div><dt>{t("incident.rubriques.personnes")}</dt><dd>{t("incident.rubriques.dontQuebec", { concernees: rubriques.personnesConcernees,
        quebec: rubriques.personnesAuQuebec })}</dd></div>
      <div><dt>{t("incident.rubriques.mesures")}</dt><dd>{rubriques.mesures}</dd></div>
    </dl>
  );
}

/** Rapport post-événement (CT-10.15.04 c). */
export function RapportEvenement({ rapport }: { readonly rapport: Rapport }) {
  const { t } = useTranslation();
  return (
    <dl>
      <div><dt>{t("incident.rapport.causes")}</dt><dd>{rapport.causes}</dd></div>
      <div><dt>{t("incident.rapport.actions")}</dt><dd>{rapport.actions}</dd></div>
      <div><dt>{t("incident.rapport.mesuresPreventives")}</dt><dd>{rapport.mesuresPreventives}</dd></div>
    </dl>
  );
}
