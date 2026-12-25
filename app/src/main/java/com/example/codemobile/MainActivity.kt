package com.example.codemobile

import android.app.Activity
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.view.WindowInsets
import android.webkit.*
import android.widget.FrameLayout

class MainActivity : Activity() {
    private lateinit var web: WebView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        web = WebView(this)
        val tela = FrameLayout(this)
        tela.addView(web)
        setContentView(tela)
        if (Build.VERSION.SDK_INT >= 30) {
            tela.setOnApplyWindowInsetsListener { v, insets ->
                val b = insets.getInsets(WindowInsets.Type.systemBars() or WindowInsets.Type.ime())
                v.setPadding(b.left, b.top, b.right, b.bottom)
                insets
            }
        }
        web.settings.javaScriptEnabled = true
        web.settings.domStorageEnabled = true
        web.webChromeClient = WebChromeClient()
        web.webViewClient = object : WebViewClient() {
            override fun shouldOverrideUrlLoading(view: WebView, request: WebResourceRequest): Boolean {
                val url = request.url
                if (url.scheme == "http" || url.scheme == "https") return false
                runCatching { startActivity(Intent(Intent.ACTION_VIEW, url)) }
                return true
            }

            override fun onPageFinished(view: WebView, url: String) {
                view.evaluateJavascript(ajuste, null)
            }
        }
        web.loadUrl("https://codenames.game/")
    }

    @Suppress("DEPRECATION")
    override fun onWindowFocusChanged(hasFocus: Boolean) {
        super.onWindowFocusChanged(hasFocus)
        if (!hasFocus) return
        if (Build.VERSION.SDK_INT >= 30) {
            window.insetsController?.let {
                it.systemBarsBehavior =
                    android.view.WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                it.hide(WindowInsets.Type.navigationBars())
            }
        } else {
            window.decorView.systemUiVisibility =
                android.view.View.SYSTEM_UI_FLAG_HIDE_NAVIGATION or
                android.view.View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
        }
    }

    @Deprecated("Deprecated in Java")
    override fun onBackPressed() {
        if (web.canGoBack()) web.goBack() else super.onBackPressed()
    }

    private val ajuste = """
(function () {
  if (window.__sala || !/(^|\.)codenames\.game$/.test(location.hostname)) return;
  window.__sala = true;
  var loja = 'a[href*="apps.apple.com"],a[href*="play.google.com"]';

  function esconder(e) { e.style.setProperty('display', 'none', 'important'); }

  function ajustar() {
    var antigo = document.getElementById('minha-sala');
    if (!/^\/([a-z]{2}(-[a-z]{2})?\/?)?$/i.test(location.pathname)) { if (antigo) antigo.remove(); return; }

    var apelido = Array.prototype.filter.call(document.querySelectorAll('input'), function (i) {
      return (i.type === 'text') && i.offsetParent && !i.closest('#minha-sala');
    })[0];
    if (!apelido) return;

    var botao = null, p = apelido.parentElement;
    while (p && !botao) { botao = p.querySelector('button:not(#minha-sala button)'); p = p.parentElement; }
    if (!botao) return;

    for (var n = apelido; n && n !== document.body; n = n.parentElement) {
      Array.prototype.forEach.call(n.parentElement.children, function (s) {
        if (s !== n && !s.querySelector('input') &&
            (s.querySelector(loja) || /BAIXAR O APP|DOWNLOAD THE APP/i.test(s.textContent))) esconder(s);
      });
    }
    Array.prototype.forEach.call(document.querySelectorAll('h1,h2,h3,h4,p,div,span'), function (t) {
      if (/^\s*(Como jogar|How to play)\s*:\s*$/i.test(t.textContent) && !t.parentElement.querySelector('input')) esconder(t.parentElement);
    });

    if (antigo) return;
    var caixa = document.createElement('div');
    caixa.id = 'minha-sala';
    caixa.style.cssText = 'display:flex;flex-direction:column;align-items:center;gap:12px;width:100%;margin-top:28px';
    var titulo = document.createElement('div');
    titulo.textContent = 'Digite o ID da sala';
    titulo.style.cssText = 'color:#fff;font-size:20px;text-align:center';
    var campo = apelido.cloneNode(false);
    var entrar = botao.cloneNode(true);
    [campo, entrar].forEach(function (e) { ['id', 'name', 'disabled'].forEach(function (a) { e.removeAttribute(a); }); });
    campo.value = '';
    campo.removeAttribute('value');
    campo.removeAttribute('maxlength');
    campo.placeholder = 'ID ou link da sala';
    entrar.type = 'button';
    entrar.textContent = 'ENTRAR NA SALA';
    function ir() {
      var t = campo.value.trim();
      var m = t.match(/codenames\.game\/(?:[a-z-]+\/)?r(?:oom)?\/([\w-]+)/i);
      var id = m ? m[1] : (/^[\w-]{3,}$/.test(t) ? t : null);
      if (id) location.href = 'https://codenames.game/r/' + id;
      else alert('Link ou ID inv\u00e1lido');
    }
    entrar.onclick = function (e) { e.preventDefault(); ir(); };
    campo.onkeydown = function (e) { if (e.key === 'Enter') { e.preventDefault(); ir(); } };
    caixa.appendChild(titulo);
    caixa.appendChild(campo);
    caixa.appendChild(entrar);
    botao.parentElement.insertBefore(caixa, botao.nextSibling);
  }
  function botaoSala() {
    var b = document.getElementById('copiar-sala');
    var m = location.pathname.match(/\/r(?:oom)?\/([\w-]+)/i);
    var news = Array.prototype.filter.call(document.querySelectorAll('button,a,[role=button]'), function (e) {
      var r = e.getBoundingClientRect();
      return /^\s*(Not.cias|News)/i.test(e.textContent) && r.width > 0 && r.top < 120;
    })[0];
    if (!m || !news) { if (b) b.style.display = 'none'; return; }
    if (!b) {
      b = document.createElement('button');
      b.id = 'copiar-sala';
      b.type = 'button';
      b.onclick = function () {
        var a = document.createElement('textarea');
        a.value = location.origin + location.pathname;
        document.body.appendChild(a);
        a.select();
        var ok = document.execCommand('copy');
        a.remove();
        b.setAttribute('data-aviso', ok ? 'COPIADO!' : 'FALHOU');
        setTimeout(function () { b.removeAttribute('data-aviso'); }, 1500);
      };
      document.body.appendChild(b);
    }
    var n = news.getBoundingClientRect();
    var esquerda = 0;
    Array.prototype.forEach.call(document.querySelectorAll('button,a,[role=button],svg'), function (e) {
      if (e === b || e === news || news.contains(e)) return;
      var r = e.getBoundingClientRect(), meio = r.top + r.height / 2;
      var folga = e.tagName.toLowerCase() === 'svg' ? 12 : 0;
      if (r.width && meio > n.top && meio < n.bottom && r.right + folga <= n.left) esquerda = Math.max(esquerda, r.right + folga);
    });
    var topo = document.elementFromPoint(n.left + n.width / 2, n.top + n.height / 2);
    var coberto = topo && topo !== b && !news.contains(topo);
    var largura = n.left - esquerda - 8;
    var texto = (b.getAttribute('data-aviso') || 'COPIAR') + '\n' + m[1];
    if (b.innerText !== texto) b.innerText = texto;
    b.style.cssText = 'position:fixed;z-index:999;box-sizing:border-box;padding:0 4px;border:2px solid #fff;border-radius:999px;' +
      'background:#c62828;color:#fff;font:bold 11px sans-serif;line-height:13px;white-space:pre;overflow:hidden;text-overflow:ellipsis;' +
      'left:' + (esquerda + 4) + 'px;top:' + n.top + 'px;width:' + largura + 'px;height:' + n.height + 'px;' +
      'display:' + (coberto || largura < 40 ? 'none' : 'block');
  }
  setInterval(botaoSala, 500);
  setInterval(ajustar, 500);
  ajustar();
})();
"""
}