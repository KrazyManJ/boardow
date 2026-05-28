import type { NextApiRequest, NextApiResponse } from 'next';

const BACKEND = process.env.NEXT_PUBLIC_BACKEND_URL || 'http://localhost:8080';

export default async function handler(req: NextApiRequest, res: NextApiResponse) {
  const base = BACKEND.replace(/\/+$/, '');
  const targets = [`${base}/inventory/categories`, `${base}/public/inventory/categories`];
  try {
    const headers: Record<string, string> = {};
    // forward incoming cookies (useful when backend requires session/auth)
    if (req.headers.cookie) headers.cookie = req.headers.cookie;

    let lastErr: any = null;
    for (const t of targets) {
      try {
        const resp = await fetch(t, { headers, credentials: 'include' });
        const text = await resp.text();
        try {
          const json = JSON.parse(text);
          res.status(resp.status).setHeader('Cache-Control', 'public, max-age=3600').json(json);
        } catch (e) {
          res.status(resp.status).setHeader('Content-Type', 'text/plain').send(text);
        }
        return;
      } catch (err: any) {
        lastErr = err;
        // try next
        // eslint-disable-next-line no-console
        console.warn('inventory-categories proxy attempt failed', { target: t, err: err?.message ?? err });
        continue;
      }
    }
    throw lastErr;
  } catch (err: any) {
    // eslint-disable-next-line no-console
    console.error('inventory-categories proxy error', err?.message ?? err);
    res.status(502).send('Bad gateway');
  }
}
