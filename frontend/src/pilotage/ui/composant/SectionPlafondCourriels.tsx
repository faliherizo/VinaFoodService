import { useId, useState, type SyntheticEvent } from "react";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { useFixerPlafondCourriels, usePlafondCourriels } from "../../application/cas-utilisation/useCanalAvis";
import type { PlafondCourriels } from "../../domaine/modele/Alerte";
import { plafondSaisi } from "../../domaine/regle/canalAvis";
import type { FormatsAlertes } from "./useFormatsAlertes";

interface ProprietesFormulaire {
  readonly plafond: PlafondCourriels;
  readonly formats: FormatsAlertes;
  /** Fixation tenue par la section : son verdict survit au formulaire remonté à la valeur enregistrée. */
  readonly fixation: ReturnType<typeof useFixerPlafondCourriels>;
}

/** Saisie du plafond, remontée à chaque valeur enregistrée pour repartir de celle-ci. */
function Formulaire({ plafond, formats, fixation }: ProprietesFormulaire) {
  const { t } = formats;
  const id = useId();
  const [valeur, setValeur] = useState(String(plafond.plafondQuotidien));
  const [erreur, setErreur] = useState<string | null>(null);
  const enregistrer = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const saisi = plafondSaisi(valeur, plafond);
    if (typeof saisi === "string") {
      setErreur(saisi);
      return;
    }
    setErreur(null);
    fixation.mutate(saisi);
  };
  const decrite = [`${id}-aide`, erreur === null ? null : `${id}-erreur`].filter(Boolean).join(" ");
  return (
    <form onSubmit={enregistrer} noValidate>
      <div className="champ">
        <label htmlFor={id}>{t("pilotage.alertes.courriel.plafondTenant.libelle")}</label>
        <p id={`${id}-aide`}>{t("pilotage.alertes.courriel.plafondTenant.bornes", { minimum: plafond.minimum, maximum: plafond.maximum })}</p>
        <input id={id} name="plafondQuotidien" type="number" inputMode="numeric" min={plafond.minimum} max={plafond.maximum} value={valeur}
          aria-invalid={erreur !== null} aria-describedby={decrite}
          onChange={(evenement) => { setValeur(evenement.currentTarget.value); setErreur(null); fixation.reset(); }} />
        {erreur !== null && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${erreur}`)}</p>}
      </div>
      {fixation.error !== null && <AlerteErreur erreur={fixation.error} />}
      <p role="status" aria-live="polite">{fixation.isSuccess ? t("pilotage.alertes.courriel.plafondTenant.enregistre") : ""}</p>
      <div className="actions">
        <button type="submit" className="principal" disabled={fixation.isPending}>{t("pilotage.alertes.courriel.plafondTenant.enregistrer")}</button>
      </div>
    </form>
  );
}

/** Plafond quotidien des courriels d'avis par personne (VF-59, ADR 0186), réglé par qui configure les alertes. */
export function SectionPlafondCourriels({ formats }: { readonly formats: FormatsAlertes }) {
  const { t } = formats;
  const lecture = usePlafondCourriels();
  const fixation = useFixerPlafondCourriels();
  return (
    <section aria-labelledby="titre-plafond-courriels" aria-busy={lecture.isPending} className="reglages-alertes">
      <h2 id="titre-plafond-courriels">{t("pilotage.alertes.courriel.plafondTenant.titre")}</h2>
      <p>{t("pilotage.alertes.courriel.plafondTenant.explication")}</p>
      {lecture.isPending && <p role="status">{t("commun.chargement")}</p>}
      {lecture.isError && <AlerteErreur erreur={lecture.error} />}
      {lecture.data !== undefined && <Formulaire key={lecture.data.plafondQuotidien} plafond={lecture.data} formats={formats}
        fixation={fixation} />}
    </section>
  );
}
