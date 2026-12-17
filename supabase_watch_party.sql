-- Watch Party backend tables, RPCs, and Realtime policies
CREATE TABLE IF NOT EXISTS public.watch_parties (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  code TEXT NOT NULL UNIQUE,
  host_member_id UUID,
  host_only BOOLEAN NOT NULL DEFAULT false,
  max_members INT NOT NULL DEFAULT 6,
  media JSONB NOT NULL,
  playback JSONB,
  ended_at TIMESTAMPTZ,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  updated_at TIMESTAMPTZ NOT NULL DEFAULT now()
);

CREATE TABLE IF NOT EXISTS public.watch_party_members (
  id UUID PRIMARY KEY DEFAULT gen_random_uuid(),
  party_id UUID NOT NULL REFERENCES public.watch_parties(id) ON DELETE CASCADE,
  user_id UUID NOT NULL,
  device_id TEXT NOT NULL,
  profile_index INT,
  display_name TEXT NOT NULL DEFAULT 'Viewer',
  avatar_url TEXT,
  avatar_color TEXT,
  last_seen_at TIMESTAMPTZ NOT NULL DEFAULT now(),
  UNIQUE (party_id, device_id)
);

CREATE TABLE IF NOT EXISTS public.watch_party_messages (
  id BIGSERIAL PRIMARY KEY,
  party_id UUID NOT NULL REFERENCES public.watch_parties(id) ON DELETE CASCADE,
  member_id UUID NOT NULL,
  name TEXT NOT NULL DEFAULT 'Viewer',
  avatar_url TEXT,
  avatar_color TEXT,
  body TEXT NOT NULL,
  client_id TEXT,
  sent_at BIGINT NOT NULL,
  created_at TIMESTAMPTZ NOT NULL DEFAULT now()
);
