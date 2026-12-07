"""Résumé de la couverture JaCoCo (T10.3), affiché sur la page du build GitHub Actions.

Lit target/site/jacoco/jacoco.csv et écrit un tableau Markdown (couverture des lignes par
paquet) dans le fichier $GITHUB_STEP_SUMMARY.
"""
import csv
import os
from collections import defaultdict

RAPPORT = "target/site/jacoco/jacoco.csv"
PREFIXE = "ma.projet.maisonconnectee"


def pourcentage(couvertes, manquees):
    total = couvertes + manquees
    return 100.0 * couvertes / total if total else 0.0


def main():
    sortie = os.environ.get("GITHUB_STEP_SUMMARY")
    if not os.path.exists(RAPPORT):
        texte = "## Couverture des tests\n\nAucun rapport JaCoCo (les tests n'ont pas tourné).\n"
    else:
        lignes = defaultdict(lambda: [0, 0])  # paquet -> [couvertes, manquées]
        branches = [0, 0]
        with open(RAPPORT, encoding="utf-8") as fichier:
            for ligne in csv.DictReader(fichier):
                paquet = ligne["PACKAGE"].replace(PREFIXE, "") or "."
                lignes[paquet][0] += int(ligne["LINE_COVERED"])
                lignes[paquet][1] += int(ligne["LINE_MISSED"])
                branches[0] += int(ligne["BRANCH_COVERED"])
                branches[1] += int(ligne["BRANCH_MISSED"])
        couvertes = sum(v[0] for v in lignes.values())
        manquees = sum(v[1] for v in lignes.values())
        texte = "## Couverture des tests (JaCoCo)\n\n"
        texte += f"**Lignes : {pourcentage(couvertes, manquees):.1f} %** — "
        texte += f"branches : {pourcentage(*branches):.1f} %\n\n"
        texte += "| Paquet | Lignes couvertes |\n|---|---:|\n"
        for paquet, (c, m) in sorted(lignes.items()):
            texte += f"| `{paquet}` | {pourcentage(c, m):.1f} % ({c}/{c + m}) |\n"
        texte += "\nLe rapport détaillé (HTML) est dans l'artefact **rapport-couverture**.\n"
    if sortie:
        with open(sortie, "a", encoding="utf-8") as fichier:
            fichier.write(texte)
    print(texte)


if __name__ == "__main__":
    main()
