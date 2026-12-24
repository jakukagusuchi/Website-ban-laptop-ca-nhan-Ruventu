import { after } from 'node:test';
import { fileURLToPath } from 'node:url';
import { createServer } from 'vite';

export function useViteModules({ apiUrl = '' } = {}) {
  let vite;

  after(async () => { await (await vite)?.close(); });

  return async path => {
    vite ??= createServer({
      root: fileURLToPath(new URL('../../', import.meta.url)),
      configFile: false,
      envDir: false,
      define: { 'import.meta.env.VITE_RUVENTU_API_URL': JSON.stringify(typeof apiUrl === 'function' ? apiUrl() : apiUrl) },
      optimizeDeps: { noDiscovery: true, include: [] },
      server: { middlewareMode: true, ws: false },
      appType: 'custom',
    });
    return (await vite).ssrLoadModule(path);
  };
}
