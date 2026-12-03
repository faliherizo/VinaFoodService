import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { useDefinirParametresSession } from "../../application/cas-utilisation/useCommandesAcces";
import { useParametresSessionAdministres } from "../../application/cas-utilisation/useLecturesAcces";

/** Minutes saisies ; un champ vide vaut null (délai : refusé par l'API ; durée absolue : celle de la plateforme). */
function minutes(formulaire: FormData, nom: string): number | null {
  const saisie = valeurDuChamp(formulaire, nom).trim();
  return saisie === "" ? null : Number(saisie);
}

/**
 * Fin de session (B.8.3, ST-25, UI-77, VM-02b) : délai d'inactivité du tenant, de 5 à 480 minutes, et durée absolue facultative, de
 * 60 à 1440 minutes. Les deux champs sont toujours envoyés, pour qu'un enregistrement n'efface jamais la durée absolue (ADR 0044).
 */
export function SectionSession() {
  const { t } = useTranslation();
  const parametres = useParametresSessionAdministres();
  const definition = useDefinirParametresSession();
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = new FormData(evenement.currentTarget);
    definition.mutate({ inactiviteMinutes: minutes(formulaire, "inactiviteMinutes"),
      dureeAbsolueMinutes: minutes(formulaire, "dureeAbsolueMinutes") });
  };
  const lus = parametres.data;
  return (
    <section aria-labelledby="titre-session">
      <h2 id="titre-session">{t("identite.session.titre")}</h2>
      <p>{t("identite.session.explication")}</p>
      {parametres.isError && <AlerteErreur erreur={parametres.error} />}
      {lus !== undefined && (
        <form onSubmit={enregistrer} noValidate key={`${String(lus.inactiviteMinutes)}-${String(lus.dureeAbsolueMinutes)}`}>
          {definition.isError && <AlerteErreur erreur={definition.error} />}
          {definition.isSuccess && <p role="status">{t("identite.session.enregistre")}</p>}
          <ChampFormulaire libelle={t("identite.session.inactivite")} nom="inactiviteMinutes" type="number" erreur={definition.error}
            aide={t("identite.session.aide")} valeurInitiale={String(lus.inactiviteMinutes)} />
          <ChampFormulaire libelle={t("identite.session.dureeAbsolue")} nom="dureeAbsolueMinutes" type="number"
            erreur={definition.error} aide={t("identite.session.aideDureeAbsolue")}
            valeurInitiale={lus.dureeAbsolueMinutes === null ? "" : String(lus.dureeAbsolueMinutes)} />
          <button type="submit" disabled={definition.isPending}>{t("identite.session.enregistrer")}</button>
        </form>
      )}
    </section>
  );
}
