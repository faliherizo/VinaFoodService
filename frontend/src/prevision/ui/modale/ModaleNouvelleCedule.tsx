import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useAjouterCedule } from "../../application/cas-utilisation/useContingents";
import type { Contingent, Site } from "../../domaine/modele/Contingent";

interface Proprietes {
  readonly contingent: Contingent;
  readonly sites: readonly Site[];
  readonly onFermer: () => void;
}

/**
 * Cédule d'un contingent sur un site actif (VF-07a, CA-2, CA-3) : une nouvelle cédule du même site remplace la précédente à
 * partir de sa première arrivée ; se ferme une fois enregistrée.
 */
export function ModaleNouvelleCedule({ contingent, sites, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const ajout = useAjouterCedule(contingent.id);
  const options = sites.filter((site) => site.estActif).map((site) => ({ valeur: site.id, libelle: `${site.code} — ${site.nom}` }));
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    ajout.mutate({ siteId: valeurDuChamp(donnees, "siteId"), joursPresents: valeurDuChamp(donnees, "joursPresents"),
      joursAbsents: valeurDuChamp(donnees, "joursAbsents"), premiereArrivee: valeurDuChamp(donnees, "premiereArrivee") },
    { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("prevision.cedule.titre", { nom: contingent.nom })} onFermer={onFermer}>
      <p>{t("prevision.cedule.explication")}</p>
      {ajout.isError && <AlerteErreur erreur={ajout.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("prevision.cedule.site")} nom="siteId" options={options} optionVide={t("prevision.cedule.choisirSite")}
          erreur={ajout.error} />
        <ChampFormulaire libelle={t("prevision.cedule.joursPresents")} aide={t("prevision.cedule.aideJoursPresents")} nom="joursPresents"
          type="number" erreur={ajout.error} />
        <ChampFormulaire libelle={t("prevision.cedule.joursAbsents")} aide={t("prevision.cedule.aideJoursAbsents")} nom="joursAbsents"
          type="number" erreur={ajout.error} />
        <ChampFormulaire libelle={t("prevision.cedule.premiereArrivee")} nom="premiereArrivee" type="date" erreur={ajout.error} />
        <button type="submit" disabled={ajout.isPending}>{t("prevision.cedule.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
