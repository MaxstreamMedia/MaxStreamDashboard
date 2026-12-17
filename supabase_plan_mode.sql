ALTER TABLE public.user_entitlements
  ADD COLUMN IF NOT EXISTS addon_mode TEXT NOT NULL DEFAULT 'plan';

DO $$
BEGIN
  IF NOT EXISTS (
    SELECT 1 FROM pg_constraint WHERE conname = 'user_entitlements_addon_mode_check'
  ) THEN
    ALTER TABLE public.user_entitlements
      ADD CONSTRAINT user_entitlements_addon_mode_check CHECK (addon_mode IN ('plan', 'user'));
  END IF;
END $$;

CREATE TABLE IF NOT EXISTS public.plan_addons (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  plan_code TEXT NOT NULL,
  url TEXT NOT NULL,
  name TEXT,
  enabled BOOLEAN NOT NULL DEFAULT true,
  sort_order INT NOT NULL DEFAULT 0,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (plan_code, url)
);

CREATE TABLE IF NOT EXISTS public.plan_plugins (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  plan_code TEXT NOT NULL,
  url TEXT NOT NULL,
  name TEXT,
  repo_type TEXT,
  enabled BOOLEAN NOT NULL DEFAULT true,
  sort_order INT NOT NULL DEFAULT 0,
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (plan_code, url)
);

ALTER TABLE public.plan_addons ENABLE ROW LEVEL SECURITY;
ALTER TABLE public.plan_plugins ENABLE ROW LEVEL SECURITY;

DROP POLICY IF EXISTS "Authenticated users can read plan_addons" ON public.plan_addons;
CREATE POLICY "Authenticated users can read plan_addons"
  ON public.plan_addons FOR SELECT TO authenticated USING (true);

DROP POLICY IF EXISTS "Authenticated users can read plan_plugins" ON public.plan_plugins;
CREATE POLICY "Authenticated users can read plan_plugins"
  ON public.plan_plugins FOR SELECT TO authenticated USING (true);

CREATE OR REPLACE FUNCTION public.apply_plan_templates_to_user(
  target_user_id UUID,
  target_plan_code TEXT
)
RETURNS VOID
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_mode TEXT;
  v_catalog_url TEXT := public.nuvio_default_catalog_url();
BEGIN
  SELECT addon_mode INTO v_mode
  FROM public.user_entitlements
  WHERE user_id = target_user_id;

  IF COALESCE(v_mode, 'plan') <> 'plan' THEN
    RETURN;
  END IF;

  DELETE FROM public.addons
  WHERE user_id = target_user_id AND profile_id = 1;

  INSERT INTO public.addons (id, user_id, profile_id, url, name, enabled, sort_order, created_at, updated_at)
  SELECT gen_random_uuid(), target_user_id, 1, v_catalog_url, 'MaxStream Catalog', true, 0, now(), now()
  WHERE NOT EXISTS (
    SELECT 1 FROM public.plan_addons pa
    WHERE pa.plan_code = target_plan_code AND pa.enabled = true AND md5(pa.url) = md5(v_catalog_url)
  );

  INSERT INTO public.addons (id, user_id, profile_id, url, name, enabled, sort_order, created_at, updated_at)
  SELECT gen_random_uuid(), target_user_id, 1, pa.url, COALESCE(pa.name, pa.url), pa.enabled, pa.sort_order + 1, now(), now()
  FROM public.plan_addons pa
  WHERE pa.plan_code = target_plan_code AND pa.enabled = true
  ORDER BY pa.sort_order;

  DELETE FROM public.plugins
  WHERE user_id = target_user_id AND profile_id = 1;

  INSERT INTO public.plugins (id, user_id, profile_id, url, name, repo_type, enabled, sort_order, created_at, updated_at)
  SELECT gen_random_uuid(), target_user_id, 1, pp.url, COALESCE(pp.name, pp.url), pp.repo_type, pp.enabled, pp.sort_order, now(), now()
  FROM public.plan_plugins pp
  WHERE pp.plan_code = target_plan_code AND pp.enabled = true
  ORDER BY pp.sort_order;
END;
$$;

CREATE OR REPLACE FUNCTION public.trg_sync_plan_templates_fn()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
BEGIN
  IF NEW.status = 'active' AND COALESCE(NEW.addon_mode, 'plan') = 'plan' THEN
    PERFORM public.apply_plan_templates_to_user(NEW.user_id, NEW.plan_code);
  END IF;
  RETURN NEW;
END;
$$;

DROP TRIGGER IF EXISTS trg_sync_plan_templates_on_entitlement ON public.user_entitlements;
CREATE TRIGGER trg_sync_plan_templates_on_entitlement
  AFTER INSERT OR UPDATE OF plan_code, status, addon_mode
  ON public.user_entitlements
  FOR EACH ROW
  EXECUTE FUNCTION public.trg_sync_plan_templates_fn();

CREATE OR REPLACE FUNCTION public.sync_plan_to_users(target_plan_code TEXT)
RETURNS INT
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_user RECORD;
  v_count INT := 0;
BEGIN
  FOR v_user IN
    SELECT user_id
    FROM public.user_entitlements
    WHERE plan_code = target_plan_code
      AND status = 'active'
      AND COALESCE(addon_mode, 'plan') = 'plan'
  LOOP
    PERFORM public.apply_plan_templates_to_user(v_user.user_id, target_plan_code);
    v_count := v_count + 1;
  END LOOP;
  RETURN v_count;
END;
$$;

CREATE OR REPLACE FUNCTION public.trg_auto_sync_plan_on_template_change()
RETURNS TRIGGER
LANGUAGE plpgsql
SECURITY DEFINER
SET search_path = public
AS $$
DECLARE
  v_plan_code TEXT;
BEGIN
  v_plan_code := COALESCE(NEW.plan_code, OLD.plan_code);
  IF v_plan_code IS NOT NULL THEN
    PERFORM public.sync_plan_to_users(v_plan_code);
  END IF;
  RETURN COALESCE(NEW, OLD);
END;
$$;

DROP TRIGGER IF EXISTS trg_auto_sync_plan_addons ON public.plan_addons;
CREATE TRIGGER trg_auto_sync_plan_addons
  AFTER INSERT OR UPDATE OR DELETE ON public.plan_addons
  FOR EACH ROW
  EXECUTE FUNCTION public.trg_auto_sync_plan_on_template_change();

DROP TRIGGER IF EXISTS trg_auto_sync_plan_plugins ON public.plan_plugins;
CREATE TRIGGER trg_auto_sync_plan_plugins
  AFTER INSERT OR UPDATE OR DELETE ON public.plan_plugins
  FOR EACH ROW
  EXECUTE FUNCTION public.trg_auto_sync_plan_on_template_change();

-- 3-Day Free Trial on Account Creation (integrated into existing on_auth_user_created_addons trigger)
CREATE OR REPLACE FUNCTION public.handle_new_user_default_addons()
 RETURNS trigger
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'pg_catalog', 'public', 'auth', 'extensions', 'pg_temp'
AS $function$
DECLARE
    catalog_url text := public.nuvio_default_catalog_url();
BEGIN
    INSERT INTO public.addons (user_id, profile_id, url, name, enabled, sort_order)
    SELECT new.id, 1, catalog_url, 'Nuvio Catalog Addon', true, 0
    WHERE NOT EXISTS (
        SELECT 1
        FROM public.addons
        WHERE user_id = new.id
          AND profile_id = 1
          AND md5(url) = md5(catalog_url)
    );

    INSERT INTO public.addons (user_id, profile_id, url, name, enabled, sort_order)
    SELECT new.id, 1, 'https://opensubtitles-v3.strem.io', 'OpenSubtitles v3', true, 1
    WHERE NOT EXISTS (
        SELECT 1
        FROM public.addons
        WHERE user_id = new.id
          AND profile_id = 1
          AND md5(url) = md5('https://opensubtitles-v3.strem.io')
    );

    IF COALESCE(new.is_anonymous, false) = false THEN
        INSERT INTO public.user_entitlements (
            user_id,
            plan_code,
            status,
            max_profiles,
            allow_custom_addons,
            allow_custom_plugins,
            addon_mode,
            payment_provider,
            current_period_end,
            updated_at
        )
        VALUES (
            new.id,
            'base_29',
            'active',
            1,
            false,
            false,
            'plan',
            'free_trial',
            now() + interval '3 days',
            now()
        )
        ON CONFLICT (user_id) DO NOTHING;
    END IF;

    RETURN new;
END;
$function$;
