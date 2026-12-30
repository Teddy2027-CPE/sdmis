# Page de connexion

Thème Keycloak `sdmis`, basé sur le thème officiel `keycloak.v2` : seuls les couleurs, les textes et le rappel « Mot de passe oublié » changent. Aucune page de Keycloak n'est recopiée, sauf `footer.ftl`, prévu pour ça.

- Textes en français et en anglais : `messages/`. Une apostrophe s'écrit `''`.
- Couleurs : les mêmes que `frontend/src/styles/tokens.css`, à changer aux deux endroits.
- Polices : Atkinson Hyperlegible Next et Bricolage Grotesque, licence SIL Open Font 1.1.
- Langue : le menu est dans `footer.ftl`, il remplace la liste de Keycloak, que le navigateur affiche à son propre style. Une nouvelle langue demande un texte `languageName_<code>` dans chaque fichier de `messages/`.
- Dessin de Lyon : très large exprès, pour que la basilique reste entière sur tous les écrans.
- Champs vides : `form-validation.js` les signale avant l'envoi. Keycloak vérifie toujours de son côté.
