FROM quay.io/keycloak/keycloak:26.8.4 AS construction
ENV KC_DB=postgres KC_HEALTH_ENABLED=true
# « install » plutôt que COPY --chmod : COPY garde les ACL du dossier source, qui rendent le fichier illisible.
USER root
RUN --mount=type=bind,target=/source \
    install -d -o 1000 -g 0 -m 775 /opt/keycloak/data /opt/keycloak/data/import \
    && install -o 1000 -g 0 -m 644 /source/realm-sdmis.json /opt/keycloak/data/import/realm-sdmis.json \
    && install -m 755 /source/preparer-console.sh /opt/keycloak/bin/preparer-console.sh
USER 1000
RUN /opt/keycloak/bin/kc.sh build

FROM quay.io/keycloak/keycloak:26.8.4
COPY --from=construction /opt/keycloak/ /opt/keycloak/
ENV KC_DB=postgres KC_HEALTH_ENABLED=true
