import { useId, useState, type SyntheticEvent } from "react";
import { useTranslation } from "react-i18next";
import { Link } from "react-router";
import { AlerteErreur } from "../../../commun/ui/composant/AlerteErreur";
import { ChampFormulaire, valeurDuChamp } from "../../../commun/ui/composant/ChampFormulaire";
import { ChampSelection } from "../../../commun/ui/composant/ChampSelection";
import { ErreurApi } from "../../../commun/domaine/erreur/ErreursApi";
import { useChargerListe } from "../../application/cas-utilisation/useTarification";
import { TAILLE_MAXIMALE_FICHIER, type References } from "../../domaine/modele/Tarification";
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

/** Le fournisseur rattaché charge pour lui seul (VF-03b) : son fournisseur, l'unique de ses références, est présélectionné. */
function fournisseurPreselectionne(references: References): string {
  return references.perimetre === "FOURNISSEUR" ? references.fournisseurs[0]?.id ?? "" : "";
}

const TROP_VOLUMINEUX = "integration.fichier.trop-volumineux";

interface ProprietesChampFichier {
  readonly erreur: unknown;
  /** Refus constaté avant l'envoi (fichier trop volumineux) ; il prime sur l'erreur du serveur, alors périmée. */
  readonly refusLocal: string | undefined;
}

/**
 * Champ fichier libellé ; le refus du fichier, avant l'envoi (taille) ou par le serveur (taille, encodage, en-tête…), est affiché
 * et relié au champ.
 */
function ChampFichier({ erreur, refusLocal }: ProprietesChampFichier) {
  const { t } = useTranslation();
  const id = useId();
  const code = refusLocal ?? (erreur instanceof ErreurApi ? erreur.erreurDuChamp("fichier") : undefined);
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
 * Envoi du formulaire de chargement. Un fichier de plus de 1 Mio n'est pas envoyé : le serveur le refuserait après l'avoir reçu,
 * sur une connexion de site souvent lente ; le refus est alors constaté localement et la réponse précédente effacée.
 */
function useSoumissionChargement() {
  const chargement = useChargerListe();
  const [refusLocal, setRefusLocal] = useState<string | undefined>(undefined);
  const soumettre = (evenement: SyntheticEvent<HTMLFormElement>) => {
    evenement.preventDefault();
    const donnees = new FormData(evenement.currentTarget);
    const fichier = fichierDe(evenement.currentTarget);
    if (fichier.size > TAILLE_MAXIMALE_FICHIER) {
      chargement.reset();
      setRefusLocal(TROP_VOLUMINEUX);
      return;
    }
    setRefusLocal(undefined);
    chargement.mutate({ fournisseurId: valeurDuChamp(donnees, "fournisseurId"), enVigueurLe: valeurDuChamp(donnees, "enVigueurLe"),
      fichier });
  };
  return { chargement, refusLocal, soumettre };
}

/**
 * Carte « Charger une liste de prix » (VF-03, EF-09) : fournisseur, date d'entrée en vigueur et fichier CSV, contrôlés par le
 * serveur ; le résultat du contrôle est annoncé (`role="status"`) avec un lien vers la liste.
 */
export function CarteChargement({ references }: Proprietes) {
  const { t } = useTranslation();
  const { chargement, refusLocal, soumettre } = useSoumissionChargement();
  const options = references.fournisseurs.map((fournisseur) => ({ valeur: fournisseur.id, libelle: libelleFournisseur(fournisseur) }));
  const resultat = chargement.data;
  return (
    <section aria-labelledby="titre-chargement" className="carte-chargement">
      <h2 id="titre-chargement">{t("tarification.chargement.titre")}</h2>
      <p>{t("tarification.chargement.explication")}</p>
      {chargement.isError && <AlerteErreur erreur={chargement.error} />}
      <form onSubmit={soumettre} noValidate>
        <ChampSelection libelle={t("tarification.chargement.fournisseur")} nom="fournisseurId" options={options}
          optionVide={t("tarification.choisir")} erreur={chargement.error} valeurInitiale={fournisseurPreselectionne(references)} />
        <ChampFormulaire libelle={t("tarification.chargement.enVigueurLe")} nom="enVigueurLe" type="date" erreur={chargement.error} />
        <ChampFichier erreur={chargement.error} refusLocal={refusLocal} />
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
