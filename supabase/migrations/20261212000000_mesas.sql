-- Cromo & Alma: cada mesa é uma linha; o servidor (chave service_role) é o único que lê e escreve.
create table if not exists public.mesas (
  codigo text primary key,
  dados jsonb not null,
  atualizada timestamptz not null default now()
);

-- RLS ligado e nenhuma política: as chaves anon/authenticated não veem nada.
alter table public.mesas enable row level security;
