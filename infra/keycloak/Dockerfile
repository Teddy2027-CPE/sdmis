FROM quay.io/keycloak/keycloak:26.8.4 AS build
ENV KC_DB=postgres KC_HEALTH_ENABLED=true
# « install » plutôt que COPY --chmod : COPY garde les ACL du dossier source, qui rendent le fichier illisible.
USER root
RUN --mount=type=bind,target=/source \
    install -d -o 1000 -g 0 -m 775 /opt/keycloak/data /opt/keycloak/data/import \
    && install -o 1000 -g 0 -m 644 /source/realm-sdmis.json /opt/keycloak/data/import/realm-sdmis.json \
    && install -m 755 /source/prepare-console.sh /opt/keycloak/bin/prepare-console.sh \
    && cp -r --no-preserve=all /source/theme/sdmis /opt/keycloak/themes/sdmis \
    && chmod -R u=rwX,go=rX /opt/keycloak/themes/sdmis
USER 1000
RUN /opt/keycloak/bin/kc.sh build

# Poste de développement seulement : ajoute un compte dont le mot de passe est public.
FROM build AS local
USER root
RUN --mount=type=bind,target=/source \
    mv /opt/keycloak/data/import/realm-sdmis.json /opt/keycloak/data/import/sdmis-realm.json \
    && install -o 1000 -g 0 -m 644 /source/local/sdmis-users-0.json /opt/keycloak/data/import/sdmis-users-0.json
USER 1000

FROM quay.io/keycloak/keycloak:26.8.4
COPY --from=build /opt/keycloak/ /opt/keycloak/
ENV KC_DB=postgres KC_HEALTH_ENABLED=true
