# Page de connexion

Thème Keycloak `sdmis`, basé sur le thème officiel `keycloak.v2` : seuls les couleurs, les textes et le rappel « Mot de passe oublié » changent. Aucune page de Keycloak n'est recopiée, sauf `footer.ftl`, prévu pour ça.

- Textes en français et en anglais : `messages/`. Une apostrophe s'écrit `''`.
- Thème clair ou sombre : celui de l'appareil, ou celui choisi avec le bouton. Le choix est gardé dans le cookie `sdmis.theme`, posé sur le domaine commun à `qg.` et `auth.` pour suivre dans l'App QG (`frontend/src/app/core/theme/theme.ts`, même calcul que `theme.js`). Les couleurs sont en haut de `sdmis.css`. Celles du thème clair viennent de `frontend/src/styles/tokens.css`, à changer aux deux endroits.
- Téléphone : la page tient sans défilement, le texte passe devant le dessin s'il le faut.
- Polices : Atkinson Hyperlegible Next et Bricolage Grotesque, licence SIL Open Font 1.1.
- Langue : le menu est dans `footer.ftl`, il remplace la liste de Keycloak, que le navigateur affiche à son propre style. Une nouvelle langue demande un texte `languageName_<code>` dans chaque fichier de `messages/`.
- Dessin de Lyon : `lyon-day.svg` le jour, `lyon-night.svg` la nuit. Seules les couleurs changent : tout reste à la même place dans les deux thèmes. Aucun signe religieux : la basilique est dessinée sans croix.
- Champs vides : `form-validation.js` les signale avant l'envoi. Keycloak vérifie toujours de son côté.
