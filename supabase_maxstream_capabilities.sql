-- MaxStream Self-Host Capabilities & Branding Migration (Replaces nuvio.tv defaults with MaxStream)
CREATE TABLE IF NOT EXISTS public.maxstream_server_config (
  id TEXT PRIMARY KEY DEFAULT 'default',
  brand_name TEXT NOT NULL DEFAULT 'MaxStream',
  default_catalog_url TEXT NOT NULL DEFAULT 'https://v3-cinemeta.strem.io/manifest.json',
  email_password_auth BOOLEAN NOT NULL DEFAULT true,
  watch_party_enabled BOOLEAN NOT NULL DEFAULT true,
  collections_sync_enabled BOOLEAN NOT NULL DEFAULT true,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE public.maxstream_server_config ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Authenticated users can read maxstream_server_config" ON public.maxstream_server_config;
CREATE POLICY "Authenticated users can read maxstream_server_config"
  ON public.maxstream_server_config FOR SELECT TO authenticated USING (true);
