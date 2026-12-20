// The static frontend needs a separately hosted Spring Boot API on Vercel.
const target = process.env.VITE_API_BASE_URL
if (!target || !URL.canParse(target) || new URL(target).protocol !== 'https:' ||
    new URL(target).pathname !== '/api' || new URL(target).origin + '/api' !== target) {
  throw new Error('Set VITE_API_BASE_URL to the public Spring Boot HTTPS origin followed by /api.')
}
