-- Fulbaria College Android app: teacher profile cards
-- Run once in Supabase SQL Editor. This is additive and does not drop existing data.
create table if not exists public.teacher_profiles (
  id bigserial primary key,
  full_name text not null,
  designation text,
  department text,
  qualification text,
  subject text,
  phone text,
  email text,
  image_url text,
  sort_order integer not null default 0,
  is_active boolean not null default true,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now()
);

create index if not exists teacher_profiles_active_sort_idx
  on public.teacher_profiles (is_active, sort_order, full_name);

alter table public.teacher_profiles enable row level security;
grant select on public.teacher_profiles to anon, authenticated;
grant insert, update, delete on public.teacher_profiles to authenticated;
grant usage, select on sequence public.teacher_profiles_id_seq to authenticated;

drop policy if exists public_read_teacher_profiles on public.teacher_profiles;
create policy public_read_teacher_profiles
  on public.teacher_profiles for select to anon, authenticated
  using (is_active = true);

drop policy if exists admin_manage_teacher_profiles on public.teacher_profiles;
create policy admin_manage_teacher_profiles
  on public.teacher_profiles for all to authenticated
  using (public.is_admin())
  with check (public.is_admin());

-- Seed the public website's confirmed institutional details without overwriting
-- any values that an administrator may already have edited.
insert into public.site_settings (key, value, description) values
  ('college_name', 'Fulbaria College', 'Institution name'),
  ('college_tagline', 'শিক্ষা, নৈতিকতা ও আধুনিকতার সমন্বয়ে একটি আদর্শ শিক্ষা প্রতিষ্ঠান।', 'Short institutional introduction'),
  ('college_about', '১৯৭২ সালে প্রতিষ্ঠিত ফুলবাড়ীয়া কলেজ ময়মনসিংহের ফুলবাড়ীয়ায় অবস্থিত এবং বাংলাদেশ জাতীয় বিশ্ববিদ্যালয়ের অধিভুক্ত।', 'About college summary from the supplied college website'),
  ('college_eiin', '111516', 'EIIN from college website'),
  ('college_code', '5215', 'College code from college website'),
  ('college_established', '1972', 'Establishment year from college website'),
  ('college_affiliation', 'বাংলাদেশ জাতীয় বিশ্ববিদ্যালয়', 'Affiliation from college website'),
  ('college_address', 'ফুলবাড়ীয়া, ময়মনসিংহ, বাংলাদেশ', 'College address from college website'),
  ('college_phone', '01768478283', 'College office phone shown on college website'),
  ('college_email', 'contact@fulbariyacollege.edu.bd', 'Contact email shown on college website'),
  ('principal_name', 'ড. গোপাল চন্দ্র সরদার', 'Principal name shown on college website'),
  ('principal_designation', 'অধ্যক্ষ', 'Principal designation'),
  ('principal_phone', '01720506164', 'Principal phone shown on college website')
on conflict (key) do nothing;
