import { createRelay } from '../lib/relay.js';

// The HTTP server is exported to Vercel Fluid Compute. Never call listen() here.
export default createRelay(process.env);
