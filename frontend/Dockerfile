FROM node:24-alpine AS build
WORKDIR /build
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
RUN npm run build

FROM nginx:1.30.9-alpine
# « install » et « chmod » plutôt que COPY : COPY garde les ACL du dossier source, qui rendent les fichiers illisibles.
RUN --mount=type=bind,from=build,source=/build,target=/build \
    rm -r /usr/share/nginx/html \
    && install -d -m 755 /usr/share/nginx/html /etc/nginx/templates \
    && cp -r /build/dist/control-room/browser/. /usr/share/nginx/html/ \
    && chmod -R u=rwX,go=rX /usr/share/nginx/html \
    && install -m 644 /build/nginx.conf.template /etc/nginx/templates/default.conf.template
