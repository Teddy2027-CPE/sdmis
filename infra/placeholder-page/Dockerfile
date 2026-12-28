FROM nginx:1.30.9-alpine
# « install » plutôt que COPY --chmod : COPY garde les ACL du dossier source, qui rendent le fichier illisible.
RUN --mount=type=bind,target=/source \
    install -m 644 /source/index.html /usr/share/nginx/html/index.html
