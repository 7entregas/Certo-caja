import sys, time, threading, http.server, socketserver, functools, os
from playwright.sync_api import sync_playwright

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), '..', '..'))
MOCK = open(os.path.join(os.path.dirname(os.path.abspath(__file__)), 'mock-supabase.js')).read()
Handler = functools.partial(http.server.SimpleHTTPRequestHandler, directory=ROOT)
Handler.log_message = lambda *a: None
srv = socketserver.TCPServer(('127.0.0.1', 0), Handler)
port = srv.server_address[1]
threading.Thread(target=srv.serve_forever, daemon=True).start()

fallas = []
def check(nombre, ok, extra=''):
    print(('OK    ' if ok else 'FALLA ') + nombre + (('  -> ' + str(extra)) if extra and not ok else ''))
    if not ok: fallas.append(nombre)

with sync_playwright() as p:
    b = p.chromium.launch(executable_path=os.environ.get('CERTO_CHROMIUM') or None)  # opcional: ruta a un Chromium ya instalado
    pg = b.new_page(viewport={'width': 390, 'height': 844})
    errores = []
    pg.on('pageerror', lambda e: errores.append(str(e)))
    def ruta(route):
        u = route.request.url
        if 'supabase-js' in u: return route.fulfill(status=200, content_type='application/javascript', body=MOCK)
        if u.startswith('http://127.0.0.1'): return route.continue_()
        return route.abort()
    pg.route('**/*', ruta)
    pg.goto(f'http://127.0.0.1:{port}/caja/index.html')
    pg.wait_for_timeout(1200)
    if pg.locator('#gOpen').is_visible(): pg.click('#gOpen')
    pg.wait_for_timeout(500)

    # 0a. ojo para ver la contraseña
    ojo = pg.evaluate("""(()=>{const i=document.getElementById('pass'),b=i.parentNode.querySelector('.ojo');if(!b)return 'sin ojo';const t0=i.type;b.click();const t1=i.type;b.click();return [t0,t1,i.type,document.querySelectorAll('.ojo').length].join(',')})()""")
    check('Login: el ojo muestra y vuelve a ocultar la contraseña (3 campos)', ojo == 'password,text,password,3', ojo)

    # 0b. crear cuenta exige aceptar los términos
    ac = pg.evaluate("""(()=>{const v=(i,x)=>document.getElementById(i).value=x;v('sCod','CERTO-X');v('sNeg','Bodega');v('sEmail','a@b.pe');v('sPass','clave1234');v('sPass2','clave1234');document.getElementById('sAcep').checked=false;document.getElementById('fSign').requestSubmit();return document.getElementById('signErr').textContent})()""")
    check('Crear cuenta: sin marcar "Acepto" no deja continuar', 'aceptas los términos' in ac, ac)
    ln = pg.evaluate("""(()=>{const v=(i,x)=>document.getElementById(i).value=x;v('sPass','12345678');v('sPass2','12345678');document.getElementById('sAcep').checked=true;document.getElementById('fSign').requestSubmit();const t=document.getElementById('signErr').textContent;document.getElementById('sAcep').checked=false;return t})()""")
    check('Crear cuenta: la contraseña necesita letras y números', 'letras y números' in ln, ln)

    # 0. sin canal en vivo para negocios
    tablas = pg.evaluate("window.__CH.filter(c=>c.state==='joined').flatMap(c=>c.hs.map(h=>h.table))")
    check('El canal en vivo ya no escucha la tabla negocios', 'negocios' not in tablas, tablas)
    check('El canal en vivo sigue escuchando pagos', 'pagos' in tablas, tablas)

    # 1. pago real
    pg.evaluate("__insertPago({monto:25,nombre:'Juan P*',codigo:'123',huella:'yape-a1'})")
    pg.wait_for_timeout(600)
    check('Pago real: se muestra como Yape recibido', 'Yape recibido' in pg.inner_text('#pTag'), pg.inner_text('#pTag'))
    check('Pago real: cuenta 1 pago y la pantalla Caja no muestra el total', '1 pago.' in pg.inner_text('#hSub') and 'S/' not in pg.inner_text('#hSub'), pg.inner_text('#hSub'))

    # 2. prueba
    pg.evaluate("__insertPago({monto:35,nombre:'Ana R*',codigo:'456',huella:'prueba-x1'})")
    pg.wait_for_timeout(600)
    tag = pg.inner_text('#pTag')
    check('Prueba: el aviso dice que no es un pago real', 'No es un pago real' in tag and 'Prueba' in tag, tag)
    check('Prueba: la pantalla queda marcada', pg.evaluate("document.getElementById('pay').hasAttribute('data-prueba')"))
    check('Prueba: no cuenta como pago', '1 pago.' in pg.inner_text('#hSub'), pg.inner_text('#hSub'))
    check('Prueba: aparece marcada en Pagos de hoy', 'prueba' in pg.inner_text('#hl').lower(), pg.inner_text('#hl'))

    # 3. cierre: el total digital no incluye la prueba
    pg.evaluate("document.querySelector('.tabbar [data-tab=cierre]').click()")
    pg.wait_for_timeout(800)
    txt = pg.inner_text('#pCierre')
    import re; check('Cierre: no aparece S/ 60.00 (25 + 35)', not re.search(r'S/\s?60\.00', txt))
    check('Cierre: muestra S/ 25.00 y 1 pago', bool(re.search(r'S/\s?25\.00\s*1 pago digital', txt)), txt[:300])

    # 3b. aviso de Yape que el lector no pudo leer: aparece para revisar en el cierre
    pg.evaluate("(()=>{const d=new Date(Date.now()-120000).toISOString();__insertEvento({tipo:'no_leido',desde:d,hasta:d,detalle:'Yape! Recibiste S/ 15 (texto que Certo no reconoce)'})})()")  # como lo sube el lector
    pg.wait_for_timeout(1500)
    txt0 = pg.inner_text('#pCierre')
    check('Avisos: una sola línea con la cantidad; el detalle se abre al tocar', '1 aviso por revisar' in txt0 and pg.evaluate("document.querySelector('#pCierre .rev').hidden"), txt0[:300])
    pg.evaluate("document.querySelector('#pCierre [data-cf=verav]').click()"); pg.wait_for_timeout(300)
    txt = pg.inner_text('#pCierre')
    check('Yape no leído: aparece en Revisa estos eventos', 'Certo no pudo leer' in txt, txt[:400])
    check('Yape no leído: muestra el texto del aviso', 'texto que Certo no reconoce' in txt, txt[:400])
    check('Yape no leído: ofrece Agregar pago', pg.locator('#pCierre [data-cf=manual]').count() >= 1)
    check('Yape no leído: no cambia el total del cierre', bool(re.search(r'S/\s?25\.00\s*1 pago digital', txt)), txt[:300])

    # 3c. lector nuevo: aviso en la caja y lista con Quitar
    pg.evaluate("(()=>{__DB.lectores=[{id:'lec-1',negocio_id:'neg-1',modelo:'Redmi 13C',creado_en:new Date().toISOString(),visto_en:new Date().toISOString()}];__insertEvento({tipo:'lector_nuevo',desde:new Date().toISOString(),hasta:new Date().toISOString(),detalle:'Redmi 13C'})})()")
    pg.wait_for_timeout(1500)
    toastT = pg.inner_text('#toast')
    check('Lector nuevo: la caja avisa al instante', 'lector nuevo' in toastT and 'Redmi 13C' in toastT, toastT)
    pg.evaluate("(()=>{const b=document.querySelector('#pCierre [data-cf=verav]');if(b&&b.getAttribute('aria-expanded')!=='true')b.click()})()"); pg.wait_for_timeout(300)
    txt = pg.inner_text('#pCierre')
    check('Lector nuevo: queda como aviso por revisar', 'Se conectó un lector nuevo' in txt and 'Redmi 13C' in txt, txt[:500])
    pg.evaluate("document.getElementById('bMenu').click()"); pg.wait_for_timeout(600)
    check('Menú: fila Lector de Yape con el modelo', 'Lector de Yape' in pg.inner_text('#dMain') and 'Redmi 13C' in pg.inner_text('#dMain'), pg.inner_text('#dMain')[:300])
    pg.evaluate("document.querySelector('#dMain [data-go=lectores]').click()"); pg.wait_for_timeout(600)
    sub = pg.inner_text('#dSub')
    check('Lectores: muestra el celular y su estado', 'Redmi 13C' in sub and 'Activo ahora' in sub, sub[:300])
    pg.evaluate("document.querySelector('#dSub [data-quitarl]').click()"); pg.wait_for_timeout(500)
    pg.evaluate("document.getElementById('mYes').click()"); pg.wait_for_timeout(600)
    check('Lectores: Quitar lo borra', pg.evaluate("(__DB.lectores||[]).length")==0)
    pg.keyboard.press('Escape'); pg.wait_for_timeout(400)
    pg.evaluate("document.querySelector('.tabbar [data-tab=caja]').click()")

    # 4. el canal se cae y se reconecta solo
    n0 = pg.evaluate('__LOG.channels')
    pg.evaluate('__killChannels()')
    pg.wait_for_timeout(7000)
    n1 = pg.evaluate('__LOG.channels')
    check('Canal caído: se reabre solo', n1 > n0, (n0, n1))
    pg.evaluate("__insertPago({monto:10,nombre:'Luis M*',codigo:'789',huella:'yape-a2'})")
    pg.wait_for_timeout(800)
    check('Canal reabierto: el pago nuevo llega en vivo', '2 pagos.' in pg.inner_text('#hSub'), pg.inner_text('#hSub'))

    # 5. bloqueo del teléfono (canal muere en silencio) y vuelta a la pantalla
    pg.evaluate("for(const c of __CH) if(c.state==='joined') c.state='closed'")  # sin aviso, como al congelarse
    pg.evaluate("Object.defineProperty(document,'visibilityState',{configurable:true,get:()=> 'hidden'});document.dispatchEvent(new Event('visibilitychange'))")
    pg.evaluate("__insertPago({monto:5,nombre:'Rosa T*',codigo:'321',huella:'yape-a3'})")  # llega mientras está bloqueado
    pg.wait_for_timeout(11000)
    n2 = pg.evaluate('__LOG.channels')
    pg.evaluate("Object.defineProperty(document,'visibilityState',{configurable:true,get:()=> 'visible'});document.dispatchEvent(new Event('visibilitychange'))")
    pg.wait_for_timeout(1200)
    n3 = pg.evaluate('__LOG.channels')
    check('Al desbloquear: reabre el canal en vivo', n3 > n2, (n2, n3))
    check('Al desbloquear: recupera el pago que llegó bloqueado', '3 pagos.' in pg.inner_text('#hSub'), pg.inner_text('#hSub'))
    pg.evaluate("__insertPago({monto:2,nombre:'Pedro Q*',codigo:'654',huella:'yape-a4'})")
    pg.wait_for_timeout(800)
    check('Después de desbloquear: los pagos siguen llegando en vivo', '4 pagos.' in pg.inner_text('#hSub'), pg.inner_text('#hSub'))

    # 6. señal de vida por consulta
    pg.evaluate("__DB.negocios[0].lector_visto=new Date(Date.now()-120000).toISOString()")
    pg.wait_for_timeout(6500)
    check('Lector 2 min sin señal: queda en reposo, sin alerta', not pg.evaluate("document.body.hasAttribute('data-alert')") and pg.inner_text('#s2')=='Lector en reposo', pg.inner_text('#s2'))
    pg.evaluate("__DB.negocios[0].lector_visto=new Date(Date.now()-360000).toISOString()")
    pg.wait_for_timeout(6500)
    alerta = pg.evaluate("document.body.hasAttribute('data-alert')")
    check('Lector 6 min sin señal: sale la alerta roja', alerta and 'no responde' in pg.inner_text('#pAlert'), pg.inner_text('#pAlert') if pg.locator('#pAlert').count() else '')
    pg.evaluate("__DB.negocios[0].lector_visto=new Date().toISOString()")
    pg.wait_for_timeout(6500)
    check('Lector vuelve: la alerta se quita sola', not pg.evaluate("document.body.hasAttribute('data-alert')"))
    q = pg.evaluate("__LOG.queries.filter(x=>x.startsWith('negocios:select')).slice(-6)")
    check('La consulta frecuente pide solo la señal de vida', any(x.endswith(':lector_visto') for x in q), q)

    # 7. ajustes desde otro aparato (cada 60 s)
    pg.evaluate("__DB.negocios[0].tema='fucsia'")
    pg.wait_for_timeout(62000)
    check('Cambio de color desde otro aparato llega solo', pg.evaluate("document.body.dataset.tema") == 'fucsia', pg.evaluate("document.body.dataset.tema"))

    pg.screenshot(path=os.path.join(os.path.dirname(os.path.abspath(__file__)), 'caja.png'))
    check('Sin errores de JavaScript en la página', not errores, errores)

    # 8. dentro de la app Certo Lector (?app=lector): voz y Yapes locales los pone la app
    pa = b.new_page(viewport={'width': 390, 'height': 844})
    err2 = []
    pa.on('pageerror', lambda e: err2.append(str(e)))
    pa.add_init_script("window.__DICHO=[];window.CertoApp={decir:x=>__DICHO.push(x),ajustes:()=>{},prueba:()=>{},salir:()=>{},lugar:()=>'bolsillo',version:()=>'1.0.7',abrir:()=>{}}")
    pa.route('**/*', ruta)
    pa.goto(f'http://127.0.0.1:{port}/caja/index.html?app=lector')
    pa.wait_for_timeout(1500)
    for sel in ['#gPlay', '#gYes', '#gOk']:  # revisión de inicio, como lo haría el negocio
        pa.wait_for_selector(sel, state='visible', timeout=8000); pa.click(sel); pa.wait_for_timeout(400)
    pa.wait_for_timeout(1200); pa.locator('#gBody button:visible').first.click(); pa.wait_for_timeout(600)
    check('App: la prueba de sonido usa la voz de la app', any('Caja lista' in x for x in pa.evaluate("__DICHO")), pa.evaluate("__DICHO"))
    pa.evaluate("certoLocal({huella:'yape-loc1',monto:18.5,nombre:'Rosa Qui*',codigo:'741',formato:'A',en:Date.now(),prueba:false})")
    pa.wait_for_timeout(900)
    check('App: el Yape leído en el celular sale al instante', '18.50' in pa.inner_text('#pAmt') and 'Yape recibido' in pa.inner_text('#pTag'), pa.inner_text('#pAmt'))
    check('App: la voz la dice la app', any('Recibiste' in x for x in pa.evaluate("__DICHO")), pa.evaluate("__DICHO"))
    pa.evaluate("__insertPago({monto:18.5,nombre:'Rosa Qui*',codigo:'741',huella:'yape-loc1'})")
    pa.wait_for_timeout(1200)
    n = pa.inner_text('#hl').count('18.50')
    check('App: al llegar de Supabase no se duplica', n == 1, pa.inner_text('#hl'))
    check('App: queda con el id de Supabase', not pa.evaluate("document.getElementById('pay').dataset.id").startswith('local-'), pa.evaluate("document.getElementById('pay').dataset.id"))
    check('App: una sola voz por pago', sum('Recibiste' in x for x in pa.evaluate("__DICHO")) == 1, pa.evaluate("__DICHO"))
    check('App: el estado dice Leyendo Yape', pa.inner_text('#s2') == 'Leyendo Yape', pa.inner_text('#s2'))
    check('App: sin errores de JavaScript', not err2, err2)

    # 9. pantalla grande (laptop): menú a la izquierda, lista siempre visible y sin total, cierre en dos columnas
    pl = b.new_page(viewport={'width': 1440, 'height': 900})
    err3 = []
    pl.on('pageerror', lambda e: err3.append(str(e)))
    pl.route('**/*', ruta)
    pl.goto(f'http://127.0.0.1:{port}/caja/index.html')
    pl.wait_for_timeout(1500)
    for sel in ['#gPlay', '#gYes', '#gOk']:  # revisión de inicio
        pl.wait_for_selector(sel, state='visible', timeout=8000); pl.click(sel); pl.wait_for_timeout(400)
    pl.wait_for_timeout(1200); pl.locator('#gBody button:visible').first.click(); pl.wait_for_timeout(600)
    pl.screenshot(path=os.path.join(os.path.dirname(os.path.abspath(__file__)), 'laptop.png'))
    pl.evaluate("__insertPago({monto:31,nombre:'Ana G*',codigo:'552',huella:'yape-lap1'})")
    pl.wait_for_timeout(900)
    tb = pl.locator('.tabbar').bounding_box()
    check('Laptop: el menú va en una columna a la izquierda', tb and tb['width'] < 160 and tb['height'] > 500, tb)
    check('Laptop: la lista de pagos se ve sin abrirla', pl.locator('#hl').is_visible() and '31.00' in pl.inner_text('#hl'), pl.inner_text('#hl'))
    gap = pl.evaluate("(()=>{const l=document.getElementById('hl'),m=l.querySelector('.rw .m');if(!m)return -1;return Math.round(l.getBoundingClientRect().right-m.getBoundingClientRect().right)})()")
    check('Laptop: los montos no quedan bajo la barra de deslizar', gap >= 14, gap)
    check('Laptop: la pantalla Caja no muestra el total', 'S/' not in pl.inner_text('#hSub'), pl.inner_text('#hSub'))
    pl.evaluate("document.querySelector('.tabbar button[data-tab=cierre]').click()")
    pl.wait_for_timeout(700)
    cols = pl.evaluate("(()=>{const g=document.querySelector('#cBody .cg');return g?getComputedStyle(g).gridTemplateColumns.split(' ').length:0})()")
    check('Laptop: Caja del día en dos columnas', cols == 2, cols)
    pl.screenshot(path=os.path.join(os.path.dirname(os.path.abspath(__file__)), 'laptop-cierre.png'))
    der = pl.evaluate("Math.round(document.getElementById('cBody').getBoundingClientRect().right)")
    check('Laptop: la barra de deslizar del cierre va al borde derecho', der >= 1440 - 2, der)
    pl.evaluate("document.querySelector('.tabbar button[data-tab=hist]').click()")
    pl.wait_for_timeout(700)
    check('Laptop: Historial muestra la búsqueda y la tabla lado a lado', pl.evaluate("getComputedStyle(document.getElementById('pHist')).display") == 'grid', pl.evaluate("getComputedStyle(document.getElementById('pHist')).display"))
    der = pl.evaluate("Math.round(document.querySelector('#pHist>.scrollp').getBoundingClientRect().right)")
    check('Laptop: la barra de deslizar del historial va al borde derecho', der >= 1440 - 2, der)
    check('Laptop: sin errores de JavaScript', not err3, err3)
    # Ingreso único: la cuenta de administrador va a la Consola Certo
    pa = b.new_page(viewport={'width': 390, 'height': 844})
    pa.add_init_script("window.__ADMIN=true")
    pa.route('**/*', ruta)
    pa.goto(f'http://127.0.0.1:{port}/caja/index.html')
    pa.wait_for_timeout(1500)
    check('Ingreso único: el administrador pasa a la Consola Certo', pa.url.rstrip('/').endswith('/consola'), pa.url)
    check('Dos pasos: la primera vez pide activar Google Authenticator', pa.locator('#dosAlta').is_visible() and not pa.locator('#vPanel').is_visible() and 'otpauth://' in (pa.get_attribute('#dosUri','href') or ''), pa.url)
    pa.fill('#dosCod', '111111'); pa.click('#dosBtn'); pa.wait_for_timeout(300)
    check('Dos pasos: un código equivocado no deja pasar', 'no es correcto' in pa.inner_text('#dosErr') and not pa.locator('#vPanel').is_visible(), pa.inner_text('#dosErr'))
    pa.fill('#dosCod', '123456'); pa.click('#dosBtn'); pa.wait_for_timeout(500)
    check('Dos pasos: con el código correcto se ve la Consola', pa.locator('#vPanel').is_visible(), '')
    pa.close()
    pa = b.new_page(viewport={'width': 390, 'height': 844})
    pa.add_init_script("window.__ADMIN=true;window.__FACTORES=[{id:'f1',factor_type:'totp',status:'verified'}]")
    pa.route('**/*', ruta)
    pa.goto(f'http://127.0.0.1:{port}/consola/')
    pa.wait_for_timeout(1200)
    check('Dos pasos: las siguientes veces solo pide el código', pa.locator('#dosPide').is_visible() and not pa.locator('#dosAlta').is_visible(), '')
    pa.evaluate("localStorage.setItem('consolaUltimo', String(Date.now()-31*60e3))")
    pa.goto(f'http://127.0.0.1:{port}/consola/')
    pa.wait_for_timeout(1200)
    # (el simulador siempre tiene sesión, así que la caja lo devuelve a la Consola; se comprueba que se cerró la sesión vieja)
    check('Cierre automático: tras 30 min sin uso se cierra la sesión', pa.evaluate("localStorage.getItem('consolaUltimo')") is None and not pa.locator('#vPanel').is_visible(), pa.url)
    pa.close()
    pc = b.new_page(viewport={'width': 390, 'height': 844})
    pc.route('**/*', ruta)
    pc.goto(f'http://127.0.0.1:{port}/consola/')
    pc.wait_for_timeout(1500)
    check('Ingreso único: un negocio que abre /consola/ vuelve a su caja', '/caja/' in pc.url, pc.url)
    pc.close()
    pa = b.new_page(viewport={'width': 390, 'height': 844})
    pa.add_init_script("window.__ADMIN=true;window.CertoApp={rol:()=>'lector',salir:()=>{}}")
    pa.route('**/*', ruta)
    pa.goto(f'http://127.0.0.1:{port}/caja/index.html?app=lector')
    pa.wait_for_timeout(1500)
    msg = pa.inner_text('#loginErr')
    check('Ingreso único: en la app, el administrador ve el aviso y no entra', 'administrador' in msg and '/caja/' in pa.url, msg)
    pa.close()
    pn = b.new_page(viewport={'width': 390, 'height': 844})
    pn.route('**/*', ruta)
    pn.goto(f'http://127.0.0.1:{port}/caja/index.html')
    pn.wait_for_timeout(1200)
    check('Ingreso único: un negocio no hace la consulta extra de administrador', 'rpc:es_soporte' not in pn.evaluate("__LOG.queries.join()"), pn.evaluate("__LOG.queries.slice(0,5).join()"))
    pn.close()
    b.close()

print('\nRESULTADO:', 'TODO OK' if not fallas else f'{len(fallas)} fallas')
sys.exit(1 if fallas else 0)
