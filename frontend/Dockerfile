## Stage 1: Build the frontend
FROM node:22 AS builder

## Set the working directory
WORKDIR /app

## Copy package specifications
COPY package*.json ./

## Install relevant dependencies
RUN npm install

## Copy the codebase
COPY . .

## Carry out the build
RUN npm run build

## Stage 2: Copy and serve
FROM node:22-slim

## Set working directory
WORKDIR /app

## Install static web-server
RUN npm install -g http-server

## Copy only dist
COPY --from=builder /app/dist ./dist

## Second stage: Expost and serve
EXPOSE 8080
CMD ["http-server", "dist"]
