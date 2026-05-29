import type { NextApiRequest, NextApiResponse } from 'next';

export default async function handler(req: NextApiRequest, res: NextApiResponse) {
  const url = Array.isArray(req.query.url) ? req.query.url[0] : req.query.url;
  if (!url || typeof url !== 'string') {
    res.status(400).send('Missing url parameter');
    return;
  }

  try {
    // Normalize protocol-relative URLs (e.g. //cf.geekdo-images.com/...) by assuming https
    let fetchUrl = url;
    if (fetchUrl.startsWith('//')) fetchUrl = 'https:' + fetchUrl;
    else if (!/^https?:\/\//i.test(fetchUrl)) fetchUrl = 'https://' + fetchUrl;

    // Fetch the remote image server-side to avoid CORS / hotlink protection issues
    // Use a common browser UA and include an allowed referer (BoardGameGeek) to bypass simple hotlink protections
    const browserUA = 'Mozilla/5.0 (Macintosh; Intel Mac OS X 10_15_7) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/114.0.0.0 Safari/537.36';
    const resp = await fetch(fetchUrl, {
      headers: {
        'User-Agent': browserUA,
        'Accept': 'image/avif,image/webp,image/apng,image/*,*/*;q=0.8',
        'Referer': 'https://boardgamegeek.com',
      },
    });

    if (!resp.ok) {
      const text = await resp.text().catch(() => '');
      // Log details for debugging
      // eslint-disable-next-line no-console
      console.warn('image-proxy fetch failed', { fetchUrl, status: resp.status, contentType: resp.headers.get('content-type'), bodyPreview: text.slice?.(0, 200) ?? text });
      res.status(resp.status).setHeader('content-type', 'text/plain').send(text || `Failed to fetch image: ${resp.status}`);
      return;
    }

    const contentType = resp.headers.get('content-type') || 'application/octet-stream';
    const cacheControl = resp.headers.get('cache-control') || 'public, max-age=3600';
    res.setHeader('Content-Type', contentType);
    res.setHeader('Cache-Control', cacheControl);

    const arrayBuffer = await resp.arrayBuffer();
    const buffer = Buffer.from(arrayBuffer);
    res.status(200).send(buffer);
  } catch (err: any) {
    // eslint-disable-next-line no-console
    console.error('image-proxy error', err?.message ?? err);
    res.status(502).send('Bad gateway');
  }
}
