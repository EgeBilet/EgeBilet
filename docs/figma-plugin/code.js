// EgeBilet ekranları (v2): docs/mimari-akis.md "Figma ekranları" tablosu, masaüstü (1440) ve mobil (390).
// "v2 · web ve mobil" sayfasına çizer; sayfa doluysa hiçbir şey yapmaz.

const COLORS = {
  'Ana/Lacivert': '#14213D', 'Vurgu/Limon': '#C6F135', 'Vurgu/Limon üstü metin': '#14161A',
  'Zemin/Sayfa': '#F5F6F2', 'Zemin/Kart': '#FFFFFF', 'Metin/İkincil': '#5B6478',
  'Çizgi/Kenar': '#DDE0D8', 'Durum/Hata': '#C0362C', 'Durum/Hata zemin': '#FBEAE8',
  'Durum/Bilgi zemin': '#E9ECF4', 'Durum/Pasif': '#E3E5DF'
};
const NAVY = 'Ana/Lacivert', LIME = 'Vurgu/Limon', ON_LIME = 'Vurgu/Limon üstü metin', BG = 'Zemin/Sayfa',
  CARD = 'Zemin/Kart', MUTED = 'Metin/İkincil', LINE = 'Çizgi/Kenar', ERR = 'Durum/Hata',
  ERR_BG = 'Durum/Hata zemin', INFO_BG = 'Durum/Bilgi zemin', OFF = 'Durum/Pasif';
const N = '#14213D', L = '#C6F135';

const PAGE_NAME = 'v2 · web ve mobil';
const styles = {};
const styled = [];
const screens = [];

function rgb(hex) {
  const n = parseInt(hex.slice(1), 16);
  return { r: (n >> 16) / 255, g: ((n >> 8) & 255) / 255, b: (n & 255) / 255 };
}
function paint(node, color, prop = 'fill') {
  node[prop + 's'] = [{ type: 'SOLID', color: rgb(COLORS[color]) }];
  styled.push([node, color, prop]);
}

function text(parent, value, size = 16, color = NAVY, weight = 'Regular', width, align) {
  const t = figma.createText();
  t.fontName = { family: 'Inter', style: weight };
  t.fontSize = size;
  t.characters = value;
  paint(t, color);
  parent.appendChild(t);
  if (width) { t.resize(width, t.height); t.textAutoResize = 'HEIGHT'; }
  if (align) t.textAlignHorizontal = align;
  return t;
}

// Auto layout kutusu. w/h verilmezse içeriğe göre büyür.
function box(parent, o = {}) {
  const f = o.component ? figma.createComponent() : figma.createFrame();
  f.name = o.name || 'Kutu';
  f.layoutMode = o.dir === 'row' ? 'HORIZONTAL' : 'VERTICAL';
  f.itemSpacing = o.gap || 0;
  f.paddingLeft = f.paddingRight = o.px !== undefined ? o.px : (o.p || 0);
  f.paddingTop = f.paddingBottom = o.py !== undefined ? o.py : (o.p || 0);
  f.primaryAxisAlignItems = o.main || 'MIN';
  f.counterAxisAlignItems = o.cross || 'MIN';
  f.cornerRadius = o.radius || 0;
  f.clipsContent = !!o.clip;
  f.fills = [];
  if (o.fill) paint(f, o.fill);
  if (o.stroke) { paint(f, o.stroke, 'stroke'); f.strokeWeight = 1; }
  if (parent) parent.appendChild(f);
  f.resize(o.w || 100, o.h || 100);
  const row = o.dir === 'row';
  f.primaryAxisSizingMode = (row ? o.w : o.h) ? 'FIXED' : 'AUTO';
  f.counterAxisSizingMode = (row ? o.h : o.w) ? 'FIXED' : 'AUTO';
  return f;
}

function svg(parent, name, w, h, inner, viewBox) {
  const n = figma.createNodeFromSvg(
    `<svg xmlns="http://www.w3.org/2000/svg" width="${w}" height="${h}" viewBox="${viewBox || `0 0 ${w} ${h}`}">${inner}</svg>`);
  n.name = name;
  parent.appendChild(n);
  return n;
}

// Etkinlik görseli yerine soyut afiş. Gerçek fotoğraf gelince bu katman değiştirilir.
function poster(parent, w, h, variant = 0, radius = 0) {
  const [a, b, c] = [['#14213D', '#2E4A7D', L], ['#3B2F6B', '#14213D', '#FF9F7A'], ['#0F4C5C', '#14213D', L]][variant % 3];
  const s = Math.min(w, h);
  const wave = (y, o) => `<path d="M0 ${y}C${w * .2} ${y - h * .14} ${w * .35} ${y + h * .12} ${w * .55} ${y}S${w * .85} ${y - h * .1} ${w} ${y}V${h}H0Z" fill="${c}" fill-opacity="${o}"/>`;
  const n = svg(parent, 'Görsel (örnek afiş)', w, h,
    `<rect width="${w}" height="${h}" fill="${a}"/><circle cx="${w * .78}" cy="${h * .3}" r="${s * .42}" fill="${b}"/>` +
    `<circle cx="${w * .78}" cy="${h * .3}" r="${s * .18}" fill="${c}"/>` + wave(h * .68, .22) + wave(h * .82, .4));
  n.cornerRadius = radius;
  n.clipsContent = true;
  return n;
}

function background(frame, w) {
  const h = 420;
  const wave = (y, color, o) => `<path d="M0 ${y}C${w * .22} ${y - 110} ${w * .4} ${y + 90} ${w * .62} ${y}S${w * .9} ${y - 80} ${w} ${y - 20}V${h}H0Z" fill="${color}" fill-opacity="${o}"/>`;
  const n = svg(frame, 'Arka plan (dalga)', w, h, wave(160, N, .04) + wave(240, L, .16) + wave(330, N, .05));
  n.layoutPositioning = 'ABSOLUTE';
  n.x = 0;
  n.y = frame.height - h;
  n.constraints = { horizontal: 'STRETCH', vertical: 'MAX' };
  frame.insertChild(0, n);
}

function logo(parent, onDark, small) {
  const mark = onDark ? L : N, line = onDark ? N : L;
  const row = box(parent, { name: 'Logo', dir: 'row', gap: 10, cross: 'CENTER' });
  svg(row, 'İkon', small ? 36 : 48, small ? 24 : 32,
    `<path fill="${mark}" d="M8 0H64C68.4 0 72 3.6 72 8V16C67.6 16 64 19.6 64 24C64 28.4 67.6 32 72 32V40C72 44.4 68.4 48 64 48H8C3.6 48 0 44.4 0 40V32C4.4 32 8 28.4 8 24C8 19.6 4.4 16 0 16V8C0 3.6 3.6 0 8 0Z"/>` +
    `<path d="M15 19Q22 12 29 19T43 19T57 19M15 31Q22 24 29 31T43 31T57 31" fill="none" stroke="${line}" stroke-width="4" stroke-linecap="round"/>`, '0 0 72 48');
  text(row, 'egebilet', small ? 19 : 24, onDark ? CARD : NAVY, 'Bold');
  return row;
}

let C = {};
function buildComponents(area) {
  const header = (name, links) => {
    const h = box(area, { name, component: true, dir: 'row', w: 1440, h: 72, px: 80, main: 'SPACE_BETWEEN', cross: 'CENTER', fill: NAVY });
    logo(h, true);
    const nav = box(h, { name: 'Menü', dir: 'row', gap: 32, cross: 'CENTER' });
    links.forEach(l => text(nav, l, 15, CARD, 'Medium'));
    return h;
  };
  C.guest = header('Üst menü/Misafir', ['Etkinlikler', 'Giriş yap', 'Kayıt ol']);
  C.user = header('Üst menü/Kullanıcı', ['Etkinlikler', 'Biletlerim', 'Çıkış']);
  C.organizer = header('Üst menü/Organizatör', ['Etkinlikler', 'Etkinlik ekle', 'Çıkış']);
  C.mobile = box(area, { name: 'Üst menü/Mobil', component: true, dir: 'row', w: 390, h: 60, px: 16, main: 'SPACE_BETWEEN', cross: 'CENTER', fill: NAVY });
  logo(C.mobile, true, true);
  svg(C.mobile, 'Menü ikonu', 24, 24, `<path d="M3 6H21M3 12H21M3 18H21" stroke="#FFFFFF" stroke-width="2" stroke-linecap="round"/>`);

  const button = (name, fill, color, stroke) => {
    const b = box(area, { name, component: true, dir: 'row', px: 24, h: 48, main: 'CENTER', cross: 'CENTER', radius: 10, fill, stroke });
    text(b, 'Buton', 16, color, 'Medium');
    return b;
  };
  C.primary = button('Buton/Ana', LIME, ON_LIME);
  C.secondary = button('Buton/İkincil', CARD, NAVY, NAVY);
  C.disabled = button('Buton/Pasif', OFF, MUTED);
}

function button(parent, label, kind = 'primary', width) {
  const i = C[kind].createInstance();
  parent.appendChild(i);
  i.findOne(n => n.type === 'TEXT').characters = label;
  if (width) i.resize(width, 48);
  return i;
}

function field(parent, w, label, value, error) {
  const f = box(parent, { name: 'Alan/' + label, gap: 6 });
  text(f, label, 14, NAVY, 'Medium');
  const input = box(f, { name: 'Girdi', dir: 'row', w, h: 48, px: 14, cross: 'CENTER', radius: 10, fill: CARD, stroke: error ? ERR : LINE });
  text(input, value || ' ', 15, MUTED);
  if (error) text(f, error, 13, ERR, 'Regular', w);
}

function alert(parent, w, message, isError) {
  const a = box(parent, { name: isError ? 'Uyarı/Hata' : 'Uyarı/Bilgi', w, p: 14, radius: 10, fill: isError ? ERR_BG : INFO_BG });
  text(a, message, 14, isError ? ERR : NAVY, 'Medium', w - 28);
}

function card(parent, w, o = {}) {
  const p = o.p !== undefined ? o.p : (w < 420 ? 20 : 28);
  const c = box(parent, { name: o.name || 'Kart', w, p, gap: o.gap !== undefined ? o.gap : 16, radius: 16, fill: CARD, stroke: LINE, cross: o.center ? 'CENTER' : 'MIN', clip: true });
  return c;
}
const inner = w => w - 2 * (w < 420 ? 20 : 28);

function chip(parent, label, active) {
  const c = box(parent, { name: 'Etiket', dir: 'row', px: 14, py: 8, radius: 999, fill: active ? NAVY : CARD, stroke: active ? NAVY : LINE });
  text(c, label, 13, active ? CARD : NAVY, 'Medium');
}

// Sayfa iskeleti: üst menü + büyüyen içerik + alt bilgi + soft arka plan.
function layout(title, header, m, row, col, o = {}) {
  const W = m ? 390 : 1440;
  const s = box(null, { name: `${title}${m ? ' · mobil' : ''}`, w: W, fill: BG, clip: true });
  s.minHeight = m ? 844 : 900;
  screens.push({ s, m, row, col });
  s.appendChild(C[m ? 'mobile' : header].createInstance());
  const body = box(s, { name: 'İçerik', w: W, px: m ? 16 : 80, py: m ? 20 : 32, gap: m ? 16 : 24 });
  body.minHeight = m ? 710 : 760;
  if (!o.noFooter) {
    const f = box(s, { name: 'Alt bilgi', dir: m ? 'column' : 'row', w: W, px: m ? 16 : 80, py: m ? 16 : 24, gap: 8, main: m ? 'MIN' : 'SPACE_BETWEEN', fill: NAVY });
    text(f, 'egebilet · Ege’nin etkinlik bileti', 13, CARD, 'Medium');
    text(f, 'Etkinlikler   ·   Biletlerim   ·   Yardım', 13, CARD);
  }
  background(s, W);
  return body;
}

const EVENTS = [
  ['Kordon Caz Gecesi', '15 Ocak · 20:00', 'Kordon Sahnesi, İzmir', '150,50 TL'],
  ['Efes Antik Konserleri', '22 Ocak · 19:30', 'Selçuk, İzmir', '320,00 TL'],
  ['Bornova Teknoloji Buluşması', '30 Ocak · 10:00', 'Bornova Kültür Merkezi', '90,00 TL'],
  ['Alaçatı Akustik', '6 Şubat · 21:00', 'Alaçatı, Çeşme', '200,00 TL'],
  ['Urla Tiyatro Günleri', '13 Şubat · 19:00', 'Urla Sanat Evi', '120,00 TL'],
  ['Karşıyaka Stand-up', '20 Şubat · 20:30', 'Karşıyaka Sahne', '110,00 TL']
];

function eventCard(parent, w, i) {
  const [title, date, venue, price] = EVENTS[i];
  const c = box(parent, { name: 'Etkinlik kartı', w, radius: 16, fill: CARD, stroke: LINE, clip: true });
  poster(c, w, 160, i);
  const info = box(c, { name: 'Bilgi', w, p: 16, gap: 6 });
  text(info, title, 17, NAVY, 'Bold', w - 32);
  text(info, `${date} · ${venue}`, 13, MUTED, 'Regular', w - 32);
  const foot = box(info, { name: 'Fiyat ve buton', dir: 'row', w: w - 32, main: 'SPACE_BETWEEN', cross: 'CENTER' });
  text(foot, price, 17, NAVY, 'Bold');
  button(foot, 'İncele');
}

function eventRow(parent, w, m, from, count) {
  const grid = box(parent, { name: 'Etkinlik kartları', dir: m ? 'column' : 'row', gap: m ? 16 : 24 });
  for (let i = from; i < from + count; i++) eventCard(grid, m ? w : (w - 24 * (count - 1)) / count, i);
}

// ---- 1 Giriş / kayıt ----
function auth(m, row, col, register, error) {
  const W = m ? 390 : 1440;
  const title = `${register ? '1B Kayıt' : '1A Giriş'}${error ? (register ? ' · kayıtlı e-posta' : ' · hatalı parola') : ''}`;
  const s = box(null, { name: `${title}${m ? ' · mobil' : ''}`, dir: m ? 'column' : 'row', w: W, fill: BG, clip: true });
  s.minHeight = m ? 844 : 900;
  screens.push({ s, m, row, col });

  const pw = m ? 390 : 680;
  const hero = box(s, { name: 'Tanıtım', w: pw, h: m ? 220 : 900, fill: NAVY, clip: true });
  const art = poster(hero, pw, m ? 220 : 900, 0);
  art.layoutPositioning = 'ABSOLUTE';
  art.x = 0;
  art.y = 0;
  const copy = box(hero, { name: 'Metin', w: pw, px: m ? 20 : 64, py: m ? 20 : 56, gap: m ? 12 : 24 });
  logo(copy, true, m);
  text(copy, 'Ege’de ne oluyor, hemen yerini al.', m ? 24 : 48, CARD, 'Bold', pw - (m ? 80 : 160));
  if (!m) text(copy, 'Konser, tiyatro ve buluşmalar için biletin QR koduyla e-postanda.', 18, CARD, 'Regular', 460);

  const side = box(s, { name: 'Form alanı', w: m ? 390 : 760, h: m ? undefined : 900, p: m ? 16 : 40, main: 'CENTER', cross: 'CENTER' });
  if (m) side.minHeight = 624;
  const cw = m ? 358 : 480, fw = inner(cw);
  const c = card(side, cw);
  text(c, register ? 'Kayıt ol' : 'Tekrar hoş geldin', 26, NAVY, 'Bold', fw);
  if (error && !register) alert(c, fw, 'E-posta veya parola hatalı.', true);
  field(c, fw, 'E-posta', 'ornek@eposta.com', error && register ? 'Bu e-posta zaten kayıtlı.' : null);
  field(c, fw, 'Parola', '••••••••');
  if (register) {
    text(c, 'Hesap türü', 14, NAVY, 'Medium');
    const roles = box(c, { name: 'Rol', dir: 'row', gap: 12 });
    button(roles, 'Kullanıcı', 'primary', (fw - 12) / 2);
    button(roles, 'Organizatör', 'secondary', (fw - 12) / 2);
  }
  button(c, register ? 'Kayıt ol' : 'Giriş yap', 'primary', fw);
  text(c, register ? 'Hesabın var mı? Giriş yap' : 'Hesabın yok mu? Kayıt ol', 14, MUTED, 'Regular', fw, 'CENTER');
}

// ---- 2 Etkinlik listesi ----
function list(m, row, col, state) {
  const name = { full: '2A Etkinlik listesi', loading: '2B Etkinlik listesi · yükleniyor', empty: '2C Etkinlik listesi · boş' }[state];
  const body = layout(name, 'guest', m, row, col);
  const w = m ? 358 : 1280;
  const hero = box(body, { name: 'Vitrin', w, h: m ? 190 : 240, radius: 20, fill: NAVY, clip: true });
  const art = poster(hero, w, m ? 190 : 240, 0);
  art.layoutPositioning = 'ABSOLUTE';
  art.x = 0;
  art.y = 0;
  const copy = box(hero, { name: 'Metin', w, p: m ? 20 : 40, gap: 16 });
  text(copy, 'Ege’deki etkinlikleri keşfet', m ? 22 : 36, CARD, 'Bold', w - (m ? 40 : 80));
  const search = box(copy, { name: 'Arama', dir: 'row', w: m ? w - 40 : 560, h: 48, px: 16, cross: 'CENTER', radius: 10, fill: CARD });
  text(search, 'Etkinlik veya mekân ara', 15, MUTED);
  const chips = box(body, { name: 'Kategoriler', dir: 'row', gap: 8 });
  (m ? ['Tümü', 'Konser', 'Tiyatro', 'Buluşma'] : ['Tümü', 'Konser', 'Tiyatro', 'Buluşma', 'Stand-up', 'Bu hafta sonu']).forEach((c, i) => chip(chips, c, i === 0));

  if (state === 'empty') {
    const c = card(body, w, { center: true, gap: 12 });
    c.paddingTop = c.paddingBottom = m ? 40 : 72;
    poster(c, m ? 200 : 320, m ? 110 : 160, 2, 16);
    text(c, 'Henüz etkinlik yok', 22, NAVY, 'Bold');
    text(c, 'Yeni etkinlikler eklendiğinde burada görünecek.', 15, MUTED, 'Regular', inner(w), 'CENTER');
    button(c, 'Yenile', 'secondary');
    return;
  }
  if (state === 'loading') {
    const cw = m ? w : (w - 48) / 3;
    for (let r = 0; r < (m ? 1 : 2); r++) {
      const grid = box(body, { name: 'İskelet', dir: m ? 'column' : 'row', gap: m ? 16 : 24 });
      for (let i = 0; i < 3; i++) {
        const c = box(grid, { name: 'İskelet kartı', w: cw, radius: 16, fill: CARD, stroke: LINE, clip: true });
        box(c, { w: cw, h: m ? 130 : 160, fill: OFF });
        const info = box(c, { w: cw, p: 16, gap: 10 });
        [.7, .5, .35].forEach(k => box(info, { w: (cw - 32) * k, h: 16, radius: 4, fill: OFF }));
      }
    }
    return;
  }
  if (m) eventRow(body, w, true, 0, 3);
  else { eventRow(body, w, false, 0, 3); eventRow(body, w, false, 3, 3); }
}

// ---- 3 Etkinlik detayı ----
function detail(m, row, col, state) {
  const name = { full: '3A Etkinlik detayı ve bilet seçimi', soldout: '3B Etkinlik detayı · tükendi', preparing: '3C Etkinlik detayı · hazırlanıyor' }[state];
  const body = layout(name, 'user', m, row, col);
  const w = m ? 358 : 1280, lw = m ? w : 816, rw = m ? w : 440, fw = inner(rw);
  poster(body, w, m ? 180 : 300, 0, 20);
  const cols = box(body, { name: 'Sütunlar', dir: m ? 'column' : 'row', gap: m ? 16 : 24 });
  const left = box(cols, { name: 'Etkinlik', w: lw, gap: 16 });
  text(left, 'Kordon Caz Gecesi', m ? 26 : 36, NAVY, 'Bold', lw);
  const tags = box(left, { name: 'Etiketler', dir: 'row', gap: 8 });
  ['15 Ocak · 20:00', 'Kordon, İzmir', 'Konser'].forEach(t => chip(tags, t));
  const about = card(left, lw, { name: 'Hakkında', gap: 8 });
  text(about, 'Etkinlik hakkında', 18, NAVY, 'Bold');
  text(about, 'Deniz kenarında açık hava caz konseri. Kapılar 19:00’da açılır, sahne saati 20:00. Biletin QR koduyla e-postana gelir; girişte telefonundan göstermen yeterli.', 15, MUTED, 'Regular', inner(lw));
  const info = box(left, { name: 'Bilgi kutuları', dir: m ? 'column' : 'row', gap: 12 });
  [['Mekân', 'Kordon Sahnesi'], ['Kapı açılışı', '19:00'], ['Bilet teslimi', 'QR kod, e-posta']].forEach(([k, v]) => {
    const b = box(info, { name: k, w: m ? lw : (lw - 24) / 3, p: 16, gap: 4, radius: 12, fill: CARD, stroke: LINE });
    text(b, k, 13, MUTED);
    text(b, v, 16, NAVY, 'Bold');
  });

  const c = card(cols, rw, { name: 'Bilet seçimi' });
  text(c, 'Bilet seç', 22, NAVY, 'Bold');
  if (state === 'preparing') {
    alert(c, fw, 'Biletler hazırlanıyor. Birkaç saniye içinde yeniden denenecek.');
    [0, 1].forEach(() => box(c, { name: 'İskelet bilet', w: fw, h: 68, radius: 10, fill: OFF }));
    button(c, 'Satın al', 'disabled', fw);
    return;
  }
  const sold = state === 'soldout';
  if (sold) alert(c, fw, 'Biletler tükendi', true);
  [['Genel giriş', '150,50 TL', '42 bilet kaldı'], ['Ön sıra', '320,00 TL', '8 bilet kaldı']].forEach(([n, price, stock], i) => {
    const on = !sold && i === 0;
    const t = box(c, { name: 'Bilet türü', dir: 'row', w: fw, p: 16, main: 'SPACE_BETWEEN', cross: 'CENTER', radius: 10, fill: on ? BG : CARD, stroke: on ? NAVY : LINE });
    const l = box(t, { gap: 4 });
    text(l, n, 16, sold ? MUTED : NAVY, 'Medium');
    text(l, sold ? 'Tükendi' : stock, 13, MUTED);
    text(t, price, 16, sold ? MUTED : NAVY, 'Bold');
  });
  if (!sold) {
    field(c, fw, 'Adet (1–10)', '2');
    const total = box(c, { name: 'Toplam', dir: 'row', w: fw, main: 'SPACE_BETWEEN', cross: 'CENTER' });
    text(total, 'Toplam', 16, MUTED);
    text(total, '301,00 TL', 24, NAVY, 'Bold');
  }
  button(c, sold ? 'Tükendi' : 'Satın al', sold ? 'disabled' : 'primary', fw);
}

// ---- 4 Ödeme ve 5 Sipariş sonucu ----
const ICONS = {
  clock: '<circle cx="12" cy="12" r="8"/><path d="M12 8V12L15 14"/>',
  check: '<path d="M6 12.5L10 16.5L18 8"/>',
  cross: '<path d="M8 8L16 16M16 8L8 16"/>',
  refund: '<path d="M9 7L5 11L9 15M5 11H15C17.5 11 19 13 19 15V17"/>'
};

function steps(parent, m, active, failed) {
  const w = m ? 358 : 1280;
  const bar = box(parent, { name: 'Adımlar', dir: 'row', w, gap: m ? 6 : 12 });
  ['Seçim', 'Ödeme', 'Onay', 'Bilet'].forEach((label, i) => {
    const sw = (w - 3 * (m ? 6 : 12)) / 4;
    const st = box(bar, { name: label, w: sw, gap: 8 });
    box(st, { w: sw, h: 6, radius: 3, fill: i < active ? NAVY : i === active ? (failed ? ERR : LIME) : OFF });
    text(st, label, 13, i <= active ? NAVY : MUTED, i === active ? 'Bold' : 'Regular');
  });
}

function status(m, row, col, title, o) {
  const body = layout(title, 'user', m, row, col);
  steps(body, m, o.step, o.error);
  const w = m ? 358 : 1280, lw = m ? w : 816, rw = m ? w : 440;
  const cols = box(body, { name: 'Sütunlar', dir: m ? 'column' : 'row', gap: m ? 16 : 24 });
  const c = card(cols, lw, { name: 'Durum', center: true });
  c.paddingTop = c.paddingBottom = m ? 28 : 56;
  const circle = o.error ? '#FBEAE8' : L, stroke = o.error ? '#C0362C' : N;
  svg(c, 'Durum ikonu', m ? 72 : 96, m ? 72 : 96,
    `<circle cx="12" cy="12" r="12" fill="${circle}"/><g fill="none" stroke="${stroke}" stroke-width="1.8" stroke-linecap="round" stroke-linejoin="round">${ICONS[o.icon]}</g>`, '0 0 24 24');
  text(c, o.head, m ? 24 : 32, NAVY, 'Bold', inner(lw), 'CENTER');
  if (o.timer) {
    text(c, o.timer, m ? 56 : 80, o.error ? ERR : NAVY, 'Bold');
    text(c, 'Kalan süre', 13, MUTED);
  }
  const msg = m ? inner(lw) : 480;
  alert(c, msg, o.note, o.error);
  (o.buttons || []).forEach(([label, kind]) => button(c, label, kind, msg));

  const s = card(cols, rw, { name: 'Sipariş özeti', gap: 12 });
  poster(s, inner(rw), 150, 0, 12);
  text(s, 'Kordon Caz Gecesi', 20, NAVY, 'Bold');
  text(s, '15 Ocak · 20:00 · Kordon Sahnesi', 14, MUTED);
  [['Genel giriş × 2', '301,00 TL'], ['Hizmet bedeli', '0,00 TL'], ['Toplam', '301,00 TL']].forEach(([k, v], i) => {
    const line = box(s, { name: k, dir: 'row', w: inner(rw), main: 'SPACE_BETWEEN' });
    text(line, k, i === 2 ? 17 : 14, i === 2 ? NAVY : MUTED, i === 2 ? 'Bold' : 'Regular');
    text(line, v, i === 2 ? 17 : 14, NAVY, i === 2 ? 'Bold' : 'Medium');
  });
}

// ---- 6 Biletlerim ----
function qr(parent, size) {
  const n = 21, cell = size / n;
  let d = '';
  for (let y = 0; y < n; y++) for (let x = 0; x < n; x++) {
    let dark = (x * 7 + y * 13 + x * y) % 3 === 0;
    for (const [cx, cy] of [[0, 0], [n - 7, 0], [0, n - 7]]) {
      const dx = x - cx, dy = y - cy;
      if (dx >= -1 && dx <= 7 && dy >= -1 && dy <= 7) {
        const ring = Math.max(Math.abs(dx - 3), Math.abs(dy - 3));
        dark = ring === 3 || ring <= 1;
      }
    }
    if (dark) d += `M${x * cell} ${y * cell}h${cell}v${cell}h${-cell}z`;
  }
  svg(parent, 'QR (örnek)', size, size, `<path d="${d}" fill="${N}"/>`);
}

function tickets(m, row, col, empty) {
  const body = layout(empty ? '6B Biletlerim · boş' : '6A Biletlerim (QR)', 'user', m, row, col);
  const w = m ? 358 : 1280;
  const head = box(body, { name: 'Başlık', dir: 'row', w, main: 'SPACE_BETWEEN', cross: 'CENTER' });
  text(head, 'Biletlerim', m ? 26 : 32, NAVY, 'Bold');
  const tabs = box(head, { name: 'Sekmeler', dir: 'row', gap: 8 });
  chip(tabs, 'Yaklaşan', true);
  chip(tabs, 'Geçmiş');
  if (empty) {
    const c = card(body, w, { center: true, gap: 12 });
    c.paddingTop = c.paddingBottom = 32;
    poster(c, m ? 200 : 320, 120, 2, 16);
    text(c, 'Henüz biletin yok', 22, NAVY, 'Bold');
    button(c, 'Etkinliklere göz at');
    text(body, 'Senin için öneriler', 20, NAVY, 'Bold');
    eventRow(body, w, m, 0, m ? 2 : 3);
    return;
  }
  [['EGB-7K2M-91QX', 0], ['EGB-7K2M-91QY', 0], ['EGB-3P8D-44LA', 1]].forEach(([code, i]) => {
    const [title, date, venue] = EVENTS[i];
    const t = box(body, { name: 'Bilet', dir: m ? 'column' : 'row', w, radius: 16, fill: CARD, stroke: LINE, clip: true, cross: 'CENTER' });
    poster(t, m ? w : 300, m ? 100 : 196, i);
    const info = box(t, { name: 'Bilgi', w: m ? w : 760, p: m ? 16 : 32, gap: 8, cross: m ? 'CENTER' : 'MIN' });
    text(info, title, m ? 18 : 24, NAVY, 'Bold');
    text(info, `${date} · ${venue}`, 14, MUTED);
    text(info, `Genel giriş · ${code}`, 14, NAVY, 'Medium');
    const q = box(t, { name: 'QR alanı', w: m ? w : 220, p: m ? 16 : 24, cross: 'CENTER' });
    qr(q, m ? 168 : 148);
  });
}

// ---- 7 ve 8 Organizatör ----
function eventForm(m, row, col, invalid) {
  const body = layout(invalid ? '7B Etkinlik ekle · doğrulama hatası' : '7A Organizatör · etkinlik ekle', 'organizer', m, row, col);
  const w = m ? 358 : 1280, lw = m ? w : 816, rw = m ? w : 440, fw = inner(lw);
  text(body, 'Yeni etkinlik', m ? 26 : 32, NAVY, 'Bold');
  const cols = box(body, { name: 'Sütunlar', dir: m ? 'column' : 'row', gap: m ? 16 : 24 });
  const c = card(cols, lw, { name: 'Form' });
  field(c, fw, 'Etkinlik adı', invalid ? '' : 'Kordon Caz Gecesi', invalid ? 'Etkinlik adı zorunlu.' : null);
  const two = box(c, { name: 'Tarih ve mekân', dir: m ? 'column' : 'row', gap: 16 });
  const half = m ? fw : (fw - 16) / 2;
  field(two, half, 'Tarih ve saat', invalid ? '' : '15.01.2027 20:00', invalid ? 'Tarih seçin.' : null);
  field(two, half, 'Mekân', 'Kordon Sahnesi, İzmir');
  field(c, fw, 'Açıklama', 'Açık hava caz konseri');
  text(c, 'Etkinlik görseli', 14, NAVY, 'Medium');
  const drop = box(c, { name: 'Görsel yükleme', w: fw, h: 120, main: 'CENTER', cross: 'CENTER', radius: 12, fill: BG, stroke: LINE });
  drop.dashPattern = [6, 6];
  text(drop, 'Görseli buraya sürükle (ilk sürümde isteğe bağlı)', 13, MUTED, 'Regular', fw - 32, 'CENTER');
  button(c, 'Etkinliği oluştur', 'primary', m ? fw : 260);

  const side = box(cols, { name: 'Önizleme', w: rw, gap: 12 });
  text(side, 'Kartın böyle görünecek', 14, MUTED, 'Medium');
  eventCard(side, rw, 0);
}

function ticketType(m, row, col, notReady) {
  const body = layout(notReady ? '8B Bilet türü ekle · etkinlik henüz hazır değil' : '8A Organizatör · bilet türü ekle', 'organizer', m, row, col);
  const w = m ? 358 : 1280, lw = m ? w : 816, rw = m ? w : 440, fw = inner(lw);
  const banner = box(body, { name: 'Etkinlik', dir: m ? 'column' : 'row', w, gap: 16, p: 16, cross: m ? 'MIN' : 'CENTER', radius: 16, fill: CARD, stroke: LINE });
  poster(banner, m ? w - 32 : 160, 90, 0, 10);
  const t = box(banner, { gap: 4 });
  text(t, 'Kordon Caz Gecesi', 22, NAVY, 'Bold');
  text(t, '15 Ocak · 20:00 · Kordon Sahnesi, İzmir', 14, MUTED);
  const cols = box(body, { name: 'Sütunlar', dir: m ? 'column' : 'row', gap: m ? 16 : 24 });
  const c = card(cols, lw, { name: 'Form' });
  text(c, 'Bilet türü ekle', 22, NAVY, 'Bold');
  if (notReady) alert(c, fw, 'Etkinlik henüz hazır değil. Birkaç saniye sonra tekrar deneyin.');
  field(c, fw, 'Ad', 'Genel giriş');
  const two = box(c, { name: 'Fiyat ve adet', dir: 'row', gap: 16 });
  field(two, (fw - 16) / 2, 'Fiyat (TL)', '150,50');
  field(two, (fw - 16) / 2, 'Adet', '100');
  button(c, 'Bilet türünü ekle', notReady ? 'disabled' : 'primary', m ? fw : 260);

  const s = card(cols, rw, { name: 'Ekli bilet türleri', gap: 12 });
  text(s, 'Ekli bilet türleri', 18, NAVY, 'Bold');
  if (notReady) { text(s, 'Etkinlik hazır olunca burada listelenecek.', 14, MUTED, 'Regular', inner(rw)); return; }
  [['Ön sıra', '320,00 TL · 40 adet'], ['Öğrenci', '90,00 TL · 60 adet']].forEach(([n, v]) => {
    const r = box(s, { name: n, w: inner(rw), p: 14, gap: 4, radius: 10, fill: BG });
    text(r, n, 15, NAVY, 'Medium');
    text(r, v, 13, MUTED);
  });
}

function drawAll(m) {
  auth(m, 0, 0, false);
  auth(m, 0, 1, false, true);
  auth(m, 0, 2, true);
  auth(m, 0, 3, true, true);
  ['full', 'loading', 'empty'].forEach((s, i) => list(m, 1, i, s));
  ['full', 'soldout', 'preparing'].forEach((s, i) => detail(m, 2, i, s));
  status(m, 3, 0, '4A Ödeme · kalan süre', { step: 1, icon: 'clock', head: 'Ödemeni tamamla', timer: '09:42', note: 'Kart bilgileri ödeme sağlayıcısının sayfasında girilir.', buttons: [['Ödemeye devam et', 'primary']] });
  status(m, 3, 1, '4B Ödeme · süre doldu', { step: 1, icon: 'clock', head: 'Ödeme süresi doldu', timer: '00:00', error: true, note: 'Ayrılan biletler serbest bırakıldı.', buttons: [['Etkinliğe dön', 'secondary']] });
  status(m, 4, 0, '5A Sipariş · işleniyor', { step: 2, icon: 'clock', head: 'İşlem sürüyor', note: 'Siparişin işleniyor. Bu sayfa kendiliğinden güncellenir.' });
  status(m, 4, 1, '5B Sipariş · başarılı', { step: 3, icon: 'check', head: 'Biletlerin hazır', note: 'QR kodlu biletler e-posta adresine gönderildi.', buttons: [['Biletlerimi gör', 'primary']] });
  status(m, 4, 2, '5C Sipariş · başarısız', { step: 1, icon: 'cross', head: 'Sipariş tamamlanamadı', error: true, note: 'Ödeme alınamadı, tekrar deneyin', buttons: [['Tekrar dene', 'primary']] });
  status(m, 4, 3, '5D Sipariş · iade', { step: 2, icon: 'refund', head: 'İade süreci', error: true, note: 'Bilet verilemedi, ücret iade ediliyor', buttons: [['Etkinliklere dön', 'secondary']] });
  tickets(m, 5, 0, false);
  tickets(m, 5, 1, true);
  eventForm(m, 6, 0, false);
  eventForm(m, 6, 1, true);
  ticketType(m, 7, 0, false);
  ticketType(m, 7, 1, true);
}

// Masaüstü solda, aynı satırın mobil halleri sağda.
function arrange() {
  let y = 0;
  for (let row = 0; row < 8; row++) {
    const items = screens.filter(i => i.row === row);
    items.forEach(({ s, m, col }) => {
      s.x = m ? 4 * 1560 + 240 + col * 470 : col * 1560;
      s.y = y;
    });
    y += Math.max(...items.map(i => i.s.height)) + 200;
  }
}

async function main() {
  await Promise.all(['Regular', 'Medium', 'Bold'].map(style => figma.loadFontAsync({ family: 'Inter', style })));
  const existing = await figma.getLocalPaintStylesAsync();
  for (const name in COLORS) {
    let s = existing.find(e => e.name === name);
    if (!s) { s = figma.createPaintStyle(); s.name = name; }
    s.paints = [{ type: 'SOLID', color: rgb(COLORS[name]) }];
    styles[name] = s.id;
  }

  await figma.loadAllPagesAsync();
  let target = figma.root.children.find(p => p.name === PAGE_NAME);
  if (!target) { target = figma.createPage(); target.name = PAGE_NAME; }
  await figma.setCurrentPageAsync(target);
  // Elle yapılan düzenlemeler silinmesin: dolu sayfanın üstüne çizme.
  if (target.children.length) return figma.closePlugin(`"${PAGE_NAME}" sayfası dolu. Yeniden çizmek için sayfayı sil veya adını değiştir.`);

  const lib = box(null, { name: 'Bileşenler', gap: 24, p: 40, radius: 16, fill: BG });
  buildComponents(lib);
  lib.x = -1800;
  lib.y = 0;

  drawAll(false);
  drawAll(true);
  arrange();

  for (const [node, color, prop] of styled) {
    if (prop === 'fill') await node.setFillStyleIdAsync(styles[color]);
    else await node.setStrokeStyleIdAsync(styles[color]);
  }
  figma.viewport.scrollAndZoomIntoView(target.children);
  figma.closePlugin('EgeBilet v2 ekranları oluşturuldu.');
}

main().catch(e => figma.closePlugin('Hata: ' + e.message));
