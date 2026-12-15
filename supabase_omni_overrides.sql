-- Run once in Supabase SQL Editor: https://supabase.com/dashboard/project/ypdlhmvuotptyjiredjl/sql/new
CREATE TABLE IF NOT EXISTS public.omni_source_overrides (
  source_key TEXT PRIMARY KEY,
  repo_url TEXT,
  display_alias TEXT,
  tags TEXT,
  icon_url TEXT,
  enabled BOOLEAN NOT NULL DEFAULT true,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

ALTER TABLE public.omni_source_overrides ADD COLUMN IF NOT EXISTS repo_url TEXT;
ALTER TABLE public.omni_source_overrides ADD COLUMN IF NOT EXISTS icon_url TEXT;

ALTER TABLE public.omni_source_overrides ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Anyone authenticated can read omni overrides" ON public.omni_source_overrides;
CREATE POLICY "Anyone authenticated can read omni overrides"
  ON public.omni_source_overrides FOR SELECT
  TO authenticated USING (true);
