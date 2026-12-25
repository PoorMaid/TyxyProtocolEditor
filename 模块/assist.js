(function () {
  if (window.__tyxyAssist) { return; }
  window.__tyxyAssist = 1;
  if (window.__tyxyBoxOn && window.__tyxyJsBall !== 1) { return; }

  var LABEL = {
    score: '分数', best: '最高分', coins: '金币', coin: '金币', money: '金币', gold: '金币',
    dust: '粉尘', shard: '碎片', sand: '星沙', hp: '生命', health: '生命', lives: '命数',
    energy: '能量', mana: '法力', wave: '波数', round: '回合', kills: '击杀', combo: '连击',
    maxcombo: '最大连击', level: '等级', lv: '等级', exp: '经验', xp: '经验', shield: '护盾',
    shieldmax: '护盾上限', armor: '护甲', crit: '暴击', damage: '伤害', dmg: '伤害',
    speed: '速度', time: '时间', rgot: '已收集', rtarget: '目标', games: '局数',
    bestdist: '最远', dist: '距离', mult: '倍率', power: '战力'
  };
  var HIT = /(score|point|coin|gold|money|dust|shard|hp|health|lives|energy|mana|wave|round|kill|combo|level|exp|xp|shield|armor|crit|dmg|damage|speed|mult|power)/i;
  var SKIP = /^(window|self|top|parent|frames|document|navigator|location|history|screen|console|performance|crypto|localStorage|sessionStorage|indexedDB|caches|CSS|Math|JSON|Reflect|Intl|Atomics|WebAssembly|webkit|chrome|speechSynthesis|visualViewport|__tyxy|__tyxyAssist|__tyxyLifts)$/;
  var NAME0 = ['G', 'meta', 'META', 'P', 'state', 'S', 'game', 'g', 'w', 'world', 'player', 'data', 'save', 'stats', 'run', 'prog', 'hero', 'ui', 'gameState', 'GS'];

  function nameList() {
    var out = [];
    var src = window.__tyxyNames;
    if (src && src.length) {
      for (var i = 0; i < src.length && i < 90; i++) { out.push(src[i]); }
    }
    for (var j = 0; j < NAME0.length; j++) {
      if (out.indexOf(NAME0[j]) < 0) { out.push(NAME0[j]); }
    }
    return out;
  }

  function roots() {
    var r = [];
    var used = [];
    var ns = nameList();
    for (var i = 0; i < ns.length; i++) {
      var o = liftGet(ns[i]);
      if (o && !seenAt(used, o)) {
        used.push(o);
        r.push({ o: o, n: ns[i] });
      }
    }
    var keys;
    try { keys = Object.keys(window); } catch (e) { keys = []; }
    for (var j = 0; j < keys.length; j++) {
      var k = keys[j];
      if (!k || SKIP.test(k) || k.indexOf('__tyxy') === 0) { continue; }
      var v;
      try { v = window[k]; } catch (e) { continue; }
      if (isObj(v) && !seenAt(used, v)) {
        used.push(v);
        r.push({ o: v, n: k });
      }
    }
    return r;
  }

  var MAXNODE = 6000;
  var MAXDEPTH = 4;
  var MAXSHOW = 200;

  var found = [];
  var cur = [];
  var frozen = [];
  var tab = 'quick';
  var open = false;
  var all = false;
  var tried = 0;
  var watch = 0;
  var lastQuery = '';
  var lastType = 'auto';

  var $ball, $wrap, $body, $tabs, $foot, $toast, $modal;

  function isNode(v) {
    return typeof Node !== 'undefined' && v instanceof Node;
  }

  function isObj(v) {
    return v && typeof v === 'object' && !isNode(v);
  }

  function label(k) {
    var s = String(k);
    return LABEL[s] || LABEL[s.toLowerCase()] || null;
  }

  function seenAt(arr, o) {
    for (var i = 0; i < arr.length; i++) { if (arr[i] === o) { return true; } }
    return false;
  }

  function num(v) {
    return typeof v === 'number' && isFinite(v);
  }

  function fmt(v) {
    if (typeof v === 'number') {
      return Math.abs(v) >= 1000 ? String(Math.round(v)) : String(Math.round(v * 1000) / 1000);
    }
    if (typeof v === 'string') { return '"' + (v.length > 14 ? v.slice(0, 14) + '…' : v) + '"'; }
    if (typeof v === 'boolean') { return v ? 'true' : 'false'; }
    if (v === null) { return 'null'; }
    if (isObj(v)) { return Array.isArray(v) ? '[' + v.length + ']' : '{…}'; }
    return String(v);
  }

  function liftGet(n) {
    var ls = window.__tyxyLifts;
    if (!ls || !ls.length) { return null; }
    for (var i = 0; i < ls.length && i < 32; i++) {
      var v = null;
      try { v = ls[i](n); } catch (e) { v = null; }
      if (isObj(v)) { return v; }
    }
    return null;
  }

  function traverse(fn, filter) {
    var q = [];
    var rs = roots();
    for (var i = 0; i < rs.length; i++) {
      q.push({ o: rs[i].o, p: rs[i].n, d: 1 });
    }
    var seen = [];
    var n = 0;
    while (q.length && n < MAXNODE) {
      var c = q.shift();
      n++;
      var ks;
      try { ks = Object.keys(c.o); } catch (e) { continue; }
      for (var j = 0; j < ks.length; j++) {
        var kk = ks[j];
        var vv;
        try { vv = c.o[kk]; } catch (e) { continue; }
        var path = c.p + '.' + kk;
        if (typeof vv === 'number') {
          if (!filter || filter(vv)) { fn(c.o, kk, vv, path); }
        } else if (isObj(vv) && c.d < MAXDEPTH) {
          if (seenAt(seen, vv)) { continue; }
          seen.push(vv);
          q.push({ o: vv, p: path, d: c.d + 1 });
        }
      }
    }
    return n;
  }

  function groupScan() {
    found = [];
    var rs = roots();
    for (var i = 0; i < rs.length; i++) {
      var o = rs[i].o;
      var fs = [];
      var ks;
      try { ks = Object.keys(o); } catch (e) { ks = []; }
      for (var j = 0; j < ks.length; j++) {
        var v;
        try { v = o[ks[j]]; } catch (e) { continue; }
        if (num(v) && (label(ks[j]) || HIT.test(ks[j]) || all)) { fs.push(ks[j]); }
      }
      if (fs.length < 2) { continue; }
      found.push({ name: rs[i].n, obj: o, fields: fs, lift: true });
    }
    found.sort(function (x, y) { return y.fields.length - x.fields.length; });
  }

  function el(tag, css, text) {
    var d = document.createElement(tag);
    if (css) { d.style.cssText = css; }
    if (text !== undefined && text !== null) { d.textContent = text; }
    return d;
  }

  function btn(text, fn, cls) {
    var b = el('div', 'display:inline-flex;align-items:center;justify-content:center;padding:6px 10px;' +
      'border-radius:9px;font-size:11px;cursor:pointer;user-select:none;margin:0 6px 6px 0;' +
      'background:' + (cls === 'p' ? '#4CE0B3' : '#16232E') + ';color:' + (cls === 'p' ? '#06231B' : '#A9BCCB') + ';' +
      'border:1px solid ' + (cls === 'p' ? '#4CE0B3' : '#25394A') + ';' + (cls === 'd' ? 'color:#FF7B72;border-color:#4A2A2C;' : ''));
    b.textContent = text;
    b.onclick = fn;
    return b;
  }

  function toast(s) {
    if (!$toast) { return; }
    $toast.textContent = s;
    $toast.style.opacity = '1';
    clearTimeout($toast._t);
    $toast._t = setTimeout(function () { $toast.style.opacity = '0'; }, 1400);
  }

  function writeRaw(o, k, raw) {
    var s = String(raw).trim();
    var v;
    if (s === 'true') { v = true; }
    else if (s === 'false') { v = false; }
    else if (s === 'null') { v = null; }
    else if (s !== '' && isFinite(Number(s)) && /^-?\d+(\.\d+)?$/.test(s)) { v = Number(s); }
    else { v = s.replace(/^"|"$/g, ''); }
    try {
      o[k] = v;
      var back = o[k];
      toast(k + ' = ' + fmt(back));
      return true;
    } catch (e) {
      toast('写入失败');
      return false;
    }
  }

  function applyOp(o, k, raw, op) {
    if (op === 'set') { return writeRaw(o, k, raw); }
    var n = Number(String(raw).trim());
    if (!isFinite(n)) { toast('要数字'); return false; }
    var base = 0;
    try { base = o[k]; } catch (e) { }
    if (typeof base !== 'number') { base = 0; }
    var v = op === 'add' ? base + n : base - n;
    try {
      o[k] = Math.round(v * 1000) / 1000;
      toast(k + ' = ' + fmt(o[k]));
      return true;
    } catch (e) {
      toast('写入失败');
      return false;
    }
  }

  function ask(title, val, onOk) {
    closeModal();
    $modal = el('div', 'position:fixed;left:50%;top:34%;transform:translate(-50%,-50%);width:min(286px,82vw);' +
      'background:#101A22;border:1px solid #2A3F50;border-radius:14px;padding:14px;z-index:2147483600;' +
      'box-shadow:0 12px 40px #000C;font-family:-apple-system,"PingFang SC",sans-serif;');
    $modal.appendChild(el('div', 'font-size:10px;color:#7E93A5;margin-bottom:8px;line-height:1.5;', title));
    var inp = el('input', 'width:100%;box-sizing:border-box;background:#0A1218;border:1px solid #25394A;border-radius:9px;' +
      'color:#E9F2F8;font-size:15px;padding:9px 10px;outline:none;');
    inp.type = 'text';
    inp.value = val === undefined || val === null ? '' : String(val);
    $modal.appendChild(inp);
    $modal.appendChild(el('div', 'font-size:9px;color:#4E6473;margin-top:6px;line-height:1.5;',
      '数字直接写；true / false 改开关；其他文字当字符串写'));
    var bar = el('div', 'display:flex;justify-content:flex-end;flex-wrap:wrap;margin-top:10px;');
    bar.appendChild(btn('取消', closeModal));
    bar.appendChild(btn('＋', function () { var v = inp.value; closeModal(); onOk(v, 'add'); }));
    bar.appendChild(btn('－', function () { var v = inp.value; closeModal(); onOk(v, 'sub'); }));
    bar.appendChild(btn('写入', function () { var v = inp.value; closeModal(); onOk(v, 'set'); }, 'p'));
    $modal.appendChild(bar);
    document.body.appendChild($modal);
    setTimeout(function () { try { inp.focus(); } catch (e) { } }, 60);
  }

  function closeModal() {
    if ($modal && $modal.parentNode) { $modal.parentNode.removeChild($modal); }
    $modal = null;
  }

  function rowLine(pathText, valText, acts) {
    var r = el('div', 'display:flex;align-items:center;padding:7px 0;border-bottom:1px solid #16232E;');
    var left = el('div', 'flex:1;min-width:0;');
    left.appendChild(el('div', 'font-size:10px;color:#5F7486;white-space:nowrap;overflow:hidden;text-overflow:ellipsis;', pathText));
    left.appendChild(el('div', 'font-size:13px;color:#E9F2F8;font-variant-numeric:tabular-nums;', valText));
    r.appendChild(left);
    var box = el('div', 'display:flex;align-items:center;');
    for (var i = 0; i < acts.length; i++) { box.appendChild(acts[i]); }
    r.appendChild(box);
    return r;
  }

  function mini(text, fn, color) {
    var b = el('div', 'padding:5px 8px;margin-left:6px;border-radius:8px;font-size:10px;cursor:pointer;' +
      'background:#16232E;color:' + (color || '#A9BCCB') + ';border:1px solid #25394A;user-select:none;white-space:nowrap;');
    b.textContent = text;
    b.onclick = fn;
    return b;
  }

  function renderQuick(box) {
    groupScan();
    var head = el('div', 'font-size:10px;color:#5F7486;padding:2px 0 8px;',
      '扫到 ' + found.length + ' 组 · ' + (found.length ? '闭包/全局活对象' : '打开一局再点重扫'));
    box.appendChild(head);
    for (var i = 0; i < found.length; i++) {
      var g = found[i];
      box.appendChild(el('div', 'font-size:11px;color:#4CE0B3;font-weight:600;margin:10px 0 2px;', g.name));
      for (var j = 0; j < g.fields.length; j++) {
        (function (obj, f) {
          var acts = [
            mini('改', function () {
              ask(g.name + '.' + f + '（' + (label(f) || f) + '）', obj[f], function (v, op) {
                applyOp(obj, f, v, op); render();
              });
            }, '#4CE0B3'),
            mini('锁', function () {
              toggleFreeze(obj, f, g.name + '.' + f);
              render();
            }, isFrozen(obj, f) ? '#FFD36E' : '#A9BCCB')
          ];
          box.appendChild(rowLine(g.name + '.' + f + (label(f) ? ' · ' + label(f) : ''), fmt(obj[f]), acts));
        })(g.obj, g.fields[j]);
      }
    }
  }

  function renderSearch(box) {
    var card = el('div', 'background:#0E1820;border:1px solid #1E2E3B;border-radius:12px;padding:12px;margin-bottom:10px;');
    var inp = el('input', 'width:100%;box-sizing:border-box;background:#0A1218;border:1px solid #25394A;' +
      'border-radius:9px;color:#E9F2F8;font-size:15px;padding:9px 11px;outline:none;');
    inp.type = 'text';
    inp.value = lastQuery;
    inp.placeholder = '输入数值，例 100';
    card.appendChild(inp);
    var types = el('div', 'display:flex;margin-top:8px;');
    var tAuto = mini('自动', function () { lastType = 'auto'; paint(); }, lastType === 'auto' ? '#4CE0B3' : '#A9BCCB');
    var tInt = mini('整数', function () { lastType = 'int'; paint(); }, lastType === 'int' ? '#4CE0B3' : '#A9BCCB');
    var tFlt = mini('小数', function () { lastType = 'float'; paint(); }, lastType === 'float' ? '#4CE0B3' : '#A9BCCB');
    function paint() {
      tAuto.style.color = lastType === 'auto' ? '#4CE0B3' : '#A9BCCB';
      tInt.style.color = lastType === 'int' ? '#4CE0B3' : '#A9BCCB';
      tFlt.style.color = lastType === 'float' ? '#4CE0B3' : '#A9BCCB';
    }
    types.appendChild(tAuto); types.appendChild(tInt); types.appendChild(tFlt);
    card.appendChild(types);
    var bar = el('div', 'display:flex;flex-wrap:wrap;margin-top:6px;');
    bar.appendChild(btn('新搜索', function () {
      lastQuery = inp.value;
      doSearch(Number(inp.value), lastType);
    }, 'p'));
    bar.appendChild(btn('再次搜索', function () {
      var v = Number(inp.value);
      refine(function (x) { return near(x, v); }, '= ' + v);
    }));
    card.appendChild(bar);
    box.appendChild(card);

    var card2 = el('div', 'background:#0E1820;border:1px solid #1E2E3B;border-radius:12px;padding:12px;');
    card2.appendChild(el('div', 'font-size:10px;color:#5F7486;margin-bottom:8px;', '模糊筛选（对上一次的 ' + cur.length + ' 个结果）'));
    var g1 = el('div', 'display:flex;flex-wrap:wrap;');
    g1.appendChild(btn('变小了', function () { refine(function (x, old) { return x < old; }, '变小'); }));
    g1.appendChild(btn('变大了', function () { refine(function (x, old) { return x > old; }, '变大'); }));
    g1.appendChild(btn('没变', function () { refine(function (x, old) { return x === old; }, '没变'); }));
    g1.appendChild(btn('变了', function () { refine(function (x, old) { return x !== old; }, '变了'); }));
    card2.appendChild(g1);
    var g2 = el('div', 'display:flex;flex-wrap:wrap;margin-top:2px;');
    g2.appendChild(btn('清空结果', function () { cur = []; tab = 'result'; render(); }, 'd'));
    card2.appendChild(g2);
    box.appendChild(card2);

    box.appendChild(el('div', 'font-size:10px;color:#5F7486;line-height:1.7;padding:4px 2px;',
      '当前 ' + cur.length + ' 个结果。搜索范围是 window 下的活对象，深度 ' + MAXDEPTH + ' 层，节点上限 ' + MAXNODE + '。'));
  }

  function near(a, b) {
    if (lastType === 'int') { return Math.abs(a - b) < 0.0001; }
    return Math.abs(a - b) < 0.011;
  }

  function doSearch(v, type) {
    if (!isFinite(v)) { toast('请输入数值'); return; }
    cur = [];
    var n = traverse(function (o, k, val, path) {
      if (cur.length > 4000) { return; }
      var hit = type === 'int' ? Math.abs(val - v) < 0.0001 : Math.abs(val - v) < 0.011;
      if (hit) { cur.push({ o: o, k: k, v: val, path: path }); }
    });
    tab = 'result';
    render();
    toast('扫 ' + n + ' 节点，命中 ' + cur.length);
  }

  function refine(fn, name) {
    var out = [];
    for (var i = 0; i < cur.length; i++) {
      var r = cur[i];
      var now;
      try { now = r.o[r.k]; } catch (e) { continue; }
      if (!num(now)) { continue; }
      if (fn(now, r.v)) { r.v = now; out.push(r); }
    }
    cur = out;
    render();
    toast(name + ' 后剩 ' + cur.length);
  }

  function renderResult(box) {
    var head = el('div', 'display:flex;align-items:center;padding:2px 0 8px;');
    head.appendChild(el('div', 'flex:1;font-size:11px;color:#4CE0B3;', '结果 ' + cur.length));
    box.appendChild(head);
    var bar = el('div', 'display:flex;flex-wrap:wrap;margin-bottom:6px;');
    bar.appendChild(btn('全部 +1', function () { bulk(1); }));
    bar.appendChild(btn('全部 -1', function () { bulk(-1); }));
    bar.appendChild(btn('全部 +100', function () { bulk(100); }));
    bar.appendChild(btn('全部 -100', function () { bulk(-100); }));
    bar.appendChild(btn('全部 ×2', function () { bulkMul(2); }));
    bar.appendChild(btn('全部 ÷2', function () { bulkMul(0.5); }));
    bar.appendChild(btn('全部写入', function () {
      ask('把 ' + cur.length + ' 个结果都写成同一个值', '', function (v) {
        for (var i = 0; i < cur.length; i++) { writeRaw(cur[i].o, cur[i].k, v); }
        render();
      });
    }));
    bar.appendChild(btn('全部冻结', function () {
      for (var i = 0; i < cur.length && i < 60; i++) { toggleFreeze(cur[i].o, cur[i].k, cur[i].path, true); }
      render();
    }));
    bar.appendChild(btn('清空', function () { cur = []; render(); }, 'd'));
    box.appendChild(bar);
    if (cur.length === 0) {
      box.appendChild(el('div', 'font-size:10px;color:#7E93A5;line-height:1.7;padding:10px 0;',
        '还没有结果。去「搜索」页输入一个屏幕上能看到的数字，搜索范围是整个页面内存。'));
      return;
    }
    if (cur.length > MAXSHOW) {
      box.appendChild(el('div', 'font-size:10px;color:#FFD36E;padding:2px 0 6px;', '只显示前 ' + MAXSHOW + ' 个，先用「再次搜索」缩小范围'));
    }
    for (var i = 0; i < cur.length && i < MAXSHOW; i++) {
      (function (r) {
        var acts = [
          mini('−1', function () { applyOp(r.o, r.k, 1, 'sub'); render(); }),
          mini('+1', function () { applyOp(r.o, r.k, 1, 'add'); render(); }),
          mini('改', function () {
            ask(r.path, r.o[r.k], function (v, op) { applyOp(r.o, r.k, v, op); render(); });
          }, '#4CE0B3'),
          mini('锁', function () { toggleFreeze(r.o, r.k, r.path); render(); },
            isFrozen(r.o, r.k) ? '#FFD36E' : '#A9BCCB')
        ];
        box.appendChild(rowLine(r.path, fmt(r.o[r.k]), acts));
      })(cur[i]);
    }
  }

  function bulk(n) {
    for (var i = 0; i < cur.length; i++) {
      var r = cur[i];
      try {
        if (num(r.o[r.k])) { r.o[r.k] = r.o[r.k] + n; }
      } catch (e) { }
    }
    render();
    toast('全部 ' + (n > 0 ? '+' : '-') + Math.abs(n));
  }

  function bulkMul(f) {
    for (var i = 0; i < cur.length; i++) {
      var r = cur[i];
      try {
        if (num(r.o[r.k])) { r.o[r.k] = r.o[r.k] * f; }
      } catch (e) { }
    }
    render();
    toast('全部 ×' + f);
  }

  function isFrozen(o, k) {
    for (var i = 0; i < frozen.length; i++) {
      if (frozen[i].o === o && frozen[i].k === k) { return true; }
    }
    return false;
  }

  function toggleFreeze(o, k, path, force) {
    for (var i = 0; i < frozen.length; i++) {
      if (frozen[i].o === o && frozen[i].k === k) {
        clearInterval(frozen[i].t);
        frozen.splice(i, 1);
        return;
      }
    }
    if (force === true && isFrozen(o, k)) { return; }
    var rec = { o: o, k: k, v: o[k], path: path };
    rec.t = setInterval(function () {
      try { rec.o[rec.k] = rec.v; } catch (e) { }
    }, 60);
    frozen.push(rec);
  }

  function renderFrozen(box) {
    box.appendChild(el('div', 'font-size:11px;color:#4CE0B3;padding:2px 0 8px;', '冻结 ' + frozen.length));
    var bar = el('div', 'display:flex;flex-wrap:wrap;');
    bar.appendChild(btn('全部解除', function () {
      for (var i = 0; i < frozen.length; i++) { clearInterval(frozen[i].t); }
      frozen = [];
      render();
    }, 'd'));
    box.appendChild(bar);
    if (frozen.length === 0) {
      box.appendChild(el('div', 'font-size:10px;color:#7E93A5;line-height:1.7;padding:10px 0;', '没有冻结的地址。'));
      return;
    }
    for (var i = 0; i < frozen.length; i++) {
      (function (r) {
        var acts = [
          mini('改', function () {
            ask(r.path, r.v, function (v) {
              var s = String(v).trim();
              if (isFinite(Number(s)) && s !== '') { r.v = Number(s); }
              render();
            });
          }, '#4CE0B3'),
          mini('解除', function () { clearInterval(r.t); frozen.splice(frozen.indexOf(r), 1); render(); }, '#FF7B72')
        ];
        box.appendChild(rowLine(r.path + '（锁 ' + fmt(r.v) + '）', fmt(r.o[r.k]), acts));
      })(frozen[i]);
    }
  }

  function renderBrowse(box) {
    box.appendChild(el('div', 'font-size:10px;color:#5F7486;line-height:1.6;padding:2px 0 8px;',
      '点名字展开，点值可直接改。装备、背包、数量这类都在对象树里。'));
    var keys;
    try { keys = Object.keys(window); } catch (e) { keys = []; }
    for (var i = 0; i < keys.length; i++) {
      var k = keys[i];
      if (SKIP.test(k) || k.indexOf('__tyxy') === 0) { continue; }
      var v;
      try { v = window[k]; } catch (e) { continue; }
      if (!isObj(v)) { continue; }
      box.appendChild(node(v, k, 1));
    }
  }

  function node(o, name, depth) {
    var wrap = el('div', 'border-bottom:1px solid #132029;');
    var head = el('div', 'display:flex;align-items:center;padding:6px 0;cursor:pointer;');
    var t = el('div', 'flex:1;font-size:11px;color:' + (depth === 1 ? '#4CE0B3' : '#8FA6B8') + ';', name);
    head.appendChild(t);
    head.appendChild(el('div', 'font-size:9px;color:#4E6473;', Array.isArray(o) ? '[' + o.length + ']' : '{}'));
    var body = el('div', 'display:none;padding-left:10px;');
    wrap.appendChild(head);
    wrap.appendChild(body);
    var built = false;
    head.onclick = function () {
      var show = body.style.display === 'none';
      body.style.display = show ? 'block' : 'none';
      if (show && !built) {
        built = true;
        build(body, o, name, depth);
      }
    };
    return wrap;
  }

  function build(body, o, prefix, depth) {
    var ks;
    try { ks = Object.keys(o); } catch (e) { return; }
    if (ks.length > 400) { ks = ks.slice(0, 400); }
    for (var i = 0; i < ks.length; i++) {
      var k = ks[i];
      var v;
      try { v = o[k]; } catch (e) { continue; }
      var path = prefix + '.' + k;
      if (isObj(v) && depth < 4) {
        body.appendChild(node(v, k, depth + 1));
      } else if (isObj(v)) {
        body.appendChild(rowLine(path, fmt(v), []));
      } else {
        var acts = [mini('改', function (k2, v2, p2) {
          return function () {
            ask(p2, v2, function (nv, op) { applyOp(o, k2, nv, op); render(); });
          };
        }(k, v, path), '#4CE0B3')];
        body.appendChild(rowLine(k, fmt(v), acts));
      }
    }
  }

  function render() {
    if (!$body) { return; }
    $body.innerHTML = '';
    for (var i = 0; i < $tabs.length; i++) {
      var on = $tabs[i].key === tab;
      $tabs[i].el.style.color = on ? '#4CE0B3' : '#6C8398';
      $tabs[i].el.style.borderBottom = on ? '2px solid #4CE0B3' : '2px solid transparent';
    }
    if (tab === 'quick') { renderQuick($body); }
    else if (tab === 'search') { renderSearch($body); }
    else if (tab === 'result') { renderResult($body); }
    else if (tab === 'frozen') { renderFrozen($body); }
    else { renderBrowse($body); }
  }

  function buildUI() {
    $ball = el('div', 'position:fixed;right:10px;top:96px;width:42px;height:42px;border-radius:50%;' +
      'background:#4CE0B3;color:#06231B;font:600 15px -apple-system,"PingFang SC",sans-serif;' +
      'display:none;align-items:center;justify-content:center;z-index:2147483000;box-shadow:0 4px 16px #0009;' +
      'user-select:none;');
    $ball.textContent = '蜥';
    try { $ball.id = '__tyxyBall'; } catch (ea) {}
    document.body.appendChild($ball);

    $wrap = el('div', 'position:fixed;left:0;right:0;bottom:0;height:82vh;background:#080D11;z-index:2147482990;' +
      'display:none;flex-direction:column;border-radius:16px 16px 0 0;border-top:1px solid #23323E;' +
      'box-shadow:0 -10px 30px #000B;font-family:-apple-system,"PingFang SC",sans-serif;');

    var head = el('div', 'display:flex;align-items:center;padding:12px 14px 8px;background:#0B1218;');
    head.appendChild(el('div', 'flex:1;font-size:14px;color:#E9F2F8;font-weight:600;', '内存修改器'));
    var re = mini('重扫', function () { groupScan(); render(); toast('重扫 ' + found.length + ' 组'); });
    var sw = mini('全部', function () { all = !all; render(); }, all ? '#4CE0B3' : '#A9BCCB');
    var cl = mini('关闭', function () { open = false; $wrap.style.display = 'none'; }, '#FF7B72');
    head.appendChild(re); head.appendChild(sw); head.appendChild(cl);
    $wrap.appendChild(head);

    $tabs = [];
    var tabBar = el('div', 'display:flex;background:#0B1218;padding:0 8px;');
    var defs = [['quick', '常用'], ['search', '搜索'], ['result', '结果'], ['frozen', '冻结'], ['browse', '浏览']];
    for (var i = 0; i < defs.length; i++) {
      (function (key) {
        var t = el('div', 'flex:1;text-align:center;padding:9px 0;font-size:12px;color:#6C8398;cursor:pointer;' +
          'border-bottom:2px solid transparent;user-select:none;');
        t.textContent = key === 'quick' ? defs[i][1] : defs[i][1];
        t.onclick = function () { tab = key; render(); };
        tabBar.appendChild(t);
        $tabs.push({ key: key, el: t });
      })(defs[i][0]);
    }
    $wrap.appendChild(tabBar);

    $body = el('div', 'flex:1;overflow-y:auto;-webkit-overflow-scrolling:touch;padding:2px 14px 20px;');
    $wrap.appendChild($body);

    $toast = el('div', 'position:fixed;left:50%;bottom:70px;transform:translateX(-50%);background:#16232E;' +
      'color:#E9F2F8;font-size:11px;padding:7px 14px;border-radius:10px;opacity:0;transition:opacity .2s;' +
      'z-index:2147483500;pointer-events:none;border:1px solid #25394A;');
    $wrap.appendChild($toast);
    document.body.appendChild($wrap);
    try { $wrap.id = '__tyxyJsWrap'; } catch (ec) {}

    $ball.onclick = function () {
      open = !open;
      $wrap.style.display = open ? 'flex' : 'none';
      if (open) { render(); }
    };

    var x0 = 0, y0 = 0, bx = 0, by = 0;
    $ball.addEventListener('touchstart', function (e) {
      var p = e.touches[0];
      x0 = p.clientX; y0 = p.clientY;
      var r = $ball.getBoundingClientRect();
      bx = r.left; by = r.top;
    }, { passive: true });
    $ball.addEventListener('touchmove', function (e) {
      var p = e.touches[0];
      $ball.style.left = Math.max(0, bx + p.clientX - x0) + 'px';
      $ball.style.top = Math.max(0, by + p.clientY - y0) + 'px';
      $ball.style.right = 'auto';
    }, { passive: true });
  }

  function reveal() {
    if (window.__tyxyBoxOn && window.__tyxyJsBall !== 1) {
      try { $ball.style.display = 'none'; if ($wrap) { $wrap.style.display = 'none'; } } catch (eb) {}
      if (watch) { clearInterval(watch); watch = 0; }
      return;
    }
    tried++;
    groupScan();
    if (found.length > 0 || (window.__tyxyLifts && window.__tyxyLifts.length)) {
      $ball.style.display = 'flex';
      if (watch) { clearInterval(watch); watch = 0; }
      return;
    }
    if (tried > 30 && watch) { clearInterval(watch); watch = 0; }
  }

  window.__tyxyStat = function () { groupScan(); return found.length; };
  window.__tyxyNames = function () {
    groupScan();
    var r = [];
    for (var i = 0; i < found.length; i++) { r.push(found[i].name); }
    return r.join(',');
  };
  window.__tyxySearch = function (v) { doSearch(Number(v), 'auto'); return cur.length; };
  window.__tyxyCount = function () { return cur.length; };

  function boot() {
    if (!document.body) { setTimeout(boot, 120); return; }
    buildUI();
    reveal();
    watch = setInterval(reveal, 1200);
  }

  if (document.readyState === 'loading') {
    document.addEventListener('DOMContentLoaded', boot);
  } else {
    boot();
  }
})();