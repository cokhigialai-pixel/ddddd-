/* VN Ultra Hub – tối ưu giao diện Synstack Owner Hub cho điện thoại */
(function () {
  if (window.__vnuhub) { window.__vnuhub.apply(); return; }

  var CSS = [
    /* Ẩn thanh icon ngang (app đã có menu riêng), banner tải xuống & footer marketing */
    '.oh-seqrail{display:none!important}',
    '.view > .hk{display:none!important}',
    'footer.smxs-foot{display:none!important}',
    /* Cảm giác như app native */
    'html,body{-webkit-tap-highlight-color:transparent;overscroll-behavior-y:contain}',
    'body{-webkit-text-size-adjust:100%}',
    /* Chặn zoom khi bấm vào ô nhập trên Android */
    'input,select,textarea{font-size:16px!important}',
    'input[type=checkbox],input[type=radio]{min-width:22px;min-height:22px}',
    /* Thanh cuộn gọn */
    '::-webkit-scrollbar{width:0;height:0}',
    'pre,code{white-space:pre-wrap;word-break:break-word}',
    'img,video,canvas{max-width:100%}'
  ].join('\n');

  function ensureStyle() {
    var s = document.getElementById('vnuhub-style');
    if (!s) {
      s = document.createElement('style');
      s.id = 'vnuhub-style';
      (document.head || document.documentElement).appendChild(s);
    }
    if (s.textContent !== CSS) s.textContent = CSS;
  }

  function sectionTitle() {
    var p = document.querySelector('.oh-seqpanel');
    if (p) {
      var t = (p.innerText || '').split('\n').map(function (x) { return x.trim(); })
        .filter(function (x) { return x && !/pages?$/.test(x); });
      if (t.length) return t[t.length - 1];
    }
    var h = document.querySelector('main h1, main h2');
    return h ? h.innerText.trim() : document.title.replace(/\s*\|\s*Synstack\s*$/, '');
  }

  var lastHref = '', lastTitle = '';
  function report() {
    try {
      var t = sectionTitle();
      if (location.href !== lastHref || t !== lastTitle) {
        lastHref = location.href; lastTitle = t;
        if (window.AndroidHub) AndroidHub.onRoute(location.href, t || '');
      }
    } catch (e) {}
  }

  /* Cho Android biết có được kéo-để-tải-lại hay không (khi đang ở đầu trang) */
  function scrolledParent(el) {
    while (el && el !== document.documentElement) {
      if (el.scrollTop > 0) return true;
      el = el.parentElement;
    }
    return (window.scrollY || document.documentElement.scrollTop) > 0;
  }
  document.addEventListener('touchstart', function (e) {
    try {
      var inModal = e.target.closest && e.target.closest('[role=dialog],dialog,.ohx-pop');
      if (window.AndroidHub) AndroidHub.setCanRefresh(!inModal && !scrolledParent(e.target));
    } catch (_) {}
  }, { passive: true, capture: true });

  /* Link tải file do trang tạo ra (blob:/data:) – WebView không tự tải được */
  document.addEventListener('click', function (e) {
    var a = e.target && e.target.closest ? e.target.closest('a[href]') : null;
    if (!a) return;
    var h = a.getAttribute('href') || '';
    if (/^(blob|data):/i.test(h) && window.AndroidHub) {
      e.preventDefault(); e.stopPropagation();
      window.__vnuhub.saveBlob(a.href, a.getAttribute('download') || '');
    }
  }, true);

  function apply() { ensureStyle(); report(); }

  window.__vnuhub = {
    apply: apply,
    focusSearch: function () {
      var q = document.getElementById('ohub-q');
      if (q) { window.scrollTo({ top: 0, behavior: 'smooth' }); q.focus(); q.click(); return true; }
      return false;
    },
    go: function (hash) {
      if (!hash) {
        var home = document.querySelector('[data-rail="home"]');
        if (home) { home.click(); }
        else { history.replaceState(null, '', location.pathname); location.reload(); }
      } else if (location.hash === hash) {
        window.dispatchEvent(new HashChangeEvent('hashchange'));
      } else {
        location.hash = hash;
      }
      window.scrollTo(0, 0);
      setTimeout(report, 700);
    },
    /* Tải blob:/data: (file do trang tự tạo, vd. xuất CSV) về máy qua Android */
    saveBlob: function (url, name) {
      fetch(url).then(function (r) { return r.blob(); }).then(function (b) {
        var fr = new FileReader();
        fr.onloadend = function () {
          var s = String(fr.result), i = s.indexOf(',');
          AndroidHub.saveBase64(s.substring(i + 1), b.type || 'application/octet-stream', name || '');
        };
        fr.readAsDataURL(b);
      }).catch(function (e) { AndroidHub.toast('Không tải được file: ' + e); });
    }
  };

  apply();
  window.addEventListener('hashchange', function () { setTimeout(apply, 50); setTimeout(report, 600); });
  window.addEventListener('popstate', function () { setTimeout(apply, 50); });
  var pending = false;
  new MutationObserver(function () {
    if (pending) return; pending = true;
    setTimeout(function () { pending = false; apply(); }, 400);
  }).observe(document.documentElement, { childList: true, subtree: true });
})();
