# syntax=docker/dockerfile:1
# Frontend Angular : build de production, servi en fichiers statiques par nginx.
FROM node:24-alpine AS build
WORKDIR /app
COPY package.json package-lock.json ./
RUN --mount=type=cache,target=/root/.npm npm ci
COPY . .
RUN npx ng build

FROM nginx:1-alpine
COPY nginx.conf /etc/nginx/conf.d/default.conf
COPY --chmod=755 config-api.sh /docker-entrypoint.d/40-config-api.sh
COPY --from=build /app/dist/jobtrack-frontend/browser /usr/share/nginx/html
