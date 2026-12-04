import { useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { formaterDateCivile } from "../../../commun/domaine/regle/formatsLocaux";
import { libelleTraduit } from "../../../commun/domaine/regle/libelleTraduit";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ModaleDialogue } from "../../../commun/ui/composant/ModaleDialogue";
import { useDeclarerFacteur, useFacteurs, useRetirerFacteur } from "../../application/cas-utilisation/usePrevisionPresences";
import type { Facteur, PeriodeSite, TypesPrevision } from "../../domaine/modele/Prevision";
import { libelleType, NATURES, pourcentageSigne, tousLesTypes, typesDeLaNature } from "../../domaine/regle/prevision";
import { ErreurSite } from "../composant/ErreurSite";

interface Proprietes {
  readonly periode: PeriodeSite;
  readonly nomSite: string;
  readonly types: TypesPrevision;
  readonly peutEcrire: boolean;
  readonly onFermer: () => void;
}

interface ProprietesListe {
  readonly facteurs: readonly Facteur[];
  readonly types: TypesPrevision;
  readonly peutEcrire: boolean;
}

function ListeFacteurs({ facteurs, types, peutEcrire }: ProprietesListe) {
  const { t, i18n } = useTranslation();
  const retrait = useRetirerFacteur();
  if (facteurs.length === 0) return <p>{t("previsions.facteurs.aucun")}</p>;
  return (
    <>
      {retrait.isError && <AlerteErreur erreur={retrait.error} />}
      <ul className="liste-actions">
        {facteurs.map((facteur) => {
          const resume = t("previsions.facteurs.resume", { type: libelleType(tousLesTypes(types), facteur.typeId, i18n.language),
            du: formaterDateCivile(facteur.du, i18n.language), au: formaterDateCivile(facteur.au, i18n.language),
            effet: pourcentageSigne(facteur.effetPourcentage, i18n.language), description: facteur.description });
          return (
            <li key={facteur.id}>
              <div className="actions">
                <span>{resume}</span>
                {peutEcrire && (
                  <button type="button" disabled={retrait.isPending} onClick={() => retrait.mutate(facteur.id)}
                    aria-label={t("previsions.facteurs.retirerDe", { resume })}>{t("previsions.facteurs.retirer")}</button>
                )}
              </div>
            </li>
          );
        })}
      </ul>
    </>
  );
}

function FormulaireFacteur({ periode, types }: { readonly periode: PeriodeSite; readonly types: TypesPrevision }) {
  const { t, i18n } = useTranslation();
  const declaration = useDeclarerFacteur();
  const [nature, setNature] = useState<string>("TRAVAUX");
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const formulaire = evenement.currentTarget;
    const donnees = new FormData(formulaire);
    declaration.mutate({ siteId: periode.siteId, nature, typeId: valeurDuChamp(donnees, "typeId"), du: valeurDuChamp(donnees, "du"),
      au: valeurDuChamp(donnees, "au"), effetPourcentage: valeurDuChamp(donnees, "effetPourcentage"),
      description: valeurDuChamp(donnees, "description") }, { onSuccess: () => formulaire.reset() });
  };
  const options = typesDeLaNature(types, nature)
    .map((type) => ({ valeur: type.id, libelle: libelleTraduit(type.libelles, i18n.language, type.code) }));
  return (
    <form onSubmit={soumettre} noValidate aria-labelledby="titre-declaration">
      <h3 id="titre-declaration">{t("previsions.facteurs.declarer")}</h3>
      {declaration.isError && <AlerteErreur erreur={declaration.error} />}
      <ErreurSite erreur={declaration.error} />
      <div className="champ">
        <label htmlFor="nature-facteur">{t("previsions.facteurs.nature")}</label>
        <select id="nature-facteur" value={nature} onChange={(evenement) => setNature(evenement.currentTarget.value)}>
          {NATURES.map((valeur) => <option key={valeur} value={valeur}>{t(`previsions.nature.${valeur}`)}</option>)}
        </select>
      </div>
      <ChampSelection key={nature} libelle={t("previsions.facteurs.type")} nom="typeId" options={options}
        optionVide={t("previsions.facteurs.choisirType")} erreur={declaration.error} />
      <ChampFormulaire libelle={t("previsions.facteurs.du")} nom="du" type="date" valeurInitiale={periode.du} erreur={declaration.error} />
      <ChampFormulaire libelle={t("previsions.facteurs.au")} nom="au" type="date" valeurInitiale={periode.au} erreur={declaration.error} />
      <ChampFormulaire libelle={t("previsions.facteurs.effetPourcentage")} aide={t("previsions.facteurs.aideEffet")}
        nom="effetPourcentage" type="number" erreur={declaration.error} />
      <ChampFormulaire libelle={t("previsions.facteurs.description")} aide={t("previsions.facteurs.aideDescription")}
        nom="description" erreur={declaration.error} />
      <button type="submit" disabled={declaration.isPending}>{t("previsions.facteurs.enregistrer")}</button>
    </form>
  );
}

/** Facteurs du site sur la période (VF-16, CA-3, CA-4) : liste, retrait et déclaration de travaux ou d'événements. */
export function ModaleFacteurs({ periode, nomSite, types, peutEcrire, onFermer }: Proprietes) {
  const { t } = useTranslation();
  const facteurs = useFacteurs(periode);
  return (
    <ModaleDialogue titre={t("previsions.facteurs.titre", { site: nomSite })} onFermer={onFermer}>
      <p>{t("previsions.facteurs.explication")}</p>
      {facteurs.isPending && <p role="status">{t("commun.chargement")}</p>}
      {facteurs.isError && <AlerteErreur erreur={facteurs.error} />}
      {facteurs.isSuccess && <ListeFacteurs facteurs={facteurs.data} types={types} peutEcrire={peutEcrire} />}
      {peutEcrire && <FormulaireFacteur periode={periode} types={types} />}
    </ModaleDialogue>
  );
}
