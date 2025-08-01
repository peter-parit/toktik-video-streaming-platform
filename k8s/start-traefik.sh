#!/bin/bash

set -e

kubectl create namespace traefik --dry-run=client -o yaml | kubectl apply -f -

helm repo add traefik https://traefik.github.io/charts
helm repo update

# traefik-1
helm install traefik-1 traefik/traefik \
  --namespace traefik-1 --create-namespace \
  --set service.type=LoadBalancer \
  --set ingressClass.enabled=true \
  --set ingressClass.name=traefik-1 \
  --set ports.web.port=80

# traefik-2
helm install traefik-2 traefik/traefik \
  --namespace traefik-2 --create-namespace \
  --set service.type=LoadBalancer \
  --set ingressClass.enabled=true \
  --set ingressClass.name=traefik-2 \
  --set ports.web.port=80
