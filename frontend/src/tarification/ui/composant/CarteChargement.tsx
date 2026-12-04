import { useId, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { useChargerListe } from "../../application/cas-utilisation/useTarification";
import type { References } from "../../domaine/modele/Tarification";
import { libelleFournisseur } from "../../domaine/regle/formatage";

interface Proprietes {
  readonly references: References;
}

/**
 * Fichier choisi, lu sur le champ lui-même (sa liste `files`) plutôt que dans le `FormData` ; aucun : un contenu vide, que le
 * serveur refuse en nommant le champ « fichier ».
 */
function fichierDe(formulaire: HTMLFormElement): Blob {
  const champ = formulaire.elements.namedItem("fichier") as HTMLInputElement;
  return champ.files?.item(0) ?? new Blob([]);
}

/** Champ fichier libellé ; le refus du fichier par le serveur (taille, encodage, en-tête…) est affiché et relié au champ. */
function ChampFichier({ erreur }: { readonly erreur: unknown }) {
  const { t } = useTranslation();
  const id = useId();
  const code = erreur instanceof ErreurApi ? erreur.erreurDuChamp("fichier") : undefined;
  return (
    <div className="champ">
      <label htmlFor={id}>{t("tarification.chargement.fichier")}</label>
      <p id={`${id}-aide`}>{t("tarification.chargement.aideFichier")}</p>
      <input id={id} name="fichier" type="file" accept=".csv,text/csv" aria-invalid={code !== undefined}
        aria-describedby={code === undefined ? `${id}-aide` : `${id}-aide ${id}-erreur`} />
      {code !== undefined && <p id={`${id}-erreur`} className="erreur-champ">{t(`commun.erreur.${code}`)}</p>}
    </div>
  );
}

/**
 * Carte « Charger une liste de prix » (VF-03, EF-09) : fournisseur, date d'entrée en vigueur et fichier CSV, contrôlés par le
 * serveur ; le résultat du contrôle est annoncé (`role="status"`) avec un lien vers la liste.
 */
export function CarteChargement({ references }: Proprietes) {
  const { t } = useTranslation();
  const chargement = useChargerListe();
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    chargement.mutate({ fournisseurId: valeurDuChamp(donnees, "fournisseurId"), enVigueurLe: valeurDuChamp(donnees, "enVigueurLe"),
      fichier: fichierDe(evenement.currentTarget) });
  };
  const options = references.fournisseurs.map((fournisseur) => ({ valeur: fournisseur.id, libelle: libelleFournisseur(fournisseur) }));
  const resultat = chargement.data;
  return (
    <section aria-labelledby="titre-chargement" className="carte-chargement">
      <h2 id="titre-chargement">{t("tarification.chargement.titre")}</h2>
      <p>{t("tarification.chargement.explication")}</p>
      {chargement.isError && <AlerteErreur erreur={chargement.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("tarification.chargement.fournisseur")} nom="fournisseurId" options={options}
          optionVide={t("tarification.choisir")} erreur={chargement.error} />
        <ChampFormulaire libelle={t("tarification.chargement.enVigueurLe")} nom="enVigueurLe" type="date" erreur={chargement.error} />
        <ChampFichier erreur={chargement.error} />
        <div className="actions">
          <button type="submit" disabled={chargement.isPending}>{t("tarification.chargement.charger")}</button>
        </div>
      </form>
      <div role="status" aria-live="polite">
        {chargement.isPending && <p>{t("tarification.chargement.enCours")}</p>}
        {resultat !== undefined && (
          <p>
            {t(`tarification.chargement.resultat.${resultat.etat}`, { lignes: resultat.nombreLignes,
              quarantaine: resultat.enQuarantaine, erreurs: resultat.enErreur })}{" "}
            <Link to={`/approvisionnement/prix/listes/${encodeURIComponent(resultat.id)}`}>{t("tarification.listes.consulter")}</Link>
          </p>
        )}
      </div>
    </section>
  );
}
