from pathlib import Path
from zipfile import ZipFile
import re

from PIL import Image

ARCHIVE = Path("ebank-figures.zip")
SCREENSHOTS = Path("docs/screenshots")
README = Path("README.md")

CAPTIONS = [
    "Services enregistrés dans Eureka",
    "API des clients dans Swagger",
    "API des comptes dans Swagger",
    "Compte enrichi avec les données du client",
    "Page de connexion Keycloak",
    "Espace client sans demande",
    "Demande de 5 000 MAD sur 24 mois déposée depuis Angular",
    "Récapitulatif avant confirmation Telegram",
    "Les deux canaux dans l’espace client",
    "Annulation sans nouveau dépôt",
    "Deux demandes en attente dans le tableau de bord conseiller",
    "Demande Telegram acceptée",
    "Indicateurs filtrés par période",
    "Notification de décision",
    "Une seule notification affichée",
    "Suivi des demandes depuis Telegram",
    "Liste des clients par le chatbot",
    "Liste des comptes par le chatbot",
    "Ajout de l’application au serveur Discord",
    "Premier échange sur Discord",
    "Clients obtenus par appel d’outil",
]

if not ARCHIVE.is_file():
    raise SystemExit("ebank-figures.zip est absent de la racine du dépôt.")

SCREENSHOTS.mkdir(parents=True, exist_ok=True)
expected = {f"figure-{i:02d}.jpg" for i in range(1, len(CAPTIONS) + 1)}

with ZipFile(ARCHIVE) as zf:
    names = set(zf.namelist())
    if names != expected:
        missing = sorted(expected - names)
        extra = sorted(names - expected)
        raise SystemExit(f"Archive incorrecte. Manquants: {missing}; inattendus: {extra}")
    for name in sorted(expected):
        target = SCREENSHOTS / name
        target.write_bytes(zf.read(name))
        # Vérifie que chaque fichier est une image JPEG valide.
        with Image.open(target) as image:
            image.verify()

readme = README.read_text(encoding="utf-8")
marker = "## Captures du rapport"
start = readme.find(marker)
if start < 0:
    raise SystemExit("Section '## Captures du rapport' introuvable dans README.md.")

next_heading = re.search(r"\n## (?!Captures du rapport\b)", readme[start + len(marker):])
if next_heading:
    end = start + len(marker) + next_heading.start()
    suffix = readme[end:]
else:
    suffix = ""

gallery = [
    "## Captures du rapport",
    "",
    "Les 21 captures ci-dessous sont extraites du rapport de livrable. Chaque figure est affichée séparément à une largeur confortable ; cliquez sur une image pour l’ouvrir à sa résolution complète.",
    "",
]
for index, caption in enumerate(CAPTIONS, start=1):
    filename = f"figure-{index:02d}.jpg"
    relative = f"docs/screenshots/{filename}"
    gallery.extend([
        f"### Figure {index} — {caption}",
        "",
        f"[![Figure {index} — {caption}]({relative})]({relative})",
        "",
    ])

updated = readme[:start].rstrip() + "\n\n" + "\n".join(gallery).rstrip() + "\n" + suffix
README.write_text(updated, encoding="utf-8")
ARCHIVE.unlink()
print(f"Galerie README mise à jour : {len(CAPTIONS)} figures installées.")
print("Archive source supprimée après extraction.")
