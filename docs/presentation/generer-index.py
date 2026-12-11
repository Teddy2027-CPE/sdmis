"""Assemble les slides de `slides/` en une seule page `index.html`.

Usage : python3 generer-index.py   (depuis ce dossier)

Navigation dans la page : flèches gauche/droite, touche N pour afficher les notes de l'oral.
"""
import json
from pathlib import Path

ici = Path(__file__).parent
deck = json.loads((ici / "deck.json").read_text(encoding="utf-8"))
polices = "\n".join(
    f'<link rel="stylesheet" href="{f["href"]}">' for f in deck["faces"].values()
)
slides = "\n".join(
    (ici / "slides" / f"{nom}.html").read_text(encoding="utf-8").replace(
        "../assets/", "assets/"
    )
    for nom in deck["order"]
)

page = f"""<!DOCTYPE html>
<html lang="fr">
<head>
<meta charset="utf-8">
<title>{deck["title"]}</title>
{polices}
<link rel="stylesheet" href="deck.css">
<style>
  html, body {{ margin: 0; height: 100%; background: #222; overflow: hidden; }}
  #scene {{ position: absolute; left: 50%; top: 50%; width: 1920px; height: 1080px; transform-origin: center; }}
  #scene > section {{ position: absolute; inset: 0; width: 1920px; height: 1080px; overflow: hidden; display: none; }}
  #scene > section.actif {{ display: flex; }}
  #scene > section:not(.std).actif {{ display: block; }}
  #scene > section > aside {{ display: none; }}
  #notes {{ display: none; position: fixed; left: 0; right: 0; bottom: 0; max-height: 40%; overflow: auto;
           background: #fff; color: #222; font: 16px/1.45 Arial, sans-serif; padding: 12px 20px; white-space: pre-wrap; }}
  body.avec-notes #notes {{ display: block; }}
  #pos {{ position: fixed; right: 12px; top: 8px; color: #aaa; font: 13px Arial, sans-serif; }}
</style>
</head>
<body>
<div id="scene">
{slides}
</div>
<div id="notes"></div>
<div id="pos"></div>
<script>
  const s = [...document.querySelectorAll('#scene > section')];
  let i = Math.max(0, s.findIndex(x => '#' + x.id === location.hash));
  function voir() {{
    s.forEach((x, k) => x.classList.toggle('actif', k === i));
    document.getElementById('scene').style.counterReset = 'page ' + i;
    const a = s[i].querySelector(':scope > aside');
    document.getElementById('notes').textContent = a ? a.textContent.trim() : '';
    document.getElementById('pos').textContent = (i + 1) + ' / ' + s.length + '  (N : notes)';
    history.replaceState(null, '', '#' + s[i].id);
  }}
  function ajuster() {{
    const k = Math.min(innerWidth / 1920, innerHeight / 1080);
    document.getElementById('scene').style.transform = `translate(-50%, -50%) scale(${{k}})`;
  }}
  addEventListener('keydown', e => {{
    if (['ArrowRight', 'PageDown', ' '].includes(e.key)) i = Math.min(i + 1, s.length - 1);
    else if (['ArrowLeft', 'PageUp'].includes(e.key)) i = Math.max(i - 1, 0);
    else if (e.key === 'n' || e.key === 'N') document.body.classList.toggle('avec-notes');
    else return;
    voir();
  }});
  addEventListener('resize', ajuster);
  ajuster(); voir();
</script>
</body>
</html>
"""
(ici / "index.html").write_text(page, encoding="utf-8")
print(f"index.html : {len(deck['order'])} slides")
