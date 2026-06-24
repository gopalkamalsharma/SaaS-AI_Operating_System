FROM node:20-alpine AS base

# 1. Install dependencies only when needed
WORKDIR /app
COPY package.json ./
RUN npm install

# 2. Rebuild the source code only when needed
COPY . .
# Disable Next.js telemetry collection during build execution
ENV NEXT_TELEMETRY_DISABLED=1
RUN npm run build

# 3. Production image runner execution layer
FROM base AS runner
WORKDIR /app
ENV NODE_ENV=production

# Expose the native Next.js server port
EXPOSE 3000
ENV PORT=3000
ENV HOSTNAME="0.0.0.0"

CMD ["npm", "start"]