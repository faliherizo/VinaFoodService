import type { SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useInscrirePartenaire } from "../../application/cas-utilisation/usePartenaires";
import { NATURES_PARTENAIRE, type NaturePartenaire } from "../../domaine/modele/Partenaire";
import { normaliserCode } from "../../domaine/regle/normaliserCode";

interface Proprietes {
  /** Nature proposée à l'ouverture : celle de la liste affichée. */
  readonly nature: NaturePartenaire;
  readonly onFermer: () => void;
}

/** Inscription d'une organisation partenaire (VF-01b, CA-1) ; la modale se ferme une fois l'organisation inscrite. */
export function ModaleNouveauPartenaire({ nature, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const inscription = useInscrirePartenaire();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    inscription.mutate({ code: normaliserCode(valeurDuChamp(donnees, "code")), nom: valeurDuChamp(donnees, "nom"),
      nature: valeurDuChamp(donnees, "nature"), numeroExterne: valeurDuChamp(donnees, "numeroExterne") }, { onSuccess: onFermer });
  };
  const natures = NATURES_PARTENAIRE.map((valeur) => ({ valeur, libelle: t(`organisation.partenaires.nature.${valeur}`) }));
  return (
    <ModaleDialogue titre={t("organisation.partenaires.creation.titre")} onFermer={onFermer}>
      {inscription.isError && <AlerteErreur erreur={inscription.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("organisation.partenaires.creation.nature")} nom="nature" options={natures} valeurInitiale={nature}
          aide={t("organisation.partenaires.creation.aideNature")} erreur={inscription.error} />
        <ChampFormulaire libelle={t("organisation.champ.code")} aide={t("organisation.champ.aideCode")} nom="code" erreur={inscription.error} />
        <ChampFormulaire libelle={t("organisation.champ.nom")} nom="nom" erreur={inscription.error} />
        <ChampFormulaire libelle={t("organisation.partenaires.creation.numero")} aide={t("organisation.partenaires.creation.aideNumero")}
          nom="numeroExterne" erreur={inscription.error} />
        <button type="submit" disabled={inscription.isPending}>{t("organisation.partenaires.creation.enregistrer")}</button>
      </form>
    </ModaleDialogue>
  );
}
