import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useRejeterLigne } from "../../application/cas-utilisation/useTarification";
import type { LignePrix } from "../../domaine/modele/Tarification";
import { AlerteEcriture } from "../composant/AlerteEcriture";

interface Proprietes {
  readonly listeId: string;
  readonly version: number;
  readonly ligne: LignePrix;
  readonly onFermer: () => void;
}

/** Rejet motivé d'une ligne en quarantaine (VF-03, CA-7) : aucun prix n'est ajouté ; le motif (3 à 200 caractères) est retenu. */
export function ModaleRejet({ listeId, version, ligne, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const rejet = useRejeterLigne(listeId);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    rejet.mutate({ version, saisie: { numero: ligne.numero, motif: valeurDuChamp(donnees, "motif") } }, { onSuccess: onFermer });
  };
  return (
    <ModaleDialogue titre={t("tarification.rejet.titre", { numero: ligne.numero, code: ligne.codeProduit })} onFermer={onFermer}>
      {rejet.isError && <AlerteEcriture erreur={rejet.error} onRechargee={rejet.reset} />}
      <form onSubmit={soumettre} noValidate>
        <ChampFormulaire libelle={t("tarification.rejet.motif")} aide={t("tarification.rejet.aide")} nom="motif" erreur={rejet.error} />
        <button type="submit" className="destructeur" disabled={rejet.isPending}>{t("tarification.rejet.confirmer")}</button>
      </form>
    </ModaleDialogue>
  );
}
