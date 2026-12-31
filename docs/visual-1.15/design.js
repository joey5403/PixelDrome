const $ = (id) => document.getElementById(id)
const roles =
  'bg panel raised line edge text dim main ink shadow aux live danger heart'.split(
    ' ',
  )
const labels =
  '背景 面板 选中底 分隔线 控件边界 正文 次文 主色 键面字 硬投影 频谱 播放中 危险 喜欢'.split(
    ' ',
  )
const palettes = [
  [
    '琥珀街机',
    '0D0E14 171923 222636 34384B 747D99 F5F3FC B1B4CA FFB454 211405 804918 5CE1E6 B4F461 FF81A0 FF6074',
  ],
  [
    '深海电台',
    '07151F 102330 193447 24465B 678DA4 EAF8FF AAC8D7 65E1FF 032430 175F78 BFA5FF 79F4BA FF9A88 FF657E',
  ],
  [
    '莓果夜游',
    '1B1022 2A1832 3D2545 53385C 9875A4 FFF0F9 D5B6D9 FFA5D5 310F25 8C3968 9FE4FF C5F787 FFB595 FF647C',
  ],
  [
    '掌机绿',
    '0B170F 15261B 233923 385037 76936C E7F7D4 B5CDA8 B9ED75 13230E 4F7129 F7D775 80F3CB FFA791 FF737C',
  ],
  [
    '日光纸白',
    'FAF3E2 FFFAF0 EEE2CA D7C9AE 87775D 241F23 625749 89370F FFF6E8 D69F60 006977 246735 942147 BA2347',
  ],
].map(([name, colors]) => ({
  name,
  ...Object.fromEntries(
    colors.split(' ').map((hex, i) => [roles[i], '#' + hex]),
  ),
}))
const vars = (p) => roles.map((r) => '--' + r + ':' + p[r]).join(';')
const paths = {
  home: 'M1 6h2V4h2V2h2V0h2v2h2v2h2v2h2v2h-2v7H9v-5H7v5H3V8H1Z',
  grid: 'M1 1h6v6H1zM9 1h6v6H9zM1 9h6v6H1zM9 9h6v6H9z',
  find: 'M3 1h7v2H3zM1 3h2v7H1zM3 10h7v2H3zM10 3h2v7h-2zM10 10h3v2h2v3h-3v-2h-2z',
  user: 'M5 1h6v6H5zM4 9h8v2h2v4H2v-4h2z',
  play: 'M3 1h2v1h2v2h2v1h2v2h2v2h-2v2H9v1H7v2H5v1H3z',
  pause: 'M3 2h4v12H3zM9 2h4v12H9z',
  next: 'M1 2h2v1h2v2h2v1h2v1h2v2H9v1H7v1H5v2H3v1H1zM12 2h3v12h-3z',
  back: 'M7 2h3v2H8v2H6v1h9v2H6v1h2v2h2v2H7v-2H5v-2H3V9H1V7h2V6h2V4h2z',
  more: 'M1 7h3v3H1zM7 7h3v3H7zM13 7h3v3h-3z',
  outline:
    'M2 2h4v2H2zM10 2h4v2h-4zM6 4h4v2H6zM0 4h2v5H0zM14 4h2v5h-2zM2 9h2v2H2zM12 9h2v2h-2zM4 11h2v2H4zM10 11h2v2h-2zM6 13h4v2H6z',
  heart: 'M2 2h4v2h4V2h4v2h2v5h-2v2h-2v2h-2v2H6v-2H4v-2H2V9H0V4h2z',
  queue: 'M1 2h14v2H1zM1 7h9v2H1zM1 12h9v2H1zM12 7l4 4-4 4z',
  bars: 'M1 6h2v5H1zM5 2h2v12H5zM9 4h2v8H9zM13 7h2v3h-2z',
  tune: 'M1 3h3V1h3v2h8v2H7v2H4V5H1zM1 10h8V8h3v2h3v2h-3v2H9v-2H1z',
  note: 'M6 2h9v10h-5V8h3V5H8v9H2v-4h4z',
  down: 'M7 1h2v7h3v2h-2v2H6v-2H4V8h3zM1 13h14v2H1z',
  tick: 'M1 7h2v2h2v2h2V9h2V7h2V5h2V3h2v4h-2v2h-2v2H9v2H7v2H5v-2H3v-2H1z',
  battery: 'M0 4h14v2h2v4h-2v2H0z',
  signal: 'M0 12h3v2H0zM4 9h3v5H4zM8 6h3v8H8zM12 2h3v12h-3z',
}
function icon(id, size = 20, cls = '') {
  return (
    '<svg aria-hidden="true" class="' +
    cls +
    '" width="' +
    size +
    '" height="' +
    size +
    '" viewBox="0 0 16 16" fill="currentColor" shape-rendering="crispEdges"><path ' +
    (id === 'prev' ? 'transform="translate(16 0) scale(-1 1)"' : '') +
    ' d="' +
    paths[id === 'prev' ? 'next' : id] +
    '"/></svg>'
  )
}
$('mark').innerHTML = icon('bars', 28)
// The same sleeves stay in place across themes so artwork remains the listener's own.
const covers = [
  [
    '211945',
    '49316E',
    '93517C',
    'EE797E',
    'FFB571',
    'FFED9D',
    '583963',
    '332551',
    '171633',
    '8CE2F3',
  ],
  [
    '061733',
    '093954',
    '11687C',
    '27A788',
    '8FD3A8',
    'F5FFD1',
    '174A66',
    '113453',
    '08162C',
    '70FFFF',
  ],
  [
    '271F3D',
    '574784',
    '827AC0',
    'C39CD9',
    'FFBFBF',
    'FFF3DA',
    '664880',
    '383066',
    '161634',
    'FF926E',
  ],
  [
    '321D34',
    '8D3A47',
    'CF6041',
    'F89146',
    'FBC763',
    'FFF5CA',
    '994449',
    '622C49',
    '2E1D35',
    'FFE5B5',
  ],
]
const images = covers.map((colors, n) => {
  const cv = document.createElement('canvas')
  cv.width = cv.height = 128
  const g = cv.getContext('2d')
  let seed = 122 + n * 62
  function rnd(k) {
    seed = (seed * 16807) % 2147483647
    return Math.floor((seed / 2147483647) * k)
  }
  function rect(x, y, w, h, c) {
    g.fillStyle = '#' + colors[c]
    g.fillRect(Math.floor(x), Math.floor(y), w, h)
  }
  ;[0, 18, 32, 46, 60, 75].forEach((y, i) => rect(0, y, 128, 20, i))
  for (let i = 0; i < 78; i++) rect(rnd(128), rnd(43), 1, 1, rnd(2) ? 5 : 9)
  for (let i = 0; i < 5; i++) {
    let x = rnd(128),
      y = rnd(32) + 5
    rect(x - 1, y, 3, 1, 5)
    rect(x, y - 1, 1, 3, 5)
  }
  const cx = [84, 48, 65, 42][n],
    cy = [51, 37, 50, 57][n],
    r = [20, 13, 26, 23][n]
  for (let i = -r; i <= r; i++) {
    const w = Math.round(Math.sqrt(r * r - i * i))
    if (i < 4 || i % 4 !== 0) rect(cx - w, cy + i, 2 * w + 1, 1, 5)
  }
  for (let i = 0; i < 17; i++) {
    let x = rnd(118),
      y = 23 + rnd(41)
    rect(x, y, 6 + rnd(26), 1, 2)
    rect(x + 5, y - 1, 4 + rnd(12), 1, 2)
  }
  for (let l = 0; l < 2; l++)
    for (let x = 0; x < 128; x++) {
      let y =
        66 +
        l * 8 +
        Math.floor(
          5 * Math.sin(0.12 * x + n + l) + 7 * Math.sin(0.052 * x + 2 + n + l),
        )
      rect(x, y, 1, 96 - y, 6 + l)
    }
  if (n % 2 === 0) {
    for (let x = 0; x < 128; ) {
      let w = 4 + rnd(9),
        y = 86 - rnd(23) - (x < 38 ? rnd(24) : 0)
      rect(x, y, w, 97 - y, 8)
      rect(x + 1, y - 2, w - 3, 2, 8)
      if (rnd(3) === 1) {
        rect(x + 2, y - 10, 1, 10, 8)
        rect(x + 2, y - 11, 1, 1, 3)
      }
      for (let j = x + 1; j < x + w - 1; j += 3)
        for (let k = y + 2; k < 93; k += 4)
          if (rnd(4)) rect(j, k, 1 + rnd(2), 2, [4, 7, 9][rnd(3)])
      x += w + 1
    }
  } else {
    for (let j = 0; j < 34; j++) {
      let x = rnd(128),
        y = 75 - rnd(23)
      for (let k = 0; k < 6; k++) rect(x - k, y + k * 3, 1 + k * 2, 5, 8)
      rect(x - 1, y + 16, 3, 20, 8)
    }
  }
  rect(0, 94, 128, 34, 7)
  for (let i = 0; i < 155; i++) {
    let x = rnd(128)
    rect(
      x,
      95 + rnd(33),
      1 + rnd(11),
      1,
      Math.abs(x - cx) < 11 ? [3, 4, 5][rnd(3)] : [6, 8, 9, 7][rnd(4)],
    )
  }
  if (n === 0 || n === 3) {
    rect(0, 113, 128, 2, 8)
    rect(0, 121, 128, 7, 8)
    for (let x = 4; x < 128; x += 17) rect(x, 115, 2, 7, 8)
    rect(18, 31, 3, 92, 8)
    rect(14, 35, 12, 2, 8)
    rect(14, 42, 12, 2, 8)
    for (let x = 0; x < 128; x++) {
      rect(x, 35 + 10 * Math.sin((x - 19) / 33), 1, 1, 8)
      rect(x, 42 + 15 * Math.sin((x - 19) / 32), 1, 1, 8)
    }
    rect(94, 111, 9, 9, 8)
    rect(93, 106, 9, 6, 8)
    rect(93, 104, 2, 3, 8)
    rect(100, 104, 2, 3, 8)
    rect(102, 118, 6, 2, 8)
    rect(107, 115, 2, 4, 8)
  }
  return cv.toDataURL()
})
const art = (i, w) =>
  '<img alt="" class="art" width="' +
  w +
  '" height="' +
  w +
  '" src="' +
  images[i % 4] +
  '">'
const query = new URLSearchParams(location.search)
function index(key, max) {
  const value = Number(query.get(key))
  return Number.isInteger(value) && value >= 0 && value <= max ? value : 0
}
let theme = index('theme', 4),
  mode = index('mode', 3),
  page = index('page', 13),
  playing = true,
  liked = true
const titles = [
  '推荐',
  '曲库',
  '专辑详情',
  '迷你播放条',
  '正在播放',
  '同步歌词',
  '队列',
  '搜索',
  '搜索结果',
  '离线',
  '设置',
  '连接',
  '我的',
  '加载中',
]
const files = [
  'first',
  'albums',
  'album-detail',
  'mini',
  'player',
  'lyrics',
  'queue',
  'search',
  'results',
  'offline',
  'settings',
  'setup',
  'nav',
  'homecheck',
]
const names = [
  '夜行列车',
  '岛屿来信',
  '星际漫游',
  '落日信号',
  '晚风',
  '夜间航线',
]
const artists = ['NEON BAY', 'LOW TIDE', 'COSMO CLUB', 'ECHO PARK']
const act = (i, ic, label) =>
  '<button class="action" aria-label="' +
  label +
  '" data-page="' +
  i +
  '">' +
  icon(ic, 22) +
  '</button>'
const status =
  '<div class="status spread"><span>18:26</span><span class="row">' +
  icon('signal', 14) +
  icon('battery', 18) +
  '</span></div>'
const logo = '<div class="row logo">' + icon('bars', 26) + 'PIXELDROME</div>'
const header = (t, back = 0, end = '') =>
  '<div class="top spread">' +
  act(back, 'back', '返回') +
  '<span class="title">' +
  t +
  '</span>' +
  (end || '<span style="width:48px"></span>') +
  '</div>'
const section = (s, i, l = '全部') =>
  '<div class="blocktitle spread"><span>' +
  s +
  '</span>' +
  (i === undefined
    ? ''
    : '<button class="muted" data-page="' + i + '">' + l + ' ›</button>') +
  '</div>'
const song = (i = 0) =>
  '<div class="grow"><div class="song cut">' +
  names[i] +
  '</div><div class="sub cut">' +
  artists[i % 4] +
  '</div></div>'
const bottom = (i) =>
  '<div class="bottom spread">' +
  ['推荐', '曲库', '搜索', '我的']
    .map(
      (s, j) =>
        '<button class="stack ' +
        (i === j ? 'active' : '') +
        '" data-page="' +
        [0, 1, 7, 12][j] +
        '">' +
        icon(['home', 'grid', 'find', 'user'][j]) +
        s +
        '</button>',
    )
    .join('') +
  '</div>'
const play = (cls = 'action', w = 24) =>
  '<button data-play class="' +
  cls +
  '" aria-label="' +
  (playing ? '暂停' : '播放') +
  '">' +
  icon(playing ? 'pause' : 'play', w) +
  '</button>'
const heart = () =>
  '<button data-like aria-label="喜欢" aria-pressed="' +
  liked +
  '" class="action ' +
  (liked ? 'love' : 'muted') +
  '">' +
  icon(liked ? 'heart' : 'outline', 24) +
  '</button>'
const mini = () =>
  '<div class="dock row"><button data-page="4" aria-label="打开播放器">' +
  art(0, 48) +
  '</button><button class="grow" style="text-align:left" data-page="4">' +
  song() +
  '</button>' +
  play() +
  act(6, 'queue', '队列') +
  '</div>'
const sleeve = (i) =>
  '<button class="sleeve" data-page="2">' +
  art(i, 112) +
  '<span class="cut">' +
  names[i] +
  '</span><span class="sub cut">' +
  artists[i % 4] +
  '</span></button>'
const track = (i, q = false, active = false) =>
  '<div class="track row ' +
  (active ? 'selected' : '') +
  '">' +
  (q
    ? '<span class="tiny muted">' +
      (active ? icon('bars', 20, 'live') : '0' + (i + 1)) +
      '</span>'
    : art(i, 48)) +
  song(i) +
  '<span class="muted">' +
  ['4:36', '3:21', '5:10', '3:55', '2:41', '3:20'][i] +
  '</span><span class="action muted mid" style="width:40px">' +
  icon('more', 16) +
  '</span></div>'
function screen(i) {
  const list = (html, tab) =>
    '<div class="main">' +
    html +
    '</div>' +
    mini() +
    (tab == null ? '' : bottom(tab))
  const entry = (text, val, target) =>
    '<button class="entry" data-page="' +
    target +
    '">' +
    text +
    '<span class="muted">' +
    val +
    ' ›</span></button>'
  if (i === 0 || i === 13)
    return (
      '<div class="top spread">' +
      logo +
      act(10, 'tune', '设置') +
      '</div>' +
      list(
        i === 13
          ? '<div class="stack empty">' +
              icon('bars', 48, 'accent') +
              '正在加载曲库…</div>'
          : '<div class="row hero">' +
              art(1, 144) +
              '<div class="grow"><div class="muted" style="color:var(--main)">最近播放</div><h3>岛屿来信</h3><div class="muted">LOW TIDE</div><div style="height:14px"></div><button class="key" data-page="4" aria-label="打开播放页">' +
              icon('play') +
              '</button></div></div>' +
              section('随机专辑', 1, '浏览曲库') +
              '<div class="three">' +
              [3, 2, 0].map(sleeve).join('') +
              '</div>' +
              section('随机曲目', 1, '查看更多') +
              track(4) +
              track(5),
        0,
      )
    )
  if (i === 1)
    return (
      '<div class="top spread"><span style="font-size:24px">曲库</span>' +
      act(7, 'find', '搜索') +
      '</div>' +
      list(
        '<div class="smallnav"><button class="active">专辑</button><button>艺术家</button><button>文件夹</button><button>分类</button></div>' +
          section('最新加入', 1, '排序') +
          '<div class="two">' +
          [0, 1, 2, 3].map(sleeve).join('') +
          '</div>',
        1,
      )
    )
  if (i === 2 || i === 3)
    return (
      header('专辑', 1, act(6, 'queue', '队列')) +
      list(
        '<div class="row" style="margin:16px 0">' +
          art(0, 136) +
          '<div><h2 style="font:28px pixel">夜行列车</h2><p>NEON BAY</p><p class="muted" style="margin-top:12px">2026 · 11 首</p></div></div><div class="row" style="margin:24px 0"><button class="key grow" data-page="4">' +
          icon('play') +
          '全部播放</button><button class="minor">收藏</button><button class="minor">更多</button></div>' +
          names.map((s, j) => track(j, false, j === 0)).join(''),
      )
    )
  if (i === 4 || i === 5)
    return (
      header(playing ? '正在播放' : '已暂停', 0, act(6, 'queue', '队列')) +
      '<div class="player"><button class="cover mid" aria-label="切换歌词" data-page="' +
      (i === 4 ? 5 : 4) +
      '">' +
      (i === 4
        ? art(0, 296)
        : '<div class="lyric">窗边还留着星光<br>街灯一盏一盏<b>列车穿过蓝色的夜</b>海风追上了月台<br>下一站是清晨</div>') +
      '</button>' +
      '<div class="spread"><div><h2>夜行列车</h2><div class="muted">NEON BAY　·　FLAC  960K</div></div>' +
      heart() +
      '</div>' +
      '<div class="mid" style="gap:5px;height:44px;align-items:end">' +
      [2, 4, 6, 4, 3, 6, 8, 5, 3, 2, 4, 6, 4, 2, 3, 1]
        .map(
          (h) =>
            '<span style="width:15px;background:var(--aux);border-top:4px solid var(--main);height:' +
            (playing ? h * 5 : 4) +
            'px"></span>',
        )
        .join('') +
      '</div>' +
      '<div><div class="timeline">' +
      Array.from(
        { length: 36 },
        (_, j) =>
          '<i class="' + (j < 12 ? 'lit' : j === 12 ? 'head' : '') + '"></i>',
      ).join('') +
      '</div><div class="spread tiny"><span>1:32</span><span>4:36</span></div></div>' +
      '<div class="transport row">' +
      icon('prev', 30) +
      play('key', 32) +
      icon('next', 30) +
      '</div>' +
      '<div class="mode spread"><span>随机</span><span>循环</span><span>定时</span><button class="row accent" data-page="' +
      (i === 4 ? 5 : 4) +
      '">' +
      icon('note', 16) +
      (i === 4 ? '歌词' : '封面') +
      '</button></div></div>'
    )

  if (i === 6)
    return (
      header('播放队列 · 6', 4) +
      list(
        section('正在播放') +
          track(0, true, true) +
          section('接下来') +
          names
            .slice(1)
            .map((s, j) => track(j + 1, true))
            .join('') +
          '<div class="spread" style="margin:24px 0"><button class="key">保存为歌单</button><button class="danger">清空队列</button></div>',
      )
    )
  if (i === 7 || i === 8)
    return (
      '<div class="top spread"><span style="font-size:24px">搜索</span></div>' +
      list(
        '<button class="field" style="width:100%" data-page="' +
          (i === 7 ? 8 : 7) +
          '">' +
          icon('find') +
          (i === 7 ? '<span class="muted">歌曲、专辑或艺术家</span>' : '夜行') +
          '</button>' +
          (i === 7
            ? '<div class="stack empty">' +
              icon('find', 48, 'accent') +
              '搜索你的音乐<div class="muted">同时查找曲库与已授权的本地歌曲</div></div>'
            : section('曲目') +
              track(0, false, true) +
              track(5) +
              section('专辑') +
              '<div class="two">' +
              sleeve(0) +
              '</div>' +
              section('艺术家') +
              entry('NEON BAY', '1 张专辑', 1)),
        2,
      )
    )
  if (i === 9)
    return (
      header('离线', 12) +
      list(
        '<div class="stack empty">' +
          icon('down', 52, 'accent') +
          '还没有离线音乐<div class="muted">从专辑或歌单下载，断网也能听。</div><button class="key" data-page="1">去曲库</button></div>',
      )
    )
  if (i === 10)
    return (
      header('设置', 12) +
      '<div class="main settings">' +
      section('外观 · 主题') +
      '<div class="samples">' +
      palettes
        .map(
          (p, j) =>
            '<button data-theme="' +
            j +
            '" style="background:' +
            p.panel +
            ';color:' +
            p.text +
            ';border-color:' +
            (theme === j ? p.main : p.line) +
            '"><div class="swatch">' +
            ['main', 'aux', 'live', 'heart']
              .map((r) => '<i style="background:' + p[r] + '"></i>')
              .join('') +
            '</div><div class="spread">' +
            p.name +
            (theme === j ? icon('tick', 16) : '') +
            '</div></button>',
        )
        .join('') +
      '</div>' +
      section('显示与声音') +
      entry('扫描线', '开', 10) +
      entry('界面音效', '关', 10) +
      entry('语言', '简体中文', 10) +
      section('播放与存储') +
      entry('流媒体音质', '原音质', 10) +
      entry('缓存', '190 / 512 MB', 10) +
      entry('服务器', '已连接', 10) +
      '</div>'
    )
  if (i === 11)
    return (
      '<div class="main" style="padding:64px 24px"><div class="mid">' +
      logo +
      '</div><div class="center muted" style="margin:16px 0 56px">音乐，一次一个像素。</div><div>连接音乐服务器</div><br>' +
      ['服务器地址', '用户名', '密码']
        .map(
          (s, j) =>
            '<label class="muted">' +
            s +
            '</label><div class="field muted">' +
            (j ? '' : 'https://') +
            '</div>',
        )
        .join('') +
      '<button class="key" style="width:100%;margin-top:16px" data-page="0">' +
      icon('play', 16) +
      '连接并进入</button></div>'
    )
  return (
    '<div class="top spread"><span style="font-size:24px">我的</span>' +
    act(10, 'tune', '设置') +
    '</div>' +
    list(
      section('我的音乐') +
        entry('喜欢的歌曲', '', 8) +
        entry('收藏的专辑', '', 1) +
        entry('播放列表', '', 6) +
        section('设备') +
        entry('本地音乐', '', 1) +
        entry('离线', '', 9) +
        section('偏好') +
        entry('设置', palettes[theme].name, 10),
      3,
    )
  )
}
const reviews = [
  [
    '先让人看到音乐',
    '首页两排有 14 个同形按钮。推荐、排序和页面入口混在一起，第二排右侧的入口没有滑动提示。长专辑名被拆成数行。',
    '保留三组推荐，将最近播放放大成可续听的首卡。底部四区常驻，随机专辑与随机曲目各留一个操作。',
  ],
  [
    '让封面形成同一条基线',
    '专辑名称有的占一行，有的占两行，艺术家位置随之跳动。封面投影与标题争夺注意力。',
    '封面正方形，卡片标题统一行数和基线。只有当前项和主控件使用影块。排序与曲库分类分开。',
  ],
  [
    '让曲名优先于次要操作',
    '封面和返回紧贴左边。曲目数写成了「11 张专辑」。全播、收藏、加列表和下载并排占满宽度。',
    '统一 16dp 页边距。主操作保留全播，下载与加列表收进更多。将曲目量词改为「首」。',
  ],
  [
    '把播放状态带到每一页',
    '迷你条存在感弱，缺少播放进度和直接打开队列的入口。无图时封面是空块。',
    '加入顶部细进度条、单独的暂停键与队列入口。曲名区进播放器，保留滑动切歌。',
  ],
  [
    '把舞台留给封面',
    '封面两侧的棕色块比投影更醒目。底部标语和系统手势条重叠，三枚播放按键同样大小。',
    '投影绑定正方形。中心主键放大，上一首和下一首退为图标。频谱仍有 16 段，音质并入副行，标语移到连接页。',
  ],
  [
    '歌词可以被找到',
    '封面切歌词没有明示。歌词页仍有左右大色块，底部标语被截断。',
    '同时支持点封面和点歌词键，切换时固定面板与按钮位置。当前行增大并着主色，其余行用次文色。',
  ],
  [
    '把误操作风险降下来',
    '上移、下移、移除紧挨着。清空和保存都是相同的实色大按钮。',
    '当前曲目单列，行尾更多里放移动与移除。保存为主动作，清空用危险色文字并二次确认。',
  ],
  [
    '空白输入框也要说明用途',
    '搜索标题、框上标签、框下提示重复同一件事，主体留下大片空白。',
    '框内提示搜索对象。无记录时说明搜索来源，有记录时显示可重搜与清除的历史。',
  ],
  [
    '优先展示可直接播放的结果',
    '曲目排在艺术家与专辑后面，在小屏上更难直接播放。',
    '歌曲优先，专辑与艺术家分组，显示本地来源标志。播放中行使用独立形状标识。',
  ],
  [
    '空列表只有一个有效动作',
    '在没有任何离线内容时，「全部播放」仍是最醒目的按钮。',
    '隐藏无效全播，给出下载路径和「去曲库」。下载后恢复全播与曲目行。',
  ],
  [
    '让选项和值一起出现',
    '外观设置横向溢出，LANG 只露半截。中文、英文混排，用户看不全当前值。',
    '主题用带色板和勾选的双列色卡。其余设置按行展示，左侧名称、右侧当前值，无需横滑。',
  ],
  [
    '连接页先解释任务',
    '标题、表单和按钮间距不一。输入框标签小，主按钮「开始游戏」没有说明连接动作。',
    '保留品牌和标语，字段常驻标签，按钮写清「连接并进入」。键盘展开时表单可滚动。',
  ],
  [
    '把个人内容收在一处',
    '这是真机首页横滑后的状态。本地和设置终于可见，喜欢与艺术家又消失了。',
    '我的集中承载喜欢、收藏、歌单、本地和离线。设置也可从推荐页右上角直达。',
  ],
  [
    '加载时保留方向感',
    '等待时只有一行小字，用户难以判断哪部分还在加载。',
    '保留页面骨架、底栏和已有播放状态。当前区域用静态像素图标加文字，失败时原位重试。',
  ],
]
const shot = (i) =>
  window.embeddedShots?.[files[i]] ?? 'shots/' + files[i] + '.png'
const frame = (i, lab, raw = false) =>
  '<div class="frame"><div class="cap"><b>' +
  lab +
  '</b>' +
  (raw
    ? '<a style="color:var(--guide)" target="_blank" href="' +
      shot(i) +
      '">原图 ↗</a>'
    : mode === 0
      ? '<button data-compare="' + i + '">对照真机 ↗</button>'
      : mode === 3
        ? ''
        : '384 × 811') +
  '</div><div class="view">' +
  (raw
    ? '<img src="' + shot(i) + '" alt="' + titles[i] + '真机原图">'
    : '<div class="phone" style="' +
      vars(palettes[theme]) +
      '">' +
      status +
      screen(i) +
      '<div class="gesture mid"></div></div>') +
  '</div></div>'
function contrast(a, b) {
  const lum = (c) =>
    c
      .slice(1)
      .match(/../g)
      .reduce((v, x, i) => {
        const k = parseInt(x, 16) / 255
        return (
          v +
          [0.2126, 0.7152, 0.0722][i] *
            (k <= 0.04045 ? k / 12.92 : ((k + 0.055) / 1.055) ** 2.4)
        )
      }, 0.05)
  return Math.max(lum(a), lum(b)) / Math.min(lum(a), lum(b))
}
function render() {
  const p = palettes[theme]
  document.documentElement.style.setProperty(
    '--guide',
    theme === 4 ? '#F3C592' : p.main,
  )
  $('tabs').innerHTML = ['设计总览', '逐屏对照', '色彩规范']
    .map(
      (x, j) =>
        '<button class="' +
        (mode === j ? 'on' : '') +
        '" data-mode="' +
        j +
        '">' +
        x +
        '</button>',
    )
    .join('')
  $('themes').innerHTML =
    mode === 2
      ? ''
      : palettes
          .map(
            (v, j) =>
              '<button class="chip ' +
              (theme === j ? 'on' : '') +
              '" data-theme="' +
              j +
              '" aria-pressed="' +
              (theme === j) +
              '"><i style="background:' +
              (j === 4 ? v.bg : v.main) +
              '"></i>' +
              v.name +
              '</button>',
          )
          .join('')
  $('title').textContent = [
    '一台掌上像素播放器',
    '对照真机，逐屏改进',
    '五套主题，同一套颜色规则',
  ][mode]
  $('intro').textContent = [
    '选择配色预览三屏。点封面切换歌词，点底栏查看对应页面。',
    '左侧为 v1.14.0 真机图，右侧为设计稿。窄屏优先展示设计稿。',
    '点主题名返回总览。对比度按未叠加扫描线的色值计算，系统取色需另行实测。',
  ][mode]
  if (mode === 3) {
    document.body.classList.add('print')
    $('views').innerHTML =
      '<div class="gallery">' +
      palettes
        .map((v, j) => {
          theme = j
          return frame(4, v.name)
        })
        .join('') +
      '</div>'
  }
  if (mode === 0)
    $('views').innerHTML =
      '<div class="wall">' +
      [0, 4, 10]
        .map((i, j) => frame(i, '0' + (j + 1) + '　' + titles[i]))
        .join('') +
      '</div>'
  if (mode === 1) {
    const [head, problem, fix] = reviews[page]
    const source = [3, 4, 5, 6, 8, 11].includes(page)
      ? '独立测试包 · 测试曲库'
      : '原应用 · 演示曲库'
    $('views').innerHTML =
      '<div class="toolbar">' +
      titles
        .map(
          (t, j) =>
            '<button class="' +
            (j === page ? 'on' : '') +
            '" data-page="' +
            j +
            '">' +
            t +
            '</button>',
        )
        .join('') +
      '</div><div class="compare">' +
      frame(page, '真机 / ' + source, true) +
      frame(page, '提案 / ' + p.name) +
      '<aside class="note"><div class="eyebrow">SCREEN ' +
      String(page + 1).padStart(2, '0') +
      ' / 14</div><h2>' +
      head +
      '</h2><h3>真机观察</h3><p>' +
      problem +
      '</p><h3>设计调整</h3><p>' +
      fix +
      '</p><button class="chip" style="margin-top:24px" data-page="' +
      ((page + 1) % titles.length) +
      '">下一屏 →</button></aside></div>'
  }
  if (mode === 2)
    $('views').innerHTML =
      '<div class="paletteGrid">' +
      palettes
        .map(
          (v, j) =>
            '<section style="background:' +
            v.bg +
            ';color:' +
            v.text +
            '"><button style="color:' +
            v.main +
            '" data-pick="' +
            j +
            '">' +
            v.name +
            ' ↗</button>' +
            roles
              .map(
                (k, n) =>
                  '<div class="token"><i style="background:' +
                  v[k] +
                  '"></i>' +
                  labels[n] +
                  '<span>' +
                  v[k] +
                  '</span></div>',
              )
              .join('') +
            '<hr><div class="token">次文 / 选中底<span>' +
            contrast(v.dim, v.raised).toFixed(2) +
            '</span></div><div class="token">键面字 / 主色<span>' +
            contrast(v.ink, v.main).toFixed(2) +
            '</span></div></section>',
        )
        .join('') +
      '</div>'
  fit()
}
function fit() {
  document
    .querySelectorAll('.phone')
    .forEach(
      (el) =>
        (el.style.transform =
          'scale(' +
          el.parentElement.getBoundingClientRect().width / 384 +
          ')'),
    )
}
window.addEventListener('resize', fit)
document.addEventListener('click', (e) => {
  const link = e.target.closest('a')
  if (
    link &&
    link.getAttribute('href') === 'README.zh-CN.md' &&
    $('fullSpec')
  ) {
    e.preventDefault()
    $('fullSpec').showModal()
    return
  }
  const b = e.target.closest('button')
  if (!b) return
  const d = b.dataset
  if ('mode' in d) mode = +d.mode
  else if ('theme' in d) theme = +d.theme
  else if ('pick' in d) {
    theme = +d.pick
    mode = 0
  } else if ('page' in d || 'compare' in d) {
    mode = 1
    page = +(d.page ?? d.compare)
  } else if ('play' in d) playing = !playing
  else if ('like' in d) liked = !liked
  else return
  render()
})
render()
