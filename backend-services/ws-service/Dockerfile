# Stage 1: Build
FROM node:alpine AS builder

WORKDIR /app

COPY package.json package-lock.json* ./

RUN npm install

COPY . .

# Compile to js
RUN npx tsc

# Stage 2: Run
FROM node:alpine

WORKDIR /app

# Only copy necessary output files
COPY --from=builder /app/dist ./dist
COPY package.json ./

# Install only production dependencies (if needed)
RUN npm install --omit=dev

# Run the compiled server.js as ESM
CMD ["node", "dist/server.js"]