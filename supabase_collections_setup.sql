-- Default Collections Template & Auto-Seeding for MaxStream
CREATE TABLE IF NOT EXISTS public.default_collections_template (
  id TEXT PRIMARY KEY DEFAULT 'default',
  collections_json JSONB NOT NULL,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE public.default_collections_template ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Authenticated users can read default_collections_template" ON public.default_collections_template;
CREATE POLICY "Authenticated users can read default_collections_template"
  ON public.default_collections_template FOR SELECT TO authenticated USING (true);
