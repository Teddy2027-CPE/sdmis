FROM postgis/postgis:17-3.7
# « install » plutôt que COPY --chmod : COPY garde les ACL du dossier source, qui rendent le fichier illisible.
RUN --mount=type=bind,target=/source \
    install -m 755 /source/init-roles.sh /docker-entrypoint-initdb.d/20-roles.sh
