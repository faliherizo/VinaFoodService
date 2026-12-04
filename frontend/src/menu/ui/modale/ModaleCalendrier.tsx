import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile, formaterListe, formaterNombre } from "../../../commun/domaine/regle/formatsLocaux";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useCalendrier } from "../../application/cas-utilisation/useCycles";
import { useJourneesThematiques } from "../../application/cas-utilisation/useReferencesMenu";
import type { CycleResume, JourCalendrier, JourneeThematique } from "../../domaine/modele/Cycle";
import { decalerDate, JOURS_AFFICHES, libelleJournee } from "../../domaine/regle/calendrier";

interface Proprietes {
  readonly cycle: CycleResume;
  readonly onFermer: () => void;
}

function LigneJour({ jour, journees }: { readonly jour: JourCalendrier; readonly journees: readonly JourneeThematique[] }) {
  const { t, i18n } = useTranslation();
  return (
    <tr>
      <th scope="row">{formaterDateCivile(jour.date, i18n.language)}</th>
      <td>{jour.jourCycle === null ? t("menu.calendrier.avantDebut") : t("menu.exceptions.jourN", { jour: jour.jourCycle })}</td>
      <td>{jour.journeeThematiqueId === null ? t("menu.calendrier.aucuneException")
        : libelleJournee(journees, jour.journeeThematiqueId, i18n.language)}</td>
      <td>{jour.contingents.length === 0 ? t("menu.calendrier.aucunContingent")
        : formaterListe(jour.contingents.map((contingent) => t("menu.calendrier.contingent",
          { nom: contingent.nom, effectif: formaterNombre(contingent.effectif, i18n.language) })), i18n.language)}</td>
      <td>{formaterNombre(jour.effectifPrevu, i18n.language)}</td>
    </tr>
  );
}

function TableauCalendrier({ cycle, du }: { readonly cycle: CycleResume; readonly du: string }) {
  const { t, i18n } = useTranslation();
  const calendrier = useCalendrier(cycle.id, du, decalerDate(du, JOURS_AFFICHES - 1));
  const journees = useJourneesThematiques().data ?? [];
  if (calendrier.isPending) return <p role="status">{t("commun.chargement")}</p>;
  if (calendrier.isError) return <AlerteErreur erreur={calendrier.error} />;
  return (
    <table>
      <caption>{t("menu.calendrier.legende", { du: formaterDateCivile(du, i18n.language), count: JOURS_AFFICHES })}</caption>
      <thead>
        <tr>
          <th scope="col">{t("menu.calendrier.date")}</th>
          <th scope="col">{t("menu.calendrier.jourCycle")}</th>
          <th scope="col">{t("menu.calendrier.exception")}</th>
          <th scope="col">{t("menu.calendrier.contingents")}</th>
          <th scope="col">{t("menu.calendrier.effectif")}</th>
        </tr>
      </thead>
      <tbody>{calendrier.data.map((jour) => <LigneJour key={jour.date} jour={jour} journees={journees} />)}</tbody>
    </table>
  );
}

/** Calendrier du cycle (VF-07b, CA-10) : 28 jours à partir de la date choisie, par défaut le premier jour du cycle. */
export function ModaleCalendrier({ cycle, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const [du, setDu] = useState(cycle.debut);
  const afficher = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const choisi = valeurDuChamp(new FormData(evenement.currentTarget), "du");
    if (choisi !== "") setDu(choisi);
  };
  return (
    <ModaleDialogue titre={t("menu.calendrier.titre", { nom: cycle.nom })} onFermer={onFermer}>
      <form onSubmit={afficher} noValidate>
        <ChampFormulaire libelle={t("menu.calendrier.du")} nom="du" type="date" valeurInitiale={du} erreur={null} />
        <button type="submit">{t("menu.calendrier.afficher")}</button>
      </form>
      <TableauCalendrier cycle={cycle} du={du} />
    </ModaleDialogue>
  );
}
